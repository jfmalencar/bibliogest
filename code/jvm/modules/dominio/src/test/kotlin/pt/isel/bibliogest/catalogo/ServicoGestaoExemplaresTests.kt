package pt.isel.bibliogest.catalogo

import pt.isel.bibliogest.catalogo.dominio.EstadoConservacao
import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional
import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional.DISPONIVEL
import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional.EMPRESTADO
import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional.EM_MANUTENCAO
import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional.PERDIDO
import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional.RESERVADO
import pt.isel.bibliogest.catalogo.dominio.ExemplarEmprestadoException
import pt.isel.bibliogest.catalogo.dominio.ExemplarInexistenteException
import pt.isel.bibliogest.catalogo.dominio.JustificacaoObrigatoriaException
import pt.isel.bibliogest.comum.dominio.TransicaoEstadoInvalidaException
import pt.isel.bibliogest.reservas.dominio.EstadoReserva
import pt.isel.bibliogest.reservas.dominio.Reserva
import pt.isel.bibliogest.testes.Repositorios
import pt.isel.bibliogest.testes.agora
import pt.isel.bibliogest.testes.comEstado
import pt.isel.bibliogest.testes.novaObra
import pt.isel.bibliogest.testes.novoExemplar
import pt.isel.bibliogest.testes.novoRequisitante
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ServicoGestaoExemplaresTests {
    private val obra = novaObra()
    private val repositorios = Repositorios().com(obra)
    private val servico = repositorios.servicoGestaoExemplares()
    private val bento = repositorios.bibliotecario

    private fun exemplar(estado: EstadoOperacional) = novoExemplar(obra, estado).also { repositorios.com(it) }

    @Test
    fun `UC09 envia para manutencao e regista a alteracao no historico`() {
        val exemplar = exemplar(DISPONIVEL)

        val ficha = servico.alterarEstado(bento.id, exemplar.id, EM_MANUTENCAO, "  Lombada descolada ")

        assertEquals(EM_MANUTENCAO, ficha.estadoOperacional)
        assertEquals(listOf(DISPONIVEL, PERDIDO), ficha.estadosPermitidos)
        val alteracao = ficha.historico.single()
        assertEquals(DISPONIVEL to EM_MANUTENCAO, alteracao.estadoAnterior to alteracao.estadoNovo)
        assertEquals("Lombada descolada", alteracao.justificacao)
        assertEquals("Bento Bibliotecário", alteracao.bibliotecario)
        assertEquals(agora, alteracao.data)
    }

    @Test
    fun `UC09 bloqueia a obra antes de alterar, como as outras operacoes (RS09)`() {
        val exemplar = exemplar(DISPONIVEL)

        servico.alterarEstado(bento.id, exemplar.id, PERDIDO, "Não encontrado no inventário")

        assertEquals("bloquear obra ${obra.id}", repositorios.registo.first())
    }

    @Test
    fun `UC09 da como perdido um exemplar disponivel ou em manutencao`() {
        for (estado in listOf(DISPONIVEL, EM_MANUTENCAO)) {
            val exemplar = exemplar(estado)
            assertEquals(PERDIDO, servico.alterarEstado(bento.id, exemplar.id, PERDIDO, "Inventário").estadoOperacional)
            assertTrue(servico.obterFicha(exemplar.id).estadosPermitidos.isEmpty(), "perdido é um estado final")
        }
    }

    @Test
    fun `UC09 5a no fim da manutencao fica reparado e disponivel`() {
        val exemplar = exemplar(EM_MANUTENCAO)
        exemplar.javaClass
            .getDeclaredField("estadoConservacao")
            .apply { isAccessible = true }
            .set(exemplar, EstadoConservacao.DANIFICADO)

        val ficha = servico.alterarEstado(bento.id, exemplar.id, DISPONIVEL, "Reparado")

        assertEquals(DISPONIVEL, ficha.estadoOperacional)
        assertEquals(EstadoConservacao.BOM_ESTADO, ficha.estadoConservacao)
    }

    @Test
    fun `UC09 5a com uma reserva pendente o exemplar reparado vai para a reserva (UC06)`() {
        val exemplar = exemplar(EM_MANUTENCAO)
        val reserva = Reserva(obra, novoRequisitante(), agora.minusDays(1)).comEstado(EstadoReserva.PENDENTE)
        repositorios.com(reserva.requisitante, reserva)

        val ficha = servico.alterarEstado(bento.id, exemplar.id, DISPONIVEL, "Reparado")

        assertEquals(RESERVADO, ficha.estadoOperacional)
        assertEquals(EstadoReserva.AGUARDANDO_LEVANTAMENTO, reserva.estado)
        assertEquals(EM_MANUTENCAO to RESERVADO, ficha.historico.single().let { it.estadoAnterior to it.estadoNovo })
    }

    @Test
    fun `UC09 4a um exemplar emprestado nao muda de estado`() {
        val exemplar = exemplar(EMPRESTADO)

        for (estado in listOf(EM_MANUTENCAO, PERDIDO)) {
            assertFailsWith<ExemplarEmprestadoException> { servico.alterarEstado(bento.id, exemplar.id, estado, "x") }
        }
        assertEquals(EMPRESTADO, exemplar.estadoOperacional)
        assertTrue(repositorios.alteracoesGuardadas.isEmpty())
    }

    @Test
    fun `UC09 4b transicoes que a tabela de estados nao permite`() {
        val casos =
            listOf(
                DISPONIVEL to DISPONIVEL,
                DISPONIVEL to RESERVADO,
                DISPONIVEL to EMPRESTADO,
                RESERVADO to EM_MANUTENCAO,
                RESERVADO to PERDIDO,
                PERDIDO to DISPONIVEL,
                EM_MANUTENCAO to EM_MANUTENCAO,
            )
        for ((de, para) in casos) {
            val exemplar = exemplar(de)
            assertFailsWith<TransicaoEstadoInvalidaException>("$de -> $para") {
                servico.alterarEstado(bento.id, exemplar.id, para, "x")
            }
            assertEquals(de, exemplar.estadoOperacional)
        }
        assertTrue(repositorios.alteracoesGuardadas.isEmpty())
    }

    @Test
    fun `UC09 a justificacao e obrigatoria`() {
        val exemplar = exemplar(DISPONIVEL)

        for (justificacao in listOf("", "   ", "x".repeat(501))) {
            assertFailsWith<JustificacaoObrigatoriaException> {
                servico.alterarEstado(bento.id, exemplar.id, EM_MANUTENCAO, justificacao)
            }
        }
        assertEquals(DISPONIVEL, exemplar.estadoOperacional)
    }

    @Test
    fun `UC09 exemplar inexistente`() {
        assertFailsWith<ExemplarInexistenteException> { servico.obterFicha(9999) }
        assertFailsWith<ExemplarInexistenteException> { servico.alterarEstado(bento.id, 9999, PERDIDO, "x") }
    }
}
