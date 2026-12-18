package pt.isel.bibliogest.contas.dominio

import pt.isel.bibliogest.comum.dominio.Categoria
import pt.isel.bibliogest.comum.dominio.RegraNegocioException

/** UC01 e UC03, cenário 3a: a conta está suspensa (regra de negócio 4). */
class ContaInativaException :
    RegraNegocioException("CONTA_INATIVA", Categoria.REGRA_NAO_CUMPRIDA, "A conta do requisitante está suspensa")

class RequisitanteInexistenteException :
    RegraNegocioException("REQUISITANTE_INEXISTENTE", Categoria.INEXISTENTE, "O requisitante não existe")

fun Requisitante.exigirContaAtiva() {
    if (estadoConta != EstadoConta.ATIVA) throw ContaInativaException()
}
