package pt.isel.bibliogest.catalogo

import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional
import pt.isel.bibliogest.catalogo.dominio.ObraInexistenteException
import pt.isel.bibliogest.testes.Repositorios
import pt.isel.bibliogest.testes.novaObra
import pt.isel.bibliogest.testes.novoExemplar
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ServicoConsultaTests {
    private val repositorios = Repositorios()
    private val servico = repositorios.servicoConsulta()

    private fun criterios() = repositorios.obras.criterios!!

    @Test
    fun `UC05 separa as palavras e reconhece um codigo`() {
        servico.pesquisar("  eça   queirós ", null, false, 0, 20)
        assertEquals(listOf("eça", "queirós"), criterios().palavras)
        assertNull(criterios().codigo)

        servico.pesquisar("978-972-0-04957-5", null, false, 0, 20)
        assertEquals("9789720049575", criterios().codigo)
    }

    @Test
    fun `UC05 sem texto pesquisa o catalogo todo, com os filtros`() {
        servico.pesquisar(null, " Romance ", true, 2, 10)

        assertTrue(criterios().palavras.isEmpty())
        assertEquals("Romance", criterios().categoria)
        assertTrue(criterios().soDisponiveis)
        assertEquals(2 to 10, criterios().pagina to criterios().tamanho)
    }

    @Test
    fun `os limites da pagina e do numero de palavras protegem a base de dados (RS05)`() {
        servico.pesquisar((1..30).joinToString(" ") { "p$it" }, "", false, -3, 1000)

        assertEquals(10, criterios().palavras.size)
        assertNull(criterios().categoria)
        assertEquals(0 to 50, criterios().pagina to criterios().tamanho)
    }

    @Test
    fun `UC05 passo 6 a ficha indica se ha exemplares livres sem os identificar`() {
        val obra = novaObra()
        repositorios.com(obra, novoExemplar(obra, EstadoOperacional.EMPRESTADO))
        assertFalse(servico.obterFicha(obra.id).existemExemplaresLivres)

        repositorios.com(novoExemplar(obra, EstadoOperacional.DISPONIVEL))
        val ficha = servico.obterFicha(obra.id)
        assertTrue(ficha.existemExemplaresLivres)
        assertEquals("Os Maias", ficha.nomeObra)
    }

    @Test
    fun `ficha de uma obra inexistente`() {
        assertFailsWith<ObraInexistenteException> { servico.obterFicha(12345) }
    }
}
