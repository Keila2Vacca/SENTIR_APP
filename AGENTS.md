# SENTIR: app Android del equipo de emergencias

Instrucciones para el agente de programación (OpenCode u otro) que trabaje en este repositorio. Las preparó el equipo de backend (Arquitectura Orientada a Servicios) a partir de los contratos de servicios v0.2 y de lo que está publicado en producción. Si algo de este archivo choca con lo que el usuario pide, pregúntale antes de cambiarlo.

## El proyecto

App Android para el **operador del equipo de emergencias**: inicia sesión, ve la bandeja de reportes, abre el detalle, toma un reporte y lo marca como atendido o descartado. No hay app para el ciudadano; sus reportes los genera un simulador del backend.

- Lenguaje: Kotlin. Interfaz: Jetpack Compose con Material 3. Navegación: Navigation 3.
- HTTP: Retrofit con OkHttp. JSON: kotlinx.serialization (o Moshi), siempre con el nombre exacto del campo.
- Paquete: `co.edu.ufpso.sentir`. No lo cambies: la app se registra con ese nombre en Firebase.

## Estado del backend

El backend tiene cinco servicios y **los cinco están publicados**:

- Identidad (inicio de sesión), Asistencia (bandeja, detalle y gestión de reportes), Personas (persona afectada y perfil médico) y Recursos (inventario, unidades y apoyo entre compañeros), en Vercel.
- Alertas (avisos en tiempo real por WebSocket y notificaciones push), en Render.

Las notificaciones push ya están configuradas en el servidor (proyecto de Firebase con el paquete `co.edu.ufpso.sentir`). Para recibirlas, la app necesita el `google-services.json` que entrega el equipo SOA y registrar el celular (sección Alertas).

## Reglas que no se rompen

1. **La app nunca se conecta a la base de datos.** Nada de Supabase, PostgreSQL, JDBC ni SDK de base de datos. Todo pasa por la API HTTPS de los servicios. Si una tarea parece pedir acceso a la base, detente y pregunta.
2. **No inventes rutas ni campos.** Usa solo lo que aparece en este archivo o en el OpenAPI de cada servicio (`/openapi.json`). Si falta algo, deja un `TODO(backend)` y avísale al usuario.
3. **Ninguna credencial en el código.** Ni contraseñas, ni tokens, ni la cuenta de demostración, ni en el código, ni en `strings.xml`, ni en pruebas. Las URL base van en `BuildConfig` (`IDENTIDAD_URL`, `ASISTENCIA_URL`, `PERSONAS_URL` y `RECURSOS_URL` en `build.gradle.kts`).
4. **El token vive en memoria o cifrado.** Guárdalo con DataStore cifrado o con Android Keystore. Nunca en `SharedPreferences` en texto plano.
5. **No escribas datos sensibles en los logs.** Ni el token, ni el encabezado `Authorization`, ni datos del perfil médico. Si usas `HttpLoggingInterceptor`, ponlo en `Level.BASIC` y quita `Authorization` con `redactHeader`.
6. **Nada de consultas periódicas.** Está acordado que la app no consulta la API con un temporizador. Los cambios llegan por el canal en tiempo real de Alertas. La app pide la lista completa al abrir la pantalla y al reconectarse al canal; deslizar hacia abajo también la recarga.
7. Solo HTTPS. No agregues `usesCleartextTraffic`.

## Servicios

| Servicio | URL base | Estado |
|---|---|---|
| Identidad | `https://sentirbk.vercel.app` | En producción |
| Asistencia | `https://sentirbk-y7ar.vercel.app` | En producción |
| Personas | `https://sentirbk-ol4u.vercel.app` | En producción |
| Recursos | `https://sentirbk-sttl.vercel.app` | En producción |
| Alertas (WebSocket y push) | `https://sentir-alertas.onrender.com` | En producción |

Cada servicio publica su documentación en `/docs` (Swagger) y su contrato en `/openapi.json`.

## Reglas comunes de la API

- JSON en UTF-8 y campos en minúscula con guion bajo: `fecha_hora_dispositivo`. Con kotlinx.serialization usa `@SerialName("fecha_hora_dispositivo")`.
- Fechas en ISO 8601 UTC con `Z` (`2026-11-20T13:42:00Z`). Parséalas con `Instant.parse` y muéstralas en `America/Bogota`. "Hace 12 min" se calcula en la app.
- Identificadores UUID. Las solicitudes traen además un código corto (`SEN-0042`) para mostrar.
- Listados paginados: parámetros `pagina` (desde 1) y `limite` (máximo 100). La respuesta trae `total`, `pagina`, `limite` y `elementos`.
- Todas las rutas, salvo el inicio de sesión, piden el encabezado `Authorization: Bearer <token>`. Agrégalo con un `Interceptor` de OkHttp.

