# SENTIR: app Android del equipo de emergencias

Instrucciones para el agente de programación (OpenCode u otro) que trabaje en este repositorio. Las preparó el equipo de backend (Arquitectura Orientada a Servicios) a partir de los contratos de servicios v0.2 y de lo que está publicado en producción. Si algo de este archivo choca con lo que el usuario pide, pregúntale antes de cambiarlo.

## El proyecto

App Android para el **operador del equipo de emergencias**: inicia sesión, ve la bandeja de reportes, abre el detalle, toma un reporte y lo marca como atendido o descartado. No hay app para el ciudadano; sus reportes los genera un simulador del backend.

- Lenguaje: Kotlin. Interfaz: Jetpack Compose con Material 3. Navegación: Navigation 3.
- HTTP: Retrofit con OkHttp. JSON: kotlinx.serialization (o Moshi), siempre con el nombre exacto del campo.
- Paquete: `co.edu.ufpso.sentir`. No lo cambies: la app se registra con ese nombre en Firebase.

## Estado del backend

El backend tiene cinco servicios y **hoy tres están publicados**:

- **Disponibles:** Identidad (inicio de sesión), Asistencia (bandeja, detalle y gestión de reportes) y Personas (persona afectada y perfil médico). Con ellos se pueden construir las pantallas 1, 2, 3 y 6.
- **En desarrollo:** Recursos (pantallas 4 y 5, inventario y apoyo entre compañeros) y Alertas (tiempo real y notificaciones push).

Para las pantallas 4 y 5, construye la interfaz con datos de ejemplo y deja la llamada a la API como `TODO(backend)`. Este archivo se actualizará con sus rutas cuando estén publicados.

## Reglas que no se rompen

1. **La app nunca se conecta a la base de datos.** Nada de Supabase, PostgreSQL, JDBC ni SDK de base de datos. Todo pasa por la API HTTPS de los servicios. Si una tarea parece pedir acceso a la base, detente y pregunta.
2. **No inventes rutas ni campos.** Usa solo lo que aparece en este archivo o en el OpenAPI de cada servicio (`/openapi.json`). Si falta algo, deja un `TODO(backend)` y avísale al usuario.
3. **Ninguna credencial en el código.** Ni contraseñas, ni tokens, ni la cuenta de demostración, ni en el código, ni en `strings.xml`, ni en pruebas. Las URL base van en `BuildConfig` (`IDENTIDAD_URL`, `ASISTENCIA_URL` y `PERSONAS_URL` en `build.gradle.kts`).
4. **El token vive en memoria o cifrado.** Guárdalo con DataStore cifrado o con Android Keystore. Nunca en `SharedPreferences` en texto plano.
5. **No escribas datos sensibles en los logs.** Ni el token, ni el encabezado `Authorization`, ni datos del perfil médico. Si usas `HttpLoggingInterceptor`, ponlo en `Level.BASIC` y quita `Authorization` con `redactHeader`.
6. **Nada de consultas periódicas.** Está acordado que la app no consulta la API con un temporizador. Mientras no exista el canal en tiempo real, la bandeja se recarga al abrir la pantalla y con deslizar para actualizar.
7. Solo HTTPS. No agregues `usesCleartextTraffic`.

## Servicios

| Servicio | URL base | Estado |
|---|---|---|
| Identidad | `https://sentirbk.vercel.app` | En producción |
| Asistencia | `https://sentirbk-y7ar.vercel.app` | En producción |
| Personas | `https://sentirbk-ol4u.vercel.app` | En producción |
| Recursos | por definir | En desarrollo |
| Alertas (WebSocket y push) | por definir | En desarrollo |

Cada servicio publica su documentación en `/docs` (Swagger) y su contrato en `/openapi.json`. Para Recursos y Alertas, prepara la capa de datos con interfaces y `TODO(backend)`, pero no llames a URL inventadas.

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
| 4. Inventario | `GET /v1/inventario` (Recursos) | Pendiente |
| 5. Apoyo entre compañeros | `POST /v1/solicitudes-apoyo`, `GET /v1/unidades?cerca_de=...` (Recursos) | Pendiente |
| Tiempo real | WebSocket de Alertas | Pendiente |
| Notificaciones push | Firebase Cloud Messaging y `POST /v1/dispositivos` (Alertas) | Pendiente |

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

@Serializable
data class CambioEstado(val estado: String, val motivo: String? = null)
```

Usa una instancia de Retrofit por URL base (Identidad, Asistencia y Personas), que compartan el mismo `OkHttpClient` con el interceptor del token. Un error HTTP llega como `HttpException`: lee `errorBody()` y conviértelo a la forma común de errores.

## Cómo probar

- Swagger de cada servicio: `/docs`. Inicia sesión en Identidad, copia el `token` y pégalo en **Authorize** de Asistencia.
- El equipo de backend entrega por privado una cuenta de operador de demostración. No la escribas en ningún archivo del repositorio; para pruebas locales usa `local.properties`, que Git ignora.
- Los reportes de prueba existen en producción. Si necesitas más, pídelos al equipo de backend, que los genera con su simulador.
