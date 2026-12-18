package pt.isel.bibliogest.catalogo.dominio

import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.ManyToOne
import pt.isel.bibliogest.contas.dominio.Bibliotecario
import java.time.LocalDateTime

/**
 * UC09, passo 6: o histórico do exemplar. Cada alteração feita pelo Bibliotecário fica registada com a data,
 * os dois estados, a justificação e quem a fez. Não é alterada nem apagada.
 */
@Entity
class AlteracaoEstadoExemplar(
    @field:ManyToOne(fetch = FetchType.LAZY, optional = false)
    val exemplar: Exemplar,
    val data: LocalDateTime,
    @Enumerated(EnumType.STRING)
    val estadoAnterior: EstadoOperacional,
    /** O estado em que o exemplar ficou: no fim da manutenção pode ser RESERVADO, por causa do UC06. */
    @Enumerated(EnumType.STRING)
    val estadoNovo: EstadoOperacional,
    val justificacao: String,
    @field:ManyToOne(fetch = FetchType.LAZY, optional = false)
    val bibliotecario: Bibliotecario,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0
}

interface IRepositorioAlteracaoEstado {
    /** As alterações do exemplar, das mais recentes para as mais antigas. */
    fun listarPorExemplar(idExemplar: Long): List<AlteracaoEstadoExemplar>

    fun guardar(alteracao: AlteracaoEstadoExemplar): AlteracaoEstadoExemplar
}