## Inicio de sesión

`POST {IDENTIDAD_URL}/v1/sesiones`

```json
{ "identificador": "correo@del.operador", "contrasena": "..." }
```

Respuesta 200:

```json
{
  "usuario": { "id": "c27e0b95-...", "nombre_completo": "Diego Pacheco", "rol": "operador", "activo": true, "correo": "diego.pacheco@sentir.co", "creado_en": "2026-11-25T17:22:58Z" },
  "token": "eyJhbGciOiJIUzI1NiIs...",
  "expira": "2026-11-26T05:22:58Z"
}
```

- Si `usuario.rol` no es `operador`, no dejes entrar: esta app es solo para operadores.
- El token dura 12 horas. Cualquier 401 de cualquier servicio significa que hay que volver a la pantalla de inicio de sesión.
- 401 `CREDENCIALES_INVALIDAS`: "Correo o contraseña incorrectos". 403 `USUARIO_INACTIVO`: "Cuenta desactivada". 429: "Demasiados intentos, espera unos minutos" (el encabezado `Retry-After` trae los segundos).

## Asistencia: reportes

En el backend se llaman **solicitudes**. En la interfaz son "reportes".

### Catálogo de tipos

`GET {ASISTENCIA_URL}/v1/tipos-emergencia` devuelve una lista:

```json
[ { "codigo": "terremoto", "nombre": "Terremoto", "severidad_por_defecto": "critico" } ]
```

Los seis códigos son: `terremoto`, `tsunami`, `incendio`, `derrumbe`, `inundacion` y `otro`. Usa `nombre` para mostrar y `codigo` para filtrar.

### Bandeja

`GET {ASISTENCIA_URL}/v1/solicitudes`

| Parámetro | Uso |
|---|---|
| `estado` | Sin enviar = `pendiente,en_atencion` (pestaña "Reportes nuevos"). Pestaña "Atendidos / Archivados": `estado=atendido,descartado`. |
| `severidad` | Filtros Crítico, Alto, Medio y Bajo: `critico`, `alto`, `medio`, `bajo`. Sin enviar = todos. |
| `codigo_tipo` | Opcional. |
| `pagina`, `limite` | Paginación. |

El backend ya devuelve la lista ordenada por severidad y luego por antigüedad. No la reordenes.

```json
{
  "total": 1, "pagina": 1, "limite": 50,
  "elementos": [
    {
      "id": "3f6b2c1e-8a4d-4b7e-9c55-1d2e3f4a5b6c",
      "codigo": "SEN-0042",
      "estado": "pendiente",
      "severidad": "alto",
      "tipo": { "codigo": "derrumbe", "nombre": "Derrumbe" },
      "ubicacion": { "latitud": 7.893912, "longitud": -72.507834, "direccion": "Calle 10 # 4-32, barrio La Cabrera, Cúcuta" },
      "fecha_hora_dispositivo": "2026-11-20T13:42:00Z",
      "diferida": false
    }
  ]
}
```

- `latitud`, `longitud` y `direccion` pueden venir en `null`, pero nunca los tres a la vez.
- `diferida: true` significa que el reporte llegó más de 5 minutos después de creado, porque el celular del ciudadano estaba sin conexión. Muéstralo con una etiqueta.

### Estados y textos en pantalla

| `estado` | Texto en la app |
|---|---|
| `pendiente` | Nuevo |
| `en_atencion` | En atención |
| `atendido` | Atendido |
| `descartado` | Descartado |

| `severidad` | Texto |
|---|---|
| `critico` | Crítico |
| `alto` | Alto |
| `medio` | Medio |
| `bajo` | Bajo |

### Detalle

`GET {ASISTENCIA_URL}/v1/solicitudes/{id}` devuelve el resumen y además:

```json
{
  "descripcion": "Se cayó parte de la casa vecina. Hay dos personas atrapadas.",
  "ubicacion": { "latitud": 7.893912, "longitud": -72.507834, "precision_metros": 15, "direccion": "Calle 10 # 4-32, barrio La Cabrera, Cúcuta" },
  "ciudadano": { "id": "9a1d7e42-...", "nombre_completo": "Yeimy Carrascal" },
  "fecha_hora_recepcion": "2026-11-20T13:42:03Z",
  "responsable": null,
  "historial": [ { "estado": "pendiente", "fecha": "2026-11-20T13:42:03Z", "operador": null, "motivo": null } ],
  "observaciones": [ { "id": "...", "texto": "Paciente ubicada y colaborativa.", "autor": { "id": "...", "nombre_completo": "Diego Pacheco" }, "fecha": "2026-11-20T13:50:00Z" } ]
}
```

