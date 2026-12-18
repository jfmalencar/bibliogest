package pt.isel.bibliogest.relatorios

import pt.isel.bibliogest.relatorios.dominio.IRepositorioRelatorios
import pt.isel.bibliogest.relatorios.dominio.LinhaAtrasos
import pt.isel.bibliogest.relatorios.dominio.LinhaObraRequisitada
import pt.isel.bibliogest.relatorios.dominio.LinhaReservas
import pt.isel.bibliogest.relatorios.dominio.LinhaRotacao
import pt.isel.bibliogest.relatorios.dominio.PeriodoInvalidoException
import pt.isel.bibliogest.relatorios.dominio.RelatorioInexistenteException
import pt.isel.bibliogest.relatorios.dominio.ServicoRelatorios
import pt.isel.bibliogest.relatorios.dominio.TipoRelatorio
import pt.isel.bibliogest.testes.hoje
import pt.isel.bibliogest.testes.relogioFixo
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ServicoRelatoriosTests {
    private val inicio = LocalDate.of(2026, 9, 1)
    private val fim = LocalDate.of(2026, 12, 31)
    private val repositorio = RelatoriosEmMemoria()
    private val servico = ServicoRelatorios(repositorio, relogioFixo)

    private fun indicadores(tipo: TipoRelatorio) =
        servico.gerar(tipo, inicio, fim).indicadores.associate { it.chave to it.valor }

    @Test
    fun `rotacao divide os emprestimos pelos exemplares, global e por categoria`() {
        repositorio.rotacao =
            listOf(LinhaRotacao("Romance", 8, 12), LinhaRotacao("Poesia", 4, 1), LinhaRotacao("Ciência", 2, 0))

        val relatorio = servico.gerar(TipoRelatorio.ROTACAO, inicio, fim)

        assertEquals(
            mapOf("emprestimos" to 13.0, "exemplares" to 14.0, "taxa" to 0.9286),
            relatorio.indicadores.associate { it.chave to it.valor },
        )
        assertEquals(listOf("Romance", "Poesia", "Ciência"), relatorio.linhas.map { it["categoria"] })
        assertEquals(listOf(1.5, 0.25, 0.0), relatorio.linhas.map { it["taxa"] })
        assertFalse(relatorio.semDados)
    }

    @Test
    fun `rotacao sem exemplares numa categoria nao divide por zero`() {
        repositorio.rotacao = listOf(LinhaRotacao("Antiga", 0, 3))

        assertNull(servico.gerar(TipoRelatorio.ROTACAO, inicio, fim).linhas.single()["taxa"])
    }

    @Test
    fun `4a sem emprestimos no periodo o relatorio nao tem dados`() {
        repositorio.rotacao = listOf(LinhaRotacao("Romance", 8, 0))

        assertTrue(servico.gerar(TipoRelatorio.ROTACAO, inicio, fim).semDados)
        assertTrue(servico.gerar(TipoRelatorio.OBRAS_MAIS_REQUISITADAS, inicio, fim).semDados)
        assertTrue(servico.gerar(TipoRelatorio.RESERVAS_NAO_SATISFEITAS, inicio, fim).semDados)
        assertTrue(servico.gerar(TipoRelatorio.ATRASOS, inicio, fim).semDados)
    }

    @Test
    fun `obras mais requisitadas pede o top 10 e numera as posicoes`() {
        repositorio.obras =
            listOf(
                LinhaObraRequisitada(1, "Os Maias", null, null, "Eça de Queirós", "Romance", 9),
                LinhaObraRequisitada(8, "Ciência & Futuro", 3, 1, "Vários", "Ciência", 4),
            )

        val relatorio = servico.gerar(TipoRelatorio.OBRAS_MAIS_REQUISITADAS, inicio, fim)

        assertEquals(10, repositorio.limitePedido)
        assertEquals(listOf(1, 2), relatorio.linhas.map { it["posicao"] })
        assertEquals("Ciência & Futuro (vol. 3, n.º 1)", relatorio.linhas[1]["obra"])
    }

    @Test
    fun `nao satisfeitas sao as expiradas e as canceladas, e a satisfacao conta so as terminadas`() {
        repositorio.reservas =
            listOf(LinhaReservas("Romance", 10, 6, 2, 1, 1), LinhaReservas("Poesia", 3, 1, 0, 2, 0))

        val relatorio = servico.gerar(TipoRelatorio.RESERVAS_NAO_SATISFEITAS, inicio, fim)

        assertEquals(
            mapOf("reservas" to 13.0, "nao_satisfeitas" to 5.0, "satisfacao" to 0.5833),
            relatorio.indicadores.associate { it.chave to it.valor },
        )
        assertEquals(listOf(3L, 2L), relatorio.linhas.map { it["nao_satisfeitas"] })
    }

    @Test
    fun `atrasos calcula a percentagem e a media de dias pesada pelo numero de atrasos`() {
        repositorio.atrasos =
            listOf(
                LinhaAtrasos(LocalDate.of(2026, 10, 1), 10, 2, 3.0),
                LinhaAtrasos(LocalDate.of(2026, 11, 1), 10, 6, 7.0),
                LinhaAtrasos(LocalDate.of(2026, 12, 1), 5, 0, null),
            )

        val relatorio = servico.gerar(TipoRelatorio.ATRASOS, inicio, fim)

        assertEquals(
            mapOf("com_prazo" to 25.0, "atrasados" to 8.0, "percentagem_atrasos" to 0.32, "dias_medios" to 6.0),
            relatorio.indicadores.associate { it.chave to it.valor },
        )
        assertEquals(listOf("2026-10", "2026-11", "2026-12"), relatorio.linhas.map { it["mes"] })
        assertEquals(hoje, repositorio.hojePedido)
    }

    @Test
    fun `periodo invalido e relatorio inexistente`() {
        assertFailsWith<PeriodoInvalidoException> { servico.gerar(TipoRelatorio.ROTACAO, fim, inicio) }
        assertFailsWith<PeriodoInvalidoException> { servico.gerar(TipoRelatorio.ROTACAO, inicio, inicio.plusYears(11)) }
        assertEquals(0.0, indicadores(TipoRelatorio.ROTACAO)["emprestimos"], "um dia só é um período válido")
        assertFailsWith<RelatorioInexistenteException> { TipoRelatorio.doCaminho("vendas") }
        assertEquals(TipoRelatorio.ATRASOS, TipoRelatorio.doCaminho("atrasos"))
    }

    private class RelatoriosEmMemoria : IRepositorioRelatorios {
        var rotacao = emptyList<LinhaRotacao>()
        var obras = emptyList<LinhaObraRequisitada>()
        var reservas = emptyList<LinhaReservas>()
        var atrasos = emptyList<LinhaAtrasos>()
        var limitePedido: Int? = null
        var hojePedido: LocalDate? = null

        override fun rotacao(
            inicio: LocalDate,
            fim: LocalDate,
        ) = rotacao

        override fun obrasMaisRequisitadas(
            inicio: LocalDate,
            fim: LocalDate,
            limite: Int,
        ): List<LinhaObraRequisitada> {
            limitePedido = limite
            return obras
        }

        override fun reservas(
            inicio: LocalDate,
            fim: LocalDate,
        ) = reservas

        override fun atrasos(
            inicio: LocalDate,
            fim: LocalDate,
            hoje: LocalDate,
        ): List<LinhaAtrasos> {
            hojePedido = hoje
            return atrasos
        }
    }
}
