package pt.isel.bibliogest.reservas.dominio

import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.ManyToOne
import jakarta.persistence.Version
import pt.isel.bibliogest.catalogo.dominio.Exemplar
import pt.isel.bibliogest.catalogo.dominio.ObraBibliografica
import pt.isel.bibliogest.comum.dominio.exigirEstado
import pt.isel.bibliogest.contas.dominio.Requisitante
import pt.isel.bibliogest.reservas.dominio.EstadoReserva.AGUARDANDO_LEVANTAMENTO
import pt.isel.bibliogest.reservas.dominio.EstadoReserva.CONCLUIDA
import pt.isel.bibliogest.reservas.dominio.EstadoReserva.PENDENTE
import java.time.LocalDateTime

enum class EstadoReserva {
    PENDENTE,
    AGUARDANDO_LEVANTAMENTO,
    CONCLUIDA,
    CANCELADA,
    EXPIRADA,
}

/**
 * Reserva de uma obra. A posição na fila não é guardada: resulta da [dataReserva].
 * Os métodos são as transições do diagrama de estados da Reserva (Arquitetura, tabela 3.3).
 */
@Entity
class Reserva(
    @field:ManyToOne(optional = false)
    val obra: ObraBibliografica,
    @field:ManyToOne(optional = false)
    val requisitante: Requisitante,
    val dataReserva: LocalDateTime,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

    @Enumerated(EnumType.STRING)
    var estado: EstadoReserva = PENDENTE
        protected set

    @field:ManyToOne
    var exemplar: Exemplar? = null
        protected set

    var dataLimiteLevantamento: LocalDateTime? = null
        protected set

    @Version
    val versao: Long = 0

    /** UC06, passos 3 a 5. */
    fun atribuir(
        exemplar: Exemplar,
        dataLimiteLevantamento: LocalDateTime,
    ) {
        exigirEstado("Reserva", estado, "atribuir exemplar", PENDENTE)
        require(exemplar.obra.id == obra.id) { "O exemplar não é da obra reservada" }
        this.exemplar = exemplar
        this.dataLimiteLevantamento = dataLimiteLevantamento
        estado = AGUARDANDO_LEVANTAMENTO
    }

    /** UC01: o titular levanta o exemplar. */
    fun concluir() {
        exigirEstado("Reserva", estado, "concluir", AGUARDANDO_LEVANTAMENTO)
        estado = CONCLUIDA
    }
}