`responsable` es `null` hasta que alguien toma el reporte; después trae `id` y `nombre_completo`.

### Tomar, atender y descartar

`PATCH {ASISTENCIA_URL}/v1/solicitudes/{id}/estado`

```json
{ "estado": "en_atencion" }
```

| Desde | Hacia | Quién |
|---|---|---|
| `pendiente` | `en_atencion` | Cualquier operador. Queda como responsable. |
| `pendiente` | `descartado` | Cualquier operador. Exige `motivo`. |
| `en_atencion` | `atendido` | Solo el responsable. |
| `en_atencion` | `descartado` | Solo el responsable. Exige `motivo`. |

- El botón "Marcar como atendido" envía `{"estado": "atendido"}`. Muéstralo solo si el operador actual es el `responsable`; si el reporte está `pendiente`, primero hay que tomarlo.
- No envíes el id del operador ni la fecha: el backend los toma del token y de su reloj.
- La respuesta 200 trae el detalle actualizado. Úsala para refrescar la pantalla.

Errores de esta ruta:

| HTTP y `codigo` | Qué mostrar |
|---|---|
| 409 `SOLICITUD_YA_TOMADA` | "Este reporte ya está siendo atendido por otro operador". El nombre viene en `error.detalles.responsable.nombre_completo`. Recarga el detalle. |
| 409 `TRANSICION_INVALIDA` | El reporte cambió mientras lo veías. Recarga el detalle. |
| 403 `NO_ES_RESPONSABLE` | "Solo el operador responsable puede cerrar este reporte". |
| 422 `DATOS_INVALIDOS` | Falta `motivo` al descartar. Pídelo en un diálogo. |

### Reclasificar severidad

`PATCH {ASISTENCIA_URL}/v1/solicitudes/{id}/severidad` con `{ "severidad": "critico" }`. Cualquier operador, solo si el reporte está pendiente o en atención. Si está cerrado responde 409 `SOLICITUD_CERRADA`.

### Observación del operador

`POST {ASISTENCIA_URL}/v1/solicitudes/{id}/observaciones` con `{ "texto": "Paciente ubicada y colaborativa." }` (de 1 a 500 caracteres). Responde 201 con la observación. Las observaciones no se editan ni se borran.

## Personas: persona afectada (pantalla 3)

`GET {PERSONAS_URL}/v1/perfiles/{id_ciudadano}`

El `id_ciudadano` sale del detalle del reporte: `ciudadano.id`. El botón "Ver perfil de contacto y médico" de la pantalla 6 abre esta pantalla.

```json
{
  "ciudadano_id": "9a1d7e42-5c3b-4f18-a6d0-2b8e9f017c34",
  "solicitud_id": "3f6b2c1e-8a4d-4b7e-9c55-1d2e3f4a5b6c",
  "nombre_completo": "Yeimy Carrascal",
  "tipo_documento": "CC",
  "numero_documento": "1090456789",
  "fecha_nacimiento": "1992-03-14",
  "edad": 34,
  "telefono": "+573154567890",
  "tipo_sangre": "O+",
  "alergias": ["Penicilina", "Polvo"],
  "condiciones_cronicas": ["Asma bronquial"],
  "medicamentos": ["Salbutamol"],
  "contactos_emergencia": [
    { "nombre_completo": "Andrés Ropero", "telefono": "+573209876543", "parentesco": "Hermano" }
  ],
  "fecha_actualizacion": "2026-11-02T22:10:00Z"
}
```

- `edad` ya viene calculada. `tipo_sangre` puede ser `desconocido`. Las listas pueden venir vacías: muestra "Sin registros".
- `contactos_emergencia` trae de 0 a 3 contactos. Los botones "Copiar" copian el `telefono`.
- La "Observación del operador" de esta pantalla no viene de Personas: es `observaciones` del detalle del reporte en Asistencia, y se agrega con `POST /v1/solicitudes/{id}/observaciones`.
- Cada consulta queda registrada a nombre del operador. No la repitas en segundo plano: pide el perfil solo cuando el operador abre la pantalla.
- **Datos de salud:** no los guardes en disco, ni en caché, ni en Room, ni en DataStore. Tenlos solo en el `ViewModel` de la pantalla y no los escribas en los logs.

