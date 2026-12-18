package pt.isel.bibliogest.reservas.dados

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import pt.isel.bibliogest.contas.dominio.EstadoConta
import pt.isel.bibliogest.reservas.dominio.EstadoReserva
import pt.isel.bibliogest.reservas.dominio.IRepositorioReserva
import pt.isel.bibliogest.reservas.dominio.Reserva
import java.time.LocalDateTime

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

    fun existsByRequisitanteIdAndObraIdAndEstadoIn(
        idRequisitante: Long,
        idObra: Long,
        estados: Collection<EstadoReserva>,
    ): Boolean

    fun findByRequisitanteIdAndEstadoInOrderByDataReservaAscIdAsc(
        idRequisitante: Long,
        estados: Collection<EstadoReserva>,
    ): List<Reserva>

    /** As reservas que o UC06 atende antes desta, incluindo ela própria: a mesma ordem da fila de espera. */
    @Query(
        """
        select count(r) from Reserva r
        where r.obra.id = :idObra and r.estado = :pendente and r.requisitante.estadoConta = :ativa
          and (r.dataReserva < :data or (r.dataReserva = :data and r.id <= :id))
        """,
    )
    fun contarAte(
        idObra: Long,
        data: LocalDateTime,
        id: Long,
        pendente: EstadoReserva = EstadoReserva.PENDENTE,
        ativa: EstadoConta = EstadoConta.ATIVA,
    ): Long

    @Query("select r.id from Reserva r where r.estado = :estado and r.dataLimiteLevantamento < :agora order by r.id")
    fun idsComPrazoAntesDe(
        agora: LocalDateTime,
        estado: EstadoReserva = EstadoReserva.AGUARDANDO_LEVANTAMENTO,
    ): List<Long>
}

@Repository
internal class RepositorioReservaDAO(
    private val jpa: ReservaJpa,
) : IRepositorioReserva {
    override fun obterPorId(idReserva: Long): Reserva? = jpa.findById(idReserva).orElse(null)

    override fun obterReservaAguardando(idExemplar: Long) =
        jpa.findFirstByExemplarIdAndEstado(idExemplar, EstadoReserva.AGUARDANDO_LEVANTAMENTO)

    override fun obterReservaPendenteMaisAntiga(idObra: Long) =
        jpa.findFirstByObraIdAndEstadoAndRequisitanteEstadoContaOrderByDataReservaAscIdAsc(
            idObra,
            EstadoReserva.PENDENTE,
            EstadoConta.ATIVA,
        )

    override fun existeReservaAtiva(
        idRequisitante: Long,
        idObra: Long,
    ) = jpa.existsByRequisitanteIdAndObraIdAndEstadoIn(idRequisitante, idObra, ATIVAS)

    override fun posicaoNaFila(reserva: Reserva) =
        jpa.contarAte(reserva.obra.id, reserva.dataReserva, reserva.id).toInt()

    override fun listarAtivas(idRequisitante: Long) =
        jpa.findByRequisitanteIdAndEstadoInOrderByDataReservaAscIdAsc(idRequisitante, ATIVAS)

    override fun idsAguardandoComPrazoUltrapassado(agora: LocalDateTime) = jpa.idsComPrazoAntesDe(agora)

    override fun guardar(reserva: Reserva): Reserva = jpa.save(reserva)

    private companion object {
        val ATIVAS = listOf(EstadoReserva.PENDENTE, EstadoReserva.AGUARDANDO_LEVANTAMENTO)
    }
}
