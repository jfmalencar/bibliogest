package pt.isel.bibliogest.catalogo.dominio

enum class EstadoOperacional {
    DISPONIVEL,
    EMPRESTADO,
    RESERVADO,
    EM_MANUTENCAO,
    PERDIDO,
}

enum class EstadoConservacao {
    BOM_ESTADO,
    DANIFICADO,
}
