package pt.isel.bibliogest.reservas.dominio

import java.time.LocalDateTime

/** UC03, passo 5. */
data class DTOConfirmacaoReserva(
    val idReserva: Long,
    val idObra: Long,
    val nomeObra: String,
    val posicaoFila: Int,
)

/** UC07, passos 1 a 3: uma reserva ativa vista pelo titular. */
data class DTOReserva(
    val idReserva: Long,
    val idObra: Long,
    val nomeObra: String,
    val estado: EstadoReserva,
    val dataReserva: LocalDateTime,
    /** Só nas reservas pendentes. */
    val posicaoFila: Int?,
    /** Só nas reservas que aguardam levantamento. */
    val dataLimiteLevantamento: LocalDateTime?,
)