| HTTP y `codigo` | Qué mostrar |
|---|---|
| 403 `SIN_SOLICITUD_ACTIVA` | "El reporte ya está cerrado; el perfil ya no está disponible". Solo se puede ver mientras el reporte está pendiente o en atención. |
| 404 `PERFIL_NO_REGISTRADO` | "Esta persona no registró perfil médico". Muestra el nombre que ya viene en el detalle del reporte. |
| 503 `SERVICIO_NO_DISPONIBLE` | "No se pudo verificar el reporte; intenta de nuevo", con botón de reintentar. |

## Recursos: inventario, unidades y apoyo (pantallas 4 y 5)

### Textos para mostrar

| Campo | Valor | Texto |
|---|---|---|
| `categoria` | `brigada` | Brigada |
| | `vehiculo_socorro` | Vehículo de socorro |
| | `equipo_tactico` | Equipo táctico |
| | `equipamiento_rescate` | Herramientas y equipamiento de rescate |
| `especialidades`, `tipos_apoyo` | `rescate_busqueda` | Rescate y búsqueda |
| | `atencion_medica` | Atención médica |
| | `control_incendio` | Control de incendio |
| | `logistica_traslado` | Logística y traslado |
| `estado` de unidad | `disponible`, `ocupada`, `mantenimiento`, `fuera_servicio` | Disponible, Ocupada, Mantenimiento, Fuera de servicio |

### Inventario (pantalla 4)

`GET {RECURSOS_URL}/v1/inventario`

```json
{
  "total_unidades": 16, "operativas": 12, "porcentaje_operativo": 75,
  "por_estado": { "disponible": 12, "ocupada": 0, "mantenimiento": 2, "fuera_servicio": 2 },
  "por_categoria": [
    { "categoria": "vehiculo_socorro", "total": 6, "disponible": 5, "ocupada": 0, "mantenimiento": 0, "fuera_servicio": 1 }
  ],
  "personal": { "total": 48, "disponible": 38 }
}
```

- `por_categoria` trae siempre las cuatro categorías, aunque alguna esté en cero.
- "Operativas" son las disponibles más las ocupadas. Usa `porcentaje_operativo` tal como viene.
- El personal se cuenta en personas, aparte de las unidades. No lo sumes al total de unidades.
- El operador **no** modifica el inventario: registrar unidades y pasarlas a mantenimiento es tarea del administrador. Los botones `+` y `-` del mockup no tienen ruta para el operador; quítalos o déjalos solo como navegación al listado.

Para listar las unidades de una categoría: `GET {RECURSOS_URL}/v1/unidades?categoria=vehiculo_socorro`. También se puede filtrar por `estado` y `especialidad`.

```json
{
  "total": 1, "pagina": 1, "limite": 50,
  "elementos": [
    {
      "id": "e81b4c27-9d03-4a6f-b5e2-6c0f1a8d7392", "nombre": "Brigada Central", "categoria": "brigada",
      "especialidades": ["rescate_busqueda", "atencion_medica"], "personal": 6, "estado": "disponible",
      "base": { "latitud": 7.888611, "longitud": -72.496944, "direccion": "Estación de Bomberos, Av. 0, Cúcuta" }
    }
  ]
}
```

### Unidades cercanas a un reporte (opcional)

Acordado con el equipo de Tópicos: la sección "Equipos cercanos disponibles" **sale de la pantalla de Apoyo**. Esta ruta queda disponible por si la quieren usar al tomar un reporte, para elegir qué vehículos o equipos enviar.

`GET {RECURSOS_URL}/v1/unidades?cerca_de={id_solicitud}&estado=disponible&especialidad=rescate_busqueda`

Con `cerca_de`, la lista viene ordenada de la más cercana a la más lejana y cada unidad trae dos campos más:

```json
{ "distancia_km": 2.4, "tiempo_estimado_min": 5 }
```

La distancia es en línea recta y el tiempo supone 30 km/h. Muéstralos como aproximados: "2,4 km · ~5 min". Pueden venir en `null` si el reporte solo tiene dirección escrita.

### Asignar unidades al tomar un reporte

Tomar un reporte y asignarle unidades son dos llamadas separadas:

1. `PATCH {ASISTENCIA_URL}/v1/solicitudes/{id}/estado` con `{"estado": "en_atencion"}`.
2. `POST {RECURSOS_URL}/v1/asignaciones` con las unidades elegidas:

