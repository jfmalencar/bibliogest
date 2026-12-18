package pt.isel.bibliogest.reservas.dominio

import java.time.LocalDateTime

interface IRepositorioReserva {
    fun obterPorId(idReserva: Long): Reserva?

    /** A reserva que aguarda o levantamento deste exemplar, se existir. */
    fun obterReservaAguardando(idExemplar: Long): Reserva?

    /** UC06: a reserva pendente mais antiga da obra, ignorando as de contas suspensas (cenário 2a). */
    fun obterReservaPendenteMaisAntiga(idObra: Long): Reserva?

    /** UC03, passo 3: o requisitante tem uma reserva PENDENTE ou AGUARDANDO_LEVANTAMENTO da obra. */
    fun existeReservaAtiva(
        idRequisitante: Long,
        idObra: Long,
    ): Boolean

    /**
     * UC03, passo 5: a posição de uma reserva pendente na fila, contando só as reservas que o UC06 atenderia
     * antes dela (as de contas suspensas são ignoradas).
     */
    fun posicaoNaFila(reserva: Reserva): Int

    /** As reservas PENDENTE e AGUARDANDO_LEVANTAMENTO do requisitante, por ordem de criação. */
    fun listarAtivas(idRequisitante: Long): List<Reserva>

    /** Verificação de prazos: as reservas que aguardam levantamento com o prazo terminado. */
    fun idsAguardandoComPrazoUltrapassado(agora: LocalDateTime): List<Long>

    fun guardar(reserva: Reserva): Reserva
}
