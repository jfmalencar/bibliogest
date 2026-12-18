package pt.isel.bibliogest.reservas.dominio

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import pt.isel.bibliogest.catalogo.dominio.IRepositorioExemplar
import pt.isel.bibliogest.catalogo.dominio.IRepositorioObra
import pt.isel.bibliogest.catalogo.dominio.ObraInexistenteException
import pt.isel.bibliogest.contas.dominio.IRepositorioRequisitante
import pt.isel.bibliogest.contas.dominio.RequisitanteInexistenteException
import pt.isel.bibliogest.contas.dominio.exigirContaAtiva
import java.time.Clock
import java.time.LocalDateTime

/** UC03 -- Reservar Obra Bibliográfica e UC07 -- Cancelar Reserva. */
@Service
class ServicoReserva(
    private val obras: IRepositorioObra,
    private val exemplares: IRepositorioExemplar,
    private val requisitantes: IRepositorioRequisitante,
    private val reservas: IRepositorioReserva,
    private val atribuicao: ServicoAtribuicaoReserva,
    private val relogio: Clock,
) {
    /**
     * UC03. A obra fica bloqueada até ao fim da operação, tal como no UC06: assim, um exemplar devolvido ao
     * mesmo tempo ou fica disponível antes (e a reserva é recusada, cenário 2a) ou depois (e é atribuído a
     * esta reserva). Duas reservas da mesma pessoa em simultâneo esbarram no índice único (RS09).
     */
    @Transactional
    fun reservarObra(
        idRequisitante: Long,
        idObra: Long,
    ): DTOConfirmacaoReserva {
        val obra = obras.obterPorId(idObra) ?: throw ObraInexistenteException()
        obras.bloquear(idObra)
        if (exemplares.existeExemplarDisponivel(idObra)) throw ObraDisponivelException()

        val requisitante = requisitantes.obterPorId(idRequisitante) ?: throw RequisitanteInexistenteException()
        requisitante.exigirContaAtiva()
        if (reservas.existeReservaAtiva(idRequisitante, idObra)) throw ReservaDuplicadaException()

        val reserva = reservas.guardar(Reserva(obra, requisitante, LocalDateTime.now(relogio)))
        return DTOConfirmacaoReserva(reserva.id, idObra, obra.nomeObra, reservas.posicaoNaFila(reserva))
    }

    /** UC07, passo 1: as reservas que o requisitante pode cancelar. */
    @Transactional(readOnly = true)
    fun listarReservasAtivas(idRequisitante: Long): List<DTOReserva> =
        reservas.listarAtivas(idRequisitante).map {
            DTOReserva(
                idReserva = it.id,
                idObra = it.obra.id,
                nomeObra = it.obra.nomeObra,
                estado = it.estado,
                dataReserva = it.dataReserva,
                posicaoFila = if (it.estado == EstadoReserva.PENDENTE) reservas.posicaoNaFila(it) else null,
                dataLimiteLevantamento = it.dataLimiteLevantamento,
            )
        }

    /**
     * UC07, passos 5 e 6. Se a reserva já tinha exemplar (cenário 5a), o UC06 entrega-o à reserva seguinte ou
     * deixa-o disponível. A confirmação (cenário 4a) é da vista: aqui chega só o cancelamento confirmado.
     */
    @Transactional
    fun cancelarReserva(
        idRequisitante: Long,
        idReserva: Long,
    ) {
        val reserva =
            reservas.obterPorId(idReserva)?.takeIf { it.requisitante.id == idRequisitante }
                ?: throw ReservaInexistenteException()
        obras.bloquear(reserva.obra.id)
        val exemplar = reserva.exemplar.takeIf { reserva.estado == EstadoReserva.AGUARDANDO_LEVANTAMENTO }
        reserva.cancelar()
        reservas.guardar(reserva)
        if (exemplar != null) atribuicao.atribuirExemplar(exemplar)
    }
}
