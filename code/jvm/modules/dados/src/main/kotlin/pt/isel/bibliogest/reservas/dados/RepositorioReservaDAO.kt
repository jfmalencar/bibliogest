package pt.isel.bibliogest.reservas.dados

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import pt.isel.bibliogest.contas.dominio.EstadoConta
import pt.isel.bibliogest.reservas.dominio.EstadoReserva
import pt.isel.bibliogest.reservas.dominio.IRepositorioReserva
import pt.isel.bibliogest.reservas.dominio.Reserva

internal interface ReservaJpa : JpaRepository<Reserva, Long> {
    fun findFirstByExemplarIdAndEstado(
        idExemplar: Long,
        estado: EstadoReserva,
    ): Reserva?

    /** A fila de espera: ordem de criação, com o identificador a desempatar reservas do mesmo instante. */
    fun findFirstByObraIdAndEstadoAndRequisitanteEstadoContaOrderByDataReservaAscIdAsc(
        idObra: Long,
        estado: EstadoReserva,
        estadoConta: EstadoConta,
    ): Reserva?
}

@Repository
internal class RepositorioReservaDAO(
    private val jpa: ReservaJpa,
) : IRepositorioReserva {
    override fun obterReservaAguardando(idExemplar: Long) =
        jpa.findFirstByExemplarIdAndEstado(idExemplar, EstadoReserva.AGUARDANDO_LEVANTAMENTO)

    override fun obterReservaPendenteMaisAntiga(idObra: Long) =
        jpa.findFirstByObraIdAndEstadoAndRequisitanteEstadoContaOrderByDataReservaAscIdAsc(
            idObra,
            EstadoReserva.PENDENTE,
            EstadoConta.ATIVA,
        )

    override fun guardar(reserva: Reserva): Reserva = jpa.save(reserva)
}
