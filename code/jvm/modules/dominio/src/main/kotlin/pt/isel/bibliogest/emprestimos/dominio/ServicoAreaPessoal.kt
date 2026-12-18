package pt.isel.bibliogest.emprestimos.dominio

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import pt.isel.bibliogest.catalogo.dominio.DTOPagina
import pt.isel.bibliogest.catalogo.dominio.TipoObra
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** UC08, passo 3. [atrasado] também quando a verificação de prazos ainda não o marcou como EM_ATRASO. */
data class DTOEmprestimoAtivo(
    val idEmprestimo: Long,
    val idObra: Long,
    val nomeObra: String,
    val tipoObra: TipoObra,
    val capa: String?,
    val dataEmprestimo: LocalDate,
    val dataLimiteDevolucao: LocalDate,
    val atrasado: Boolean,
    val diasAtraso: Long,
)

/** UC08, passo 5. */
data class DTOEmprestimoConcluido(
    val idEmprestimo: Long,
    val idObra: Long,
    val nomeObra: String,
    val tipoObra: TipoObra,
    val capa: String?,
    val dataEmprestimo: LocalDate,
    val dataLimiteDevolucao: LocalDate,
    val dataDevolucao: LocalDateTime,
    val devolvidoComAtraso: Boolean,
)

/**
 * UC08 -- Consultar Empréstimos e Histórico. Só lê, e só os empréstimos do requisitante da sessão (RS12):
 * o identificador vem sempre da sessão, nunca do pedido.
 */
@Service
@Transactional(readOnly = true)
class ServicoAreaPessoal(
    private val emprestimos: IRepositorioEmprestimo,
    private val relogio: Clock,
) {
    fun listarEmprestimosAtivos(idRequisitante: Long): List<DTOEmprestimoAtivo> {
        val hoje = LocalDate.now(relogio)
        return emprestimos.listarAtivos(idRequisitante).map {
            val obra = it.exemplar.obra
            DTOEmprestimoAtivo(
                idEmprestimo = it.id,
                idObra = obra.id,
                nomeObra = obra.nomeObra,
                tipoObra = obra.tipo,
                capa = obra.capa,
                dataEmprestimo = it.dataEmprestimo,
                dataLimiteDevolucao = it.dataLimiteDevolucao,
                atrasado = it.estado == EstadoEmprestimo.EM_ATRASO || it.estaAtrasadoEm(hoje),
                diasAtraso = ChronoUnit.DAYS.between(it.dataLimiteDevolucao, hoje).coerceAtLeast(0),
            )
        }
    }

    fun consultarHistorico(
        idRequisitante: Long,
        pagina: Int,
        tamanho: Int,
    ): DTOPagina<DTOEmprestimoConcluido> {
        val resultado =
            emprestimos.historico(idRequisitante, pagina.coerceAtLeast(0), tamanho.coerceIn(1, TAMANHO_MAXIMO))
        return DTOPagina(
            itens =
                resultado.itens.map {
                    val obra = it.exemplar.obra
                    val devolucao = checkNotNull(it.dataDevolucaoEfetiva)
                    DTOEmprestimoConcluido(
                        idEmprestimo = it.id,
                        idObra = obra.id,
                        nomeObra = obra.nomeObra,
                        tipoObra = obra.tipo,
                        capa = obra.capa,
                        dataEmprestimo = it.dataEmprestimo,
                        dataLimiteDevolucao = it.dataLimiteDevolucao,
                        dataDevolucao = devolucao,
                        devolvidoComAtraso = devolucao.toLocalDate().isAfter(it.dataLimiteDevolucao),
                    )
                },
            pagina = resultado.pagina,
            tamanho = resultado.tamanho,
            total = resultado.total,
        )
    }

    companion object {
        const val TAMANHO_MAXIMO = 50
    }
}