```json
{ "solicitud_id": "3f6b2c1e-8a4d-4b7e-9c55-1d2e3f4a5b6c", "unidad_ids": ["e81b4c27-9d03-4a6f-b5e2-6c0f1a8d7392"] }
```

Responde 201 con la asignación y sus unidades, ya en estado `ocupada`. Si el paso 2 falla, el reporte sigue tomado: muestra el error y deja reintentar la asignación sin volver a tomar el reporte.

- Es **todo o nada**: si una sola unidad dejó de estar disponible, no se asigna ninguna y llega 409 `UNIDAD_NO_DISPONIBLE`. En `error.detalles.no_disponibles` viene la lista con `id`, `nombre` y `estado`. Recarga los equipos cercanos y deja elegir de nuevo.
- Solo el responsable del reporte asigna. Otro operador recibe 403 `NO_ES_RESPONSABLE`.
- Un reporte que no está en atención responde 409 `SOLICITUD_NO_EN_ATENCION`.
- Máximo 10 unidades por asignación.

### Liberar unidades al cerrar un reporte

Las unidades no se liberan solas. Después de marcar el reporte como `atendido` o `descartado`:

1. `GET {RECURSOS_URL}/v1/asignaciones?solicitud_id={id}&estado=activa`. Trae también las asignaciones que crearon otros operadores por un pedido de apoyo.
2. Para cada una: `PATCH {RECURSOS_URL}/v1/asignaciones/{id_asignacion}` con `{"estado": "finalizada"}`. Sus unidades vuelven a `disponible`.

Si alguna falla, reintenta. Un 409 `ASIGNACION_FINALIZADA` significa que ya estaba liberada y se puede ignorar.

### Apoyo entre compañeros (pantalla 5): por cupos de personas

El esquema lo propusieron ustedes: un pedido pide N personas, cada operador que decide ir ocupa los cupos de las personas que lleva, el pedido sigue abierto mientras falten ("Faltan 2 de 3") y pasa a **cubierta** al completarse. Nadie se suma dos veces.

**Pedir refuerzos:** `POST {RECURSOS_URL}/v1/solicitudes-apoyo`

```json
{
  "solicitud_id": "3f6b2c1e-8a4d-4b7e-9c55-1d2e3f4a5b6c",
  "tipos_apoyo": ["rescate_busqueda", "logistica_traslado"],
  "personal_adicional": 3,
  "prioridad": "alto",
  "mensaje": "Se necesita equipo con herramientas de corte, hay dos personas atrapadas."
}
```

- `personal_adicional` son los cupos: de 1 a 100.
- `prioridad` usa la **misma escala que la severidad**: `critico`, `alto`, `medio`, `bajo`. El mockup muestra Alta, Media y Baja; cámbialo a los cuatro niveles. "alta" responde 422.
- Solo lo pide el responsable de un reporte en atención. El selector "Emergencia a atender" debe listar solo sus reportes en atención.
- **No pidas la ubicación en el formulario.** El backend copia la dirección y las coordenadas de la emergencia; nadie tiene que escribirlas.

**Ver los pedidos:** `GET {RECURSOS_URL}/v1/solicitudes-apoyo?orden=distancia`

```json
{
  "total": 1, "pagina": 1, "limite": 50,
  "referencia": { "solicitud_id": "9c0e...", "codigo": "SEN-0051" },
  "elementos": [
    {
      "id": "4b9e1d70-2c8a-4f35-8e16-d07a3b5c9f21",
      "codigo_solicitud": "SEN-0042",
      "tipos_apoyo": ["rescate_busqueda"],
      "personal_adicional": 3, "personal_asignado": 1, "faltan": 2,
      "prioridad": "alto", "estado": "abierta",
      "mensaje": "Se necesita equipo con herramientas de corte.",
      "ubicacion": { "latitud": 7.893912, "longitud": -72.507834, "direccion": "Calle 10 # 4-32, barrio La Cabrera, Cúcuta" },
      "distancia_km": 1.8,
      "aceptado_por_mi": false,
      "aceptaciones": [ { "operador": { "id": "...", "nombre_completo": "Diego Pacheco" }, "personas": 1, "asignacion_id": null, "fecha": "2026-11-20T14:02:00Z" } ],
      "solicitante": { "id": "...", "nombre_completo": "Laura Sanjuán" },
      "creada_en": "2026-11-20T14:00:00Z"
    }
  ]
}
```

