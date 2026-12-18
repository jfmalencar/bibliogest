package pt.isel.bibliogest.contas.dominio

import pt.isel.bibliogest.comum.dominio.Categoria
import pt.isel.bibliogest.comum.dominio.RegraNegocioException

/** UC11, cenário 4b: campos em falta ou com formato inválido. */
class DadosContaInvalidosException(
    campos: List<String>,
) : RegraNegocioException(
        "DADOS_CONTA_INVALIDOS",
        Categoria.REGRA_NAO_CUMPRIDA,
        "Dados da conta inválidos: ${campos.joinToString()}",
        campos,
    )

/** UC11, cenário 4a: o nome de utilizador ou o email (ou ambos) já pertencem a outra conta. */
class CredenciaisEmUsoException(
    campos: List<String>,
) : RegraNegocioException("CREDENCIAIS_EM_USO", Categoria.CONFLITO, "Já em uso: ${campos.joinToString()}", campos)

/**
 * UC11, cenário 4c. A mesma resposta para um código inexistente, utilizado ou expirado: o UC só pede que
 * se diga que o código não é válido e que se peça outro no balcão.
 */
class CodigoNaoAceiteException :
    RegraNegocioException(
        "CODIGO_NAO_ACEITE",
        Categoria.REGRA_NAO_CUMPRIDA,
        "O código de autorização não é válido",
        listOf("codigoAutorizacao"),
    )
