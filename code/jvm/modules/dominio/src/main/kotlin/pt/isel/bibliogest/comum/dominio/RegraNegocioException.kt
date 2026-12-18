package pt.isel.bibliogest.comum.dominio

/** Indica à camada de apresentação de que tipo é a recusa, sem o domínio conhecer o HTTP. */
enum class Categoria {
    /** O recurso pedido não existe. */
    INEXISTENTE,

    /** O estado atual dos dados não permite a operação. */
    CONFLITO,

    /** Uma regra da biblioteca impede a operação. */
    REGRA_NAO_CUMPRIDA,
}

/** Recusa de uma operação por uma regra de negócio. O [codigo] identifica o motivo e o frontend traduz-o. */
abstract class RegraNegocioException(
    val codigo: String,
    val categoria: Categoria,
    mensagem: String,
) : RuntimeException(mensagem)

/** Alteração de estado que o modelo de dinâmica não permite (Arquitetura, capítulo 3). */
class TransicaoEstadoInvalidaException(
    entidade: String,
    estado: Enum<*>,
    operacao: String,
) : RegraNegocioException("TRANSICAO_INVALIDA", Categoria.CONFLITO, "$entidade em $estado não permite $operacao")

internal fun exigirEstado(
    entidade: String,
    estado: Enum<*>,
    operacao: String,
    vararg permitidos: Enum<*>,
) {
    if (estado !in permitidos) throw TransicaoEstadoInvalidaException(entidade, estado, operacao)
}
