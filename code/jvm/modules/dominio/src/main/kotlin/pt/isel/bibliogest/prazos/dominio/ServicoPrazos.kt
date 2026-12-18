package pt.isel.bibliogest.prazos.dominio

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionOperations
import pt.isel.bibliogest.catalogo.dominio.IRepositorioObra
import pt.isel.bibliogest.emprestimos.dominio.EstadoEmprestimo
import pt.isel.bibliogest.emprestimos.dominio.IRepositorioEmprestimo
import pt.isel.bibliogest.reservas.dominio.EstadoReserva
import pt.isel.bibliogest.reservas.dominio.IRepositorioReserva
import pt.isel.bibliogest.reservas.dominio.ServicoAtribuicaoReserva
import java.time.LocalDateTime

/**
 * Eventos temporais do modelo de dinâmica (Arquitetura, capítulo 3): empréstimos que passam a EM_ATRASO e
 * reservas que expiram. Cada registo é tratado numa transação própria: se outra operação o alterar ao mesmo
 * tempo (uma devolução, um cancelamento), só esse falha, e é tratado na verificação seguinte.
 */
@Service
class ServicoPrazos(
    private val emprestimos: IRepositorioEmprestimo,
    private val reservas: IRepositorioReserva,
    private val obras: IRepositorioObra,
    private val atribuicao: ServicoAtribuicaoReserva,
    private val transacoes: TransactionOperations,
) {
    private val registo = LoggerFactory.getLogger(ServicoPrazos::class.java)

    /** Devolve quantos empréstimos passaram a EM_ATRASO. */
    fun verificarAtrasos(dataAtual: LocalDateTime): Int {
        val hoje = dataAtual.toLocalDate()
        val ids = transacoes.execute { emprestimos.idsAtivosComPrazoUltrapassado(hoje) }.orEmpty()
        return ids.count { id ->
            tentar("empréstimo $id") {
                val emprestimo = emprestimos.obterPorId(id)
                if (emprestimo?.estado != EstadoEmprestimo.ATIVO ||
                    !emprestimo.estaAtrasadoEm(hoje)
                ) {
                    return@tentar false
                }
                emprestimo.registarAtraso()
                emprestimos.guardar(emprestimo)
                true
            }
        }
    }

    /** Devolve quantas reservas expiraram. O exemplar de cada uma segue para a reserva seguinte (UC06). */
    fun verificarReservasExpiradas(dataAtual: LocalDateTime): Int {
        val ids = transacoes.execute { reservas.idsAguardandoComPrazoUltrapassado(dataAtual) }.orEmpty()
        return ids.count { id ->
            tentar("reserva $id") {
                val reserva = reservas.obterPorId(id) ?: return@tentar false
                obras.bloquear(reserva.obra.id)
                if (reserva.estado != EstadoReserva.AGUARDANDO_LEVANTAMENTO ||
                    !reserva.prazoUltrapassadoEm(dataAtual)
                ) {
                    return@tentar false
                }
                val exemplar = checkNotNull(reserva.exemplar)
                reserva.expirar(dataAtual)
                reservas.guardar(reserva)
                atribuicao.atribuirExemplar(exemplar)
                true
            }
        }
    }

    private fun tentar(
        descricao: String,
        operacao: () -> Boolean,
    ): Boolean =
        try {
            transacoes.execute { operacao() } == true
        } catch (e: RuntimeException) {
            registo.warn("Verificação de prazos: {} fica para a próxima verificação ({})", descricao, e.message)
            false
        }
}
