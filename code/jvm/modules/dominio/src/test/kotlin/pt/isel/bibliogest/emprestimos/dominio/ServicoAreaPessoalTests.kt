package pt.isel.bibliogest.emprestimos.dominio

import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional
import pt.isel.bibliogest.testes.Repositorios
import pt.isel.bibliogest.testes.agora
import pt.isel.bibliogest.testes.comEstado
import pt.isel.bibliogest.testes.hoje
import pt.isel.bibliogest.testes.novaObra
import pt.isel.bibliogest.testes.novoExemplar
import pt.isel.bibliogest.testes.novoRequisitante
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ServicoAreaPessoalTests {
    private val repositorios = Repositorios()
    private val servico = repositorios.servicoAreaPessoal()
    private val ana = novoRequisitante("Ana").also { repositorios.com(it) }
    private val rui = novoRequisitante("Rui").also { repositorios.com(it) }

    private fun emprestimo(
        quem: pt.isel.bibliogest.contas.dominio.Requisitante,
        titulo: String,
        limite: LocalDate,
        devolvido: LocalDateTime? = null,
    ): Emprestimo {
        val obra = novaObra(titulo)
        val exemplar = novoExemplar(obra, EstadoOperacional.EMPRESTADO)
        val emprestimo = Emprestimo(exemplar, quem, limite.minusDays(15), limite).comEstado(EstadoEmprestimo.ATIVO)
        if (devolvido != null) emprestimo.concluir(devolvido)
        repositorios.com(obra, exemplar, emprestimo)
        return emprestimo
    }

    @Test
    fun `UC08 lista os emprestimos ativos do requisitante, pela data limite, com o atraso`() {
        emprestimo(ana, "Mensagem", hoje.plusDays(10))
        emprestimo(ana, "Os Maias", hoje.minusDays(3))
        emprestimo(rui, "Memorial do Convento", hoje.plusDays(1))

        val ativos = servico.listarEmprestimosAtivos(ana.id)

        assertEquals(listOf("Os Maias", "Mensagem"), ativos.map { it.nomeObra })
        assertTrue(ativos[0].atrasado)
        assertEquals(3, ativos[0].diasAtraso)
        assertFalse(ativos[1].atrasado)
        assertEquals(0, ativos[1].diasAtraso)
    }

    @Test
    fun `UC08 no ultimo dia do prazo o emprestimo ainda nao esta atrasado`() {
        emprestimo(ana, "Os Maias", hoje)

        assertFalse(servico.listarEmprestimosAtivos(ana.id).single().atrasado)
    }

    @Test
    fun `UC08 2a e 4a sem emprestimos nem historico`() {
        assertTrue(servico.listarEmprestimosAtivos(ana.id).isEmpty())
        assertEquals(0, servico.consultarHistorico(ana.id, 0, 10).total)
    }

    @Test
    fun `UC08 o historico tem so os concluidos, dos mais recentes para os mais antigos, paginado`() {
        emprestimo(ana, "Antigo", hoje.minusDays(60), agora.minusDays(62))
        emprestimo(ana, "Recente", hoje.minusDays(5), agora.minusDays(2))
        emprestimo(ana, "Meio", hoje.minusDays(30), agora.minusDays(31))
        emprestimo(ana, "Ativo", hoje.plusDays(5))
        emprestimo(rui, "Do Rui", hoje.minusDays(5), agora.minusDays(1))

        val primeira = servico.consultarHistorico(ana.id, 0, 2)
        val segunda = servico.consultarHistorico(ana.id, 1, 2)

        assertEquals(3, primeira.total)
        assertEquals(listOf("Recente", "Meio"), primeira.itens.map { it.nomeObra })
        assertEquals(listOf("Antigo"), segunda.itens.map { it.nomeObra })
        assertTrue(primeira.itens[0].devolvidoComAtraso)
        assertFalse(primeira.itens[1].devolvidoComAtraso)
    }
}