- Muestra en cada tarjeta la **dirección**, la **distancia** y "Faltan {faltan} de {personal_adicional}". Con eso cada operador decide si va.
- `distancia_km` se mide desde la emergencia que **ese operador** está atendiendo (`referencia`). Si no atiende ninguna, viene en `null` y `referencia` también: muestra solo la dirección.
- `orden=distancia` pone primero los más cercanos; sin el parámetro se ordena por prioridad. `estado` puede ser `abierta` (por defecto), `cubierta` o `cancelada`.
- Si `aceptado_por_mi` es `true`, cambia el botón por "Ya te sumaste".
- El detalle de un pedido es `GET {RECURSOS_URL}/v1/solicitudes-apoyo/{id}`, con la misma forma.

**Sumarse ("Voy"):** `POST {RECURSOS_URL}/v1/solicitudes-apoyo/{id}/aceptaciones`

```json
{ "personas": 1 }
```

- `personas` es lo único que cuenta para los cupos (1 por defecto). Pregúntalo con un selector "¿Con cuántas personas vas?".
- Opcionalmente puede enviar vehículos o equipos con `"unidad_ids": [...]`. Quedan asignados a la emergencia, pero **no** cambian el conteo de personas.
- Responde 201 con el pedido actualizado. Si con esta aceptación se completan los cupos, `estado` viene en `cubierta`.

**Cancelar:** quien lo pidió envía `{"estado": "cancelada"}` a `PATCH {RECURSOS_URL}/v1/solicitudes-apoyo/{id}`. Solo cierra los cupos que faltan: quienes ya aceptaron siguen yendo.

| HTTP y `codigo` | Qué mostrar |
|---|---|
| 409 `APOYO_CUBIERTO` | "Esta solicitud de apoyo ya está cubierta en su totalidad". Viene así en `mensaje`. Recarga la lista. |
| 409 `YA_ACEPTADO` | "Ya te sumaste a este pedido". |
| 409 `APOYO_CANCELADO` | "Quien pidió el apoyo lo canceló". |
| 403 `ES_EL_SOLICITANTE` | "No puedes sumarte a tu propio pedido". |
| 403 `NO_ES_SOLICITANTE` | "Solo quien pidió el apoyo puede cancelarlo". |
| 409 `SOLICITUD_NO_EN_ATENCION` | "El reporte ya fue cerrado". |
| 409 `UNIDAD_NO_DISPONIBLE` | Alguna unidad enviada ya no está disponible; no se sumó nada. Recarga y vuelve a intentar. |

La lista de pedidos se actualiza sola con los eventos `apoyo.solicitado` y `apoyo.actualizado` del canal en tiempo real (sección Alertas).

## Alertas: tiempo real y notificaciones

`ALERTAS_URL` = `https://sentir-alertas.onrender.com`. Agrégala a `BuildConfig` como las demás.

### Canal en tiempo real

1. Después de iniciar sesión, abre un WebSocket con OkHttp a `wss://sentir-alertas.onrender.com/v1/canal`.
2. En los primeros 5 segundos envía el token **como mensaje**, nunca en la URL:

```json
{ "tipo": "autenticar", "token": "eyJhbGciOiJIUzI1NiIs..." }
```

3. El servidor responde `{"tipo": "autenticado", "rol": "operador"}`. Desde ahí, llegan eventos.
4. Cada 30 segundos envía `{"tipo": "ping"}`; el servidor contesta `{"tipo": "pong"}`.

Si el servidor rechaza la conexión, **primero envía un mensaje de error** y después cierra:

```json
{ "tipo": "error", "codigo": "NO_AUTENTICADO", "mensaje": "Se esperaba {\"tipo\": \"autenticar\", \"token\": ...} con un token válido." }
```

- `NO_AUTENTICADO`: el token falta o ya no es válido. Borra el token, vuelve al inicio de sesión y **no reconectes**.
- `ROL_NO_PERMITIDO`: el token no es de operador. Igual que el anterior.
- Decide con el mensaje y no con el código de cierre (4401 o 4403): el proxy de Render no siempre reenvía el código.

Render apaga el servicio gratuito tras 15 minutos sin uso: la primera conexión puede tardar hasta un minuto. Usa un `connectTimeout` de 60 segundos para el WebSocket.

### Eventos

Todos llegan en el mismo sobre:

```json
{
  "tipo": "evento",
  "id_evento": "5d2a8f60-3b7c-4e19-9a04-c81f6e2b7d35",
  "nombre": "solicitud.creada",
  "version": 1,
  "fecha": "2026-11-20T13:42:03Z",
  "datos": { "id": "3f6b2c1e-8a4d-4b7e-9c55-1d2e3f4a5b6c", "codigo": "SEN-0042", "estado": "pendiente", "severidad": "alto" }
}
```

