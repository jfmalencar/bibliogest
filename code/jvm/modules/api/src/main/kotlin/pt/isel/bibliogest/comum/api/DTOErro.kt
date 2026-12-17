package pt.isel.bibliogest.comum.api

/** Corpo de todas as respostas de erro. O frontend traduz o [codigo]; a [mensagem] serve para diagnóstico. */
data class DTOErro(
    val codigo: String,
    val mensagem: String,
)
