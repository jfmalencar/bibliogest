package pt.isel.bibliogest.emprestimos.dominio

import pt.isel.bibliogest.comum.dominio.Categoria
import pt.isel.bibliogest.comum.dominio.RegraNegocioException

/** UC01, cenário 5a. */
class ExemplarIndisponivelException(
    reservadoParaOutro: Boolean,
) : RegraNegocioException(
        if (reservadoParaOutro) "EXEMPLAR_RESERVADO" else "EXEMPLAR_INDISPONIVEL",
        Categoria.CONFLITO,
        if (reservadoParaOutro) {
            "O exemplar está reservado para outro requisitante"
        } else {
            "O exemplar não está disponível"
        },
    )

/** UC01, cenário 5b. */
class LimiteEmprestimosException(
    limite: Int,
) : RegraNegocioException(
        "LIMITE_EMPRESTIMOS",
        Categoria.REGRA_NAO_CUMPRIDA,
        "O requisitante já tem $limite empréstimos ativos",
    )

/** UC02: o exemplar indicado não está emprestado. */
class SemEmprestimoAtivoException :
    RegraNegocioException("SEM_EMPRESTIMO_ATIVO", Categoria.CONFLITO, "O exemplar não tem nenhum empréstimo ativo")
