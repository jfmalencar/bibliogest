package pt.isel.bibliogest.reservas.dominio

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional
import pt.isel.bibliogest.catalogo.dominio.Exemplar
import pt.isel.bibliogest.catalogo.dominio.IRepositorioExemplar
import pt.isel.bibliogest.catalogo.dominio.IRepositorioObra
import pt.isel.bibliogest.comum.dominio.RegrasBiblioteca
import java.time.Clock
import java.time.LocalDateTime

data class ResultadoAtribuicao(
    val estadoExemplar: EstadoOperacional,
    val idReserva: Long?,
)

/** UC06 -- Atribuir Exemplar a Reserva. Incluído pelo UC02, UC07 e UC09. */
@Service
class ServicoAtribuicaoReserva(
    private val obras: IRepositorioObra,
    private val reservas: IRepositorioReserva,
    private val exemplares: IRepositorioExemplar,
    private val regras: RegrasBiblioteca,
    private val relogio: Clock,
) {
    /** Corre sempre dentro da operação do serviço que o invoca. */
    @Transactional(propagation = Propagation.MANDATORY)
    fun atribuirExemplar(exemplar: Exemplar): ResultadoAtribuicao {
        obras.bloquear(exemplar.obra.id)
        val reserva = reservas.obterReservaPendenteMaisAntiga(exemplar.obra.id)

        if (reserva == null) {
            exemplar.ficarDisponivel()
            exemplares.guardar(exemplar)
            return ResultadoAtribuicao(EstadoOperacional.DISPONIVEL, null)
        }

        reserva.atribuir(exemplar, LocalDateTime.now(relogio).plusDays(regras.prazoLevantamentoDias.toLong()))
        exemplar.reservar()
        reservas.guardar(reserva)
        exemplares.guardar(exemplar)
        return ResultadoAtribuicao(EstadoOperacional.RESERVADO, reserva.id)
    }
}