| `nombre` | Qué hacer en la app |
|---|---|
| `solicitud.creada` | Agregar la tarjeta a la bandeja. `datos` tiene la misma forma que un elemento de `GET /v1/solicitudes`. |
| `solicitud.estado_cambiado` | Mover la tarjeta: `estado_nuevo` dice a qué pestaña va; `responsable` dice quién la tomó. |
| `solicitud.severidad_cambiada` | Cambiar la etiqueta de severidad y reordenar. |
| `apoyo.solicitado` | Agregar el pedido a la pestaña Apoyo. |
| `apoyo.actualizado` | Actualizar "Faltan X de Y" y el estado (`cubierta`, `cancelada`). |

Reglas:
- Al conectarte y **en cada reconexión**, pide `GET /v1/solicitudes` y reemplaza la lista: los eventos que pasaron mientras estabas desconectado no se repiten.
- Si recibes un `id_evento` que ya procesaste, ignóralo.
- Si la conexión se cae, reintenta a los 1, 2, 4 y 8 segundos, y luego cada 30.
- Ningún evento trae datos personales ni el perfil médico: para eso se pide el detalle por HTTPS.

### Notificaciones push

Para que el operador se entere con la app cerrada (emergencias críticas o altas y pedidos de apoyo):

1. El equipo SOA entrega `google-services.json`: va en la carpeta `app/`. Agrega el plugin de Google Services y la dependencia `firebase-messaging` (con el BoM de Firebase).
2. Crea el canal de notificaciones de Android con el id `emergencias` e importancia alta.
3. Después de iniciar sesión, obtén el token con `FirebaseMessaging.getInstance().token` y regístralo:

`POST {ALERTAS_URL}/v1/dispositivos` con `{"token_fcm": "...", "plataforma": "android"}` → 201.

4. Al cerrar sesión: `DELETE {ALERTAS_URL}/v1/dispositivos/{token_fcm}` → 204.
5. Si Firebase entrega un token nuevo (`onNewToken`), vuelve a registrarlo.
6. Al tocar la notificación, abre la pantalla con los datos que trae: `evento`, `solicitud_id` o `apoyo_id`, `codigo` y `severidad`. Pide el resto por HTTPS.

Pide permiso de notificaciones (`POST_NOTIFICATIONS`) en Android 13 o superior.

## Errores: forma común

Todos los servicios responden los errores así:

```json
{ "error": { "codigo": "SOLICITUD_YA_TOMADA", "mensaje": "Este reporte ya está siendo atendido por otro operador.", "detalles": { "responsable": { "id": "...", "nombre_completo": "Diego Pacheco" } } } }
```

Decide siempre con `error.codigo`, nunca con el texto de `mensaje`. En un 422, `detalles` es una lista de `{ "campo": ..., "problema": ... }`.

| HTTP | Qué hacer |
|---|---|
| 401 | Borrar el token y volver al inicio de sesión. |
| 403 | Mostrar el mensaje. No reintentar. |
| 404 | "El reporte ya no existe" y volver a la bandeja. |
| 409 | Ver la tabla de la ruta correspondiente. |
| 422 | Error de la app o del formulario; mostrar el `problema` del campo. |
| 429 | Esperar los segundos de `Retry-After`. |
| 503 o sin conexión | "Sin conexión con el servidor" y botón de reintentar. |

La primera petición después de un rato sin uso puede tardar unos segundos, mientras Vercel despierta el servicio. Usa un timeout de lectura de 30 segundos.

## Pantallas y rutas

| Pantalla | Ruta | Estado |
|---|---|---|
| 1. Inicio de sesión | `POST /v1/sesiones` (Identidad) | Disponible |
| 2. Panel de reportes | `GET /v1/solicitudes` (Asistencia) | Disponible |
| 6. Detalle del reporte | `GET /v1/solicitudes/{id}`, `PATCH .../estado`, `PATCH .../severidad`, `POST .../observaciones` | Disponible |
| 3. Persona afectada | `GET /v1/perfiles/{id_ciudadano}` (Personas) | Disponible |
| 4. Inventario | `GET /v1/inventario`, `GET /v1/unidades` (Recursos) | Disponible |
| 5. Apoyo entre compañeros | `POST`, `GET` y `PATCH /v1/solicitudes-apoyo`, `POST .../aceptaciones` (Recursos) | Disponible |
| 6. Asignar y liberar unidades | `POST`, `GET` y `PATCH /v1/asignaciones` (Recursos) | Disponible |
| Tiempo real | WebSocket de Alertas | Disponible |
| Notificaciones push | Firebase Cloud Messaging y `POST /v1/dispositivos` (Alertas) | Disponible en el servidor; falta integrarlo en la app |

