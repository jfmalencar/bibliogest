package pt.isel.bibliogest.prazos

import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional
import pt.isel.bibliogest.emprestimos.dominio.Emprestimo
import pt.isel.bibliogest.emprestimos.dominio.EstadoEmprestimo
import pt.isel.bibliogest.reservas.dominio.EstadoReserva
import pt.isel.bibliogest.reservas.dominio.Reserva
import pt.isel.bibliogest.testes.Repositorios
import pt.isel.bibliogest.testes.agora
import pt.isel.bibliogest.testes.comEstado
import pt.isel.bibliogest.testes.hoje
import pt.isel.bibliogest.testes.novaObra
import pt.isel.bibliogest.testes.novoExemplar
import pt.isel.bibliogest.testes.novoRequisitante
import kotlin.test.Test
import kotlin.test.assertEquals

class ServicoPrazosTests {
    private val obra = novaObra()
    private val repositorios = Repositorios()
    private val servico = repositorios.servicoPrazos()

    private fun emprestimo(limite: java.time.LocalDate): Emprestimo {
        val exemplar = novoExemplar(obra, EstadoOperacional.EMPRESTADO)
        val requisitante = novoRequisitante()
        val emprestimo =
            Emprestimo(exemplar, requisitante, limite.minusDays(15), limite).comEstado(EstadoEmprestimo.ATIVO)
        repositorios.com(exemplar, requisitante, emprestimo)
        return emprestimo
    }

    private fun aguardando(
        dataLimite: java.time.LocalDateTime,
        diasAtras: Long = 5,
    ): Reserva {
        val exemplar = novoExemplar(obra, EstadoOperacional.RESERVADO)
        val requisitante = novoRequisitante()
        val reserva = Reserva(obra, requisitante, agora.minusDays(diasAtras)).comEstado(EstadoReserva.PENDENTE)
        reserva.atribuir(exemplar, dataLimite)
        repositorios.com(exemplar, requisitante, reserva)
        return reserva
    }

    @Test
    fun `os emprestimos com a data limite ultrapassada passam a EM_ATRASO`() {
        val ontem = emprestimo(hoje.minusDays(1))
        val hojeMesmo = emprestimo(hoje)

        assertEquals(1, servico.verificarAtrasos(agora))

        assertEquals(EstadoEmprestimo.EM_ATRASO, ontem.estado)
        assertEquals(EstadoEmprestimo.ATIVO, hojeMesmo.estado)
        assertEquals(0, servico.verificarAtrasos(agora), "uma segunda verificação não repete nada")
    }

    @Test
    fun `a reserva expirada liberta o exemplar para a reserva seguinte`() {
        val expirada = aguardando(agora.minusMinutes(1))
        val seguinte = Reserva(obra, novoRequisitante("Eva"), agora.minusDays(2)).comEstado(EstadoReserva.PENDENTE)
        repositorios.com(seguinte.requisitante, seguinte)
        val exemplar = expirada.exemplar!!

        assertEquals(1, servico.verificarReservasExpiradas(agora))

        assertEquals(EstadoReserva.EXPIRADA, expirada.estado)
        assertEquals(EstadoReserva.AGUARDANDO_LEVANTAMENTO, seguinte.estado)
        assertEquals(exemplar, seguinte.exemplar)
        assertEquals(agora.plusDays(3), seguinte.dataLimiteLevantamento)
    }

    @Test
    fun `sem fila de espera o exemplar da reserva expirada fica disponivel`() {
        val expirada = aguardando(agora.minusHours(2))

        servico.verificarReservasExpiradas(agora)

        assertEquals(EstadoOperacional.DISPONIVEL, expirada.exemplar!!.estadoOperacional)
    }

    @Test
    fun `uma reserva dentro do prazo nao expira`() {
        val reserva = aguardando(agora.plusMinutes(1))

        assertEquals(0, servico.verificarReservasExpiradas(agora))
        assertEquals(EstadoReserva.AGUARDANDO_LEVANTAMENTO, reserva.estado)
    }
}
