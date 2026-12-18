package pt.isel.bibliogest.emprestimos.dominio

import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional
import pt.isel.bibliogest.catalogo.dominio.ExemplarInexistenteException
import pt.isel.bibliogest.contas.dominio.ContaInativaException
import pt.isel.bibliogest.contas.dominio.EstadoConta
import pt.isel.bibliogest.contas.dominio.RequisitanteInexistenteException
import pt.isel.bibliogest.reservas.dominio.EstadoReserva
import pt.isel.bibliogest.reservas.dominio.Reserva
import pt.isel.bibliogest.testes.Repositorios
import pt.isel.bibliogest.testes.agora
import pt.isel.bibliogest.testes.comEstado
import pt.isel.bibliogest.testes.hoje
import pt.isel.bibliogest.testes.novoExemplar
import pt.isel.bibliogest.testes.novoRequisitante
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ServicoEmprestimoTests {
    private val ana = novoRequisitante("Ana")
    private val rui = novoRequisitante("Rui")
    private val exemplar = novoExemplar()
    private val repositorios = Repositorios().com(ana, rui, exemplar)
    private val servico = repositorios.servicoEmprestimo()

    @Test
    fun `UC01 valida o requisitante pelo numero de leitor`() {
        assertEquals(
            DTORequisitante(ana.id, "Ana", ana.numeroLeitor, 0, 5),
            servico.validarRequisitante(ana.numeroLeitor),
        )
    }

    @Test
    fun `UC01 numero de leitor desconhecido`() {
        assertFailsWith<RequisitanteInexistenteException> { servico.validarRequisitante("L999") }
    }

    @Test
    fun `UC01 regista o emprestimo com a data limite de devolucao`() {
        val confirmacao = servico.registarEmprestimo(ana.id, exemplar.id)

        assertEquals(hoje.plusDays(15), confirmacao.dataLimiteDevolucao)
        assertEquals(LocalDate.of(2027, 1, 19), confirmacao.dataLimiteDevolucao)
        assertEquals(EstadoOperacional.EMPRESTADO, exemplar.estadoOperacional)
        val emprestimo = repositorios.emprestimosGuardados.single()
        assertEquals(EstadoEmprestimo.ATIVO, emprestimo.estado)
        assertEquals(ana, emprestimo.requisitante)
        assertEquals(hoje, emprestimo.dataEmprestimo)
    }

    @Test
    fun `UC01 bloqueia o requisitante antes de contar os emprestimos`() {
        servico.registarEmprestimo(ana.id, exemplar.id)

        val registo = repositorios.registo
        assertTrue(
            registo.indexOf("bloquear requisitante ${ana.id}") < registo.indexOf("contar empréstimos de ${ana.id}"),
        )
    }

    @Test
    fun `UC01 bloqueia o requisitante e depois a obra, a ordem de todas as operacoes (RS09)`() {
        servico.registarEmprestimo(ana.id, exemplar.id)

        val registo = repositorios.registo
        assertEquals(listOf("bloquear requisitante ${ana.id}", "bloquear obra ${exemplar.obra.id}"), registo.take(2))
    }

    @Test
    fun `UC01 o titular levanta o exemplar reservado e a reserva fica concluida`() {
        val reservado = novoExemplar(estado = EstadoOperacional.RESERVADO)
        val reserva =
            Reserva(reservado.obra, ana, agora.minusDays(2)).comEstado(EstadoReserva.AGUARDANDO_LEVANTAMENTO, reservado)
        repositorios.com(reservado, reserva)

        servico.registarEmprestimo(ana.id, reservado.id)

        assertEquals(EstadoReserva.CONCLUIDA, reserva.estado)
        assertEquals(EstadoOperacional.EMPRESTADO, reservado.estadoOperacional)
    }

    @Test
    fun `UC01 3a conta suspensa`() {
        val suspenso = novoRequisitante("Simão", EstadoConta.SUSPENSA)
        repositorios.com(suspenso)

        assertFailsWith<ContaInativaException> { servico.validarRequisitante(suspenso.numeroLeitor) }
        assertFailsWith<ContaInativaException> { servico.registarEmprestimo(suspenso.id, exemplar.id) }
        assertTrue(repositorios.emprestimosGuardados.isEmpty())
    }

    @Test
    fun `UC01 5a exemplar emprestado, em manutencao ou perdido`() {
        val indisponiveis =
            listOf(EstadoOperacional.EMPRESTADO, EstadoOperacional.EM_MANUTENCAO, EstadoOperacional.PERDIDO)
        for (estado in indisponiveis) {
            val indisponivel = novoExemplar(estado = estado)
            repositorios.com(indisponivel)

            val erro =
                assertFailsWith<ExemplarIndisponivelException> { servico.registarEmprestimo(ana.id, indisponivel.id) }
            assertEquals("EXEMPLAR_INDISPONIVEL", erro.codigo)
            assertEquals(estado, indisponivel.estadoOperacional)
        }
        assertTrue(repositorios.emprestimosGuardados.isEmpty())
    }

    @Test
    fun `UC01 5a exemplar reservado para outro requisitante`() {
        val reservado = novoExemplar(estado = EstadoOperacional.RESERVADO)
        val reserva =
            Reserva(reservado.obra, rui, agora.minusDays(2)).comEstado(EstadoReserva.AGUARDANDO_LEVANTAMENTO, reservado)
        repositorios.com(reservado, reserva)

        val erro = assertFailsWith<ExemplarIndisponivelException> { servico.registarEmprestimo(ana.id, reservado.id) }

        assertEquals("EXEMPLAR_RESERVADO", erro.codigo)
        assertEquals(EstadoReserva.AGUARDANDO_LEVANTAMENTO, reserva.estado)
        assertEquals(EstadoOperacional.RESERVADO, reservado.estadoOperacional)
    }

    @Test
    fun `UC01 5b limite de emprestimos atingido`() {
        repeat(5) {
            val emprestado = novoExemplar(estado = EstadoOperacional.EMPRESTADO)
            repositorios.com(emprestado, Emprestimo(emprestado, ana, hoje.minusDays(3), hoje.plusDays(12)))
        }

        assertEquals(5, servico.validarRequisitante(ana.numeroLeitor).emprestimosAtivos)
        assertFailsWith<LimiteEmprestimosException> { servico.registarEmprestimo(ana.id, exemplar.id) }
        assertEquals(EstadoOperacional.DISPONIVEL, exemplar.estadoOperacional)
    }

    @Test
    fun `UC01 os emprestimos concluidos nao contam para o limite`() {
        repeat(5) {
            val devolvido = novoExemplar()
            val antigo = Emprestimo(devolvido, ana, hoje.minusDays(30), hoje.minusDays(15))
            antigo.concluir(agora.minusDays(16))
            repositorios.com(devolvido, antigo)
        }

        servico.registarEmprestimo(ana.id, exemplar.id)

        assertEquals(EstadoOperacional.EMPRESTADO, exemplar.estadoOperacional)
    }

    @Test
    fun `UC01 requisitante ou exemplar inexistentes`() {
        assertFailsWith<RequisitanteInexistenteException> { servico.registarEmprestimo(999, exemplar.id) }
        assertFailsWith<ExemplarInexistenteException> { servico.registarEmprestimo(ana.id, 999) }
    }

    @Test
    fun `UC01 dois exemplares da mesma obra podem ir para o mesmo requisitante`() {
        val outro = novoExemplar(exemplar.obra)
        repositorios.com(outro)

        servico.registarEmprestimo(ana.id, exemplar.id)
        servico.registarEmprestimo(ana.id, outro.id)

        assertEquals(2, repositorios.emprestimosGuardados.size)
    }
}