## Ejemplo de interfaz Retrofit

```kotlin
interface IdentidadApi {
    @POST("v1/sesiones")
    suspend fun iniciarSesion(@Body credenciales: Credenciales): Sesion
}

interface AsistenciaApi {
    @GET("v1/tipos-emergencia")
    suspend fun tipos(): List<TipoEmergencia>

    @GET("v1/solicitudes")
    suspend fun bandeja(
        @Query("estado") estado: String? = null,       // "atendido,descartado" para el historial
        @Query("severidad") severidad: String? = null, // "critico", "alto", ...
        @Query("pagina") pagina: Int = 1,
        @Query("limite") limite: Int = 50,
    ): Pagina<ResumenSolicitud>

    @GET("v1/solicitudes/{id}")
    suspend fun detalle(@Path("id") id: String): Solicitud

    @PATCH("v1/solicitudes/{id}/estado")
    suspend fun cambiarEstado(@Path("id") id: String, @Body cambio: CambioEstado): Solicitud

    @PATCH("v1/solicitudes/{id}/severidad")
    suspend fun cambiarSeveridad(@Path("id") id: String, @Body cambio: CambioSeveridad): Solicitud

    @POST("v1/solicitudes/{id}/observaciones")
    suspend fun observar(@Path("id") id: String, @Body observacion: NuevaObservacion): Observacion
}

interface PersonasApi {
    @GET("v1/perfiles/{idCiudadano}")
    suspend fun personaAfectada(@Path("idCiudadano") idCiudadano: String): PerfilPersona
}

interface RecursosApi {
    @GET("v1/inventario")
    suspend fun inventario(): Inventario

    @GET("v1/unidades")
    suspend fun unidades(
        @Query("cerca_de") cercaDe: String? = null,
        @Query("estado") estado: String? = null,
        @Query("especialidad") especialidad: String? = null,
        @Query("categoria") categoria: String? = null,
    ): Pagina<Unidad>

    @POST("v1/asignaciones")
    suspend fun asignar(@Body asignacion: NuevaAsignacion): Asignacion

    @GET("v1/asignaciones")
    suspend fun asignaciones(@Query("solicitud_id") solicitudId: String, @Query("estado") estado: String? = "activa"): Pagina<Asignacion>

    @PATCH("v1/asignaciones/{id}")
    suspend fun finalizar(@Path("id") id: String, @Body cambio: CambioAsignacion = CambioAsignacion("finalizada")): Asignacion

    @POST("v1/solicitudes-apoyo")
    suspend fun pedirApoyo(@Body apoyo: NuevoApoyo): Apoyo

    @GET("v1/solicitudes-apoyo")
    suspend fun apoyos(@Query("estado") estado: String = "abierta", @Query("orden") orden: String = "distancia"): ListaApoyos

    @GET("v1/solicitudes-apoyo/{id}")
    suspend fun apoyo(@Path("id") id: String): Apoyo

    @POST("v1/solicitudes-apoyo/{id}/aceptaciones")
    suspend fun sumarme(@Path("id") id: String, @Body aceptacion: Aceptacion): Apoyo // Aceptacion(personas = 1)

    @PATCH("v1/solicitudes-apoyo/{id}")
    suspend fun cancelarApoyo(@Path("id") id: String, @Body cambio: CambioApoyo = CambioApoyo("cancelada")): Apoyo
}

@Serializable
data class CambioEstado(val estado: String, val motivo: String? = null)
```

Usa una instancia de Retrofit por URL base (Identidad, Asistencia, Personas y Recursos), que compartan el mismo `OkHttpClient` con el interceptor del token. Un error HTTP llega como `HttpException`: lee `errorBody()` y conviértelo a la forma común de errores.

## Cómo probar

- Swagger de cada servicio: `/docs`. Inicia sesión en Identidad, copia el `token` y pégalo en **Authorize** de Asistencia.
- El equipo de backend entrega por privado una cuenta de operador de demostración. No la escribas en ningún archivo del repositorio; para pruebas locales usa `local.properties`, que Git ignora.
- Los reportes de prueba existen en producción. Si necesitas más, pídelos al equipo de backend, que los genera con su simulador.
