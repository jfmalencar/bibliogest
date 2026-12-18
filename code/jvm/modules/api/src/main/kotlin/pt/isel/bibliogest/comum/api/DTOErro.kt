package pt.isel.bibliogest.comum.api

import com.fasterxml.jackson.annotation.JsonInclude

/**
 * Corpo de todas as respostas de erro. O frontend traduz o [codigo]; a [mensagem] serve para diagnóstico.
 * [campos] só aparece quando a recusa diz respeito a campos de um formulário.
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
data class DTOErro(
    val codigo: String,
    val mensagem: String,
    val campos: List<String> = emptyList(),
)
