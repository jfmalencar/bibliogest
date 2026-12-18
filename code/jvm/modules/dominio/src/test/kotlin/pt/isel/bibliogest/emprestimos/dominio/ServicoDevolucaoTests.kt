package pt.isel.bibliogest.emprestimos.dominio

import pt.isel.bibliogest.catalogo.dominio.EstadoConservacao
import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional
import pt.isel.bibliogest.catalogo.dominio.ExemplarInexistenteException
import pt.isel.bibliogest.reservas.dominio.EstadoReserva
import pt.isel.bibliogest.reservas.dominio.Reserva
import pt.isel.bibliogest.testes.Repositorios
import pt.isel.bibliogest.testes.agora
import pt.isel.bibliogest.testes.comEstado
import pt.isel.bibliogest.testes.hoje
import pt.isel.bibliogest.testes.novoExemplar
import pt.isel.bibliogest.testes.novoRequisitante
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ServicoDevolucaoTests {
    private val ana = novoRequisitante("Ana")
    private val rui = novoRequisitante("Rui")
    private val exemplar = novoExemplar(estado = EstadoOperacional.EMPRESTADO)
    private val emprestimo = Emprestimo(exemplar, ana, hoje.minusDays(10), hoje.plusDays(5))
    private val repositorios = Repositorios().com(ana, rui, exemplar, emprestimo)
    private val servico = repositorios.servicoDevolucao()

    @Test
    fun `UC02 conclui o emprestimo e o exemplar fica disponivel`() {
        val confirmacao = servico.registarDevolucao(exemplar.id, danificado = false)

        assertEquals(EstadoEmprestimo.CONCLUIDO, emprestimo.estado)
        assertEquals(agora, emprestimo.dataDevolucaoEfetiva)
        assertEquals(EstadoOperacional.DISPONIVEL, exemplar.estadoOperacional)
        assertEquals(EstadoOperacional.DISPONIVEL, confirmacao.destinoExemplar)
        assertFalse(confirmacao.atraso)
    }

    @Test
    fun `UC02 devolvido no ultimo dia do prazo nao esta atrasado`() {
        val noLimite = novoExemplar(estado = EstadoOperacional.EMPRESTADO)
        repositorios.com(noLimite, Emprestimo(noLimite, ana, hoje.minusDays(15), hoje))

        assertFalse(servico.registarDevolucao(noLimite.id, danificado = false).atraso)
    }

    @Test
    fun `UC02 3a devolucao fora do prazo`() {
        val atrasado = novoExemplar(estado = EstadoOperacional.EMPRESTADO)
        val antigo = Emprestimo(atrasado, ana, hoje.minusDays(18), hoje.minusDays(3))
        repositorios.com(atrasado, antigo)

        val confirmacao = servico.registarDevolucao(atrasado.id, danificado = false)

        assertTrue(confirmacao.atraso)
        assertEquals(3, confirmacao.diasAtraso)
        assertEquals(EstadoEmprestimo.CONCLUIDO, antigo.estado)
        assertEquals(EstadoOperacional.DISPONIVEL, atrasado.estadoOperacional)
    }

    @Test
    fun `UC02 3a emprestimo ja marcado em atraso pela verificacao de prazos`() {
        val atrasado = novoExemplar(estado = EstadoOperacional.EMPRESTADO)
        val antigo =
            Emprestimo(atrasado, ana, hoje.minusDays(20), hoje.minusDays(5)).comEstado(EstadoEmprestimo.EM_ATRASO)
        repositorios.com(atrasado, antigo)

        assertEquals(5, servico.registarDevolucao(atrasado.id, danificado = false).diasAtraso)
        assertEquals(EstadoEmprestimo.CONCLUIDO, antigo.estado)
    }

    @Test
    fun `UC02 inclui o UC06 e o exemplar fica para a reserva pendente`() {
        val reserva = Reserva(exemplar.obra, rui, agora.minusDays(1)).comEstado(EstadoReserva.PENDENTE)
        repositorios.com(reserva)

        val confirmacao = servico.registarDevolucao(exemplar.id, danificado = false)

        assertEquals(EstadoOperacional.RESERVADO, confirmacao.destinoExemplar)
        assertEquals(EstadoReserva.AGUARDANDO_LEVANTAMENTO, reserva.estado)
        assertEquals(exemplar, reserva.exemplar)
    }

    @Test
    fun `UC02 4a exemplar danificado vai para manutencao sem executar o UC06`() {
        val reserva = Reserva(exemplar.obra, rui, agora.minusDays(1)).comEstado(EstadoReserva.PENDENTE)
        repositorios.com(reserva)

        val confirmacao = servico.registarDevolucao(exemplar.id, danificado = true)

        assertEquals(EstadoOperacional.EM_MANUTENCAO, confirmacao.destinoExemplar)
        assertEquals(EstadoConservacao.DANIFICADO, exemplar.estadoConservacao)
        assertEquals(EstadoEmprestimo.CONCLUIDO, emprestimo.estado)
        assertEquals(EstadoReserva.PENDENTE, reserva.estado)
        assertNull(reserva.exemplar)
        assertFalse(repositorios.registo.any { it.startsWith("ler fila") }, "o UC06 não é executado")
    }

    @Test
    fun `UC02 exemplar sem emprestimo ativo`() {
        val disponivel = novoExemplar()
        repositorios.com(disponivel)

        assertFailsWith<SemEmprestimoAtivoException> { servico.registarDevolucao(disponivel.id, danificado = false) }
        assertEquals(EstadoOperacional.DISPONIVEL, disponivel.estadoOperacional)
    }

    @Test
    fun `UC02 exemplar inexistente`() {
        assertFailsWith<ExemplarInexistenteException> { servico.registarDevolucao(999, danificado = false) }
    }

    @Test
    fun `UC02 o mesmo exemplar nao pode ser devolvido duas vezes`() {
        servico.registarDevolucao(exemplar.id, danificado = false)

        assertFailsWith<SemEmprestimoAtivoException> { servico.registarDevolucao(exemplar.id, danificado = false) }
    }
}
