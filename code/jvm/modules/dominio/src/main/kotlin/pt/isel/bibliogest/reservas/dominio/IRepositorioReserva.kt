package pt.isel.bibliogest.reservas.dominio

interface IRepositorioReserva {
    /** A reserva que aguarda o levantamento deste exemplar, se existir. */
    fun obterReservaAguardando(idExemplar: Long): Reserva?

    /** UC06: a reserva pendente mais antiga da obra, ignorando as de contas suspensas (cenário 2a). */
    fun obterReservaPendenteMaisAntiga(idObra: Long): Reserva?

    fun guardar(reserva: Reserva): Reserva
}
