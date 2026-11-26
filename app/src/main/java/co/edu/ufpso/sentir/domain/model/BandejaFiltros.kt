package co.edu.ufpso.sentir.domain.model

enum class BandejaTab(val estado: String?) {
    NUEVAS(null),
    ARCHIVADAS("atendido,descartado"),
}

enum class SeveridadFiltro(val valor: String?) {
    TODOS(null),
    CRITICO("critico"),
    ALTO("alto"),
    MEDIO("medio"),
    BAJO("bajo"),
}
