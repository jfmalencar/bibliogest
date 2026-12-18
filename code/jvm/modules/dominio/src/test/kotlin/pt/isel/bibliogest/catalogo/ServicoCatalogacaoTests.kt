package pt.isel.bibliogest.catalogo

import pt.isel.bibliogest.catalogo.dominio.CodigoInvalidoException
import pt.isel.bibliogest.catalogo.dominio.DTONovaObra
import pt.isel.bibliogest.catalogo.dominio.DadosObraInvalidosException
import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional
import pt.isel.bibliogest.catalogo.dominio.Livro
import pt.isel.bibliogest.catalogo.dominio.ObraInexistenteException
import pt.isel.bibliogest.catalogo.dominio.ObraJaRegistadaException
import pt.isel.bibliogest.catalogo.dominio.Revista
import pt.isel.bibliogest.catalogo.dominio.TipoObra
import pt.isel.bibliogest.testes.Repositorios
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ServicoCatalogacaoTests {
    private val repositorios = Repositorios()
    private val servico = repositorios.servicoCatalogacao()

    private fun livro(
        isbn: String = "978-972-0-04957-5",
        exemplares: List<String> = listOf("A-01", "A-02"),
    ) = DTONovaObra(
        tipo = TipoObra.LIVRO,
        codigo = isbn,
        nomeObra = " Os Maias ",
        autor = "Eça de Queirós",
        editora = "Porto Editora",
        anoPublicacao = 2016,
        categoria = "Romance",
        capa = "https://exemplo.pt/maias.jpg",
        edicao = "3.ª",
        exemplares = exemplares,
    )

    private fun revista(
        volume: Int = 12,
        numero: Int = 3,
    ) = DTONovaObra(
        tipo = TipoObra.REVISTA,
        codigo = "0872-1955",
        nomeObra = "Revista de Ciência",
        autor = "Vários",
        editora = "Ciência Viva",
        anoPublicacao = 2026,
        categoria = "Ciência",
        volume = volume,
        numero = numero,
        exemplares = listOf("R-01"),
    )

    @Test
    fun `UC04 regista o livro e os exemplares disponiveis, com o codigo sem hifenes`() {
        val obra = servico.catalogarObra(livro())

        assertEquals("9789720049575", obra.codigo)
        assertEquals("Os Maias", obra.nomeObra)
        assertEquals(listOf("A-01", "A-02"), obra.exemplares.map { it.localizacaoEstante })
        assertTrue(obra.exemplares.all { it.estadoOperacional == EstadoOperacional.DISPONIVEL })
        assertEquals(
            2,
            obra.exemplares
                .map { it.idExemplar }
                .distinct()
                .size,
        )
        val guardada = assertIs<Livro>(repositorios.obrasGuardadas.single())
        assertEquals("3.ª", guardada.edicao)
        assertEquals(listOf("guardar obra ${obra.idObra}"), repositorios.registo.take(1))
    }

    @Test
    fun `UC04 passo 4 sem obra registada devolve uma lista vazia`() {
        val verificacao = servico.verificarCodigo(TipoObra.LIVRO, "978-972-0-04957-5")

        assertEquals("9789720049575", verificacao.codigo)
        assertTrue(verificacao.obras.isEmpty())
    }

    @Test
    fun `UC04 4b o livro ja registado e apresentado com os exemplares e nao pode ser duplicado`() {
        val obra = servico.catalogarObra(livro())

        val verificacao = servico.verificarCodigo(TipoObra.LIVRO, "9789720049575")
        assertEquals(obra.idObra, verificacao.obras.single().idObra)
        assertEquals(
            2,
            verificacao.obras
                .single()
                .exemplares.size,
        )
        assertFailsWith<ObraJaRegistadaException> { servico.catalogarObra(livro()) }
        assertEquals(1, repositorios.obrasGuardadas.size)
    }

    @Test
    fun `UC04 4b acrescenta exemplares a obra existente`() {
        val obra = servico.catalogarObra(livro())

        val atualizada = servico.adicionarExemplares(obra.idObra, listOf(" B-07 "))

        assertEquals(listOf("A-01", "A-02", "B-07"), atualizada.exemplares.map { it.localizacaoEstante })
        assertEquals(1, repositorios.obrasGuardadas.size)
    }

    @Test
    fun `UC04 4a os numeros da revista sao apresentados por volume e numero`() {
        servico.catalogarObra(revista(12, 3))
        servico.catalogarObra(revista(11, 9))

        val verificacao = servico.verificarCodigo(TipoObra.REVISTA, "08721955")

        assertEquals(listOf(11 to 9, 12 to 3), verificacao.obras.map { it.volume to it.numero })
    }

    @Test
    fun `UC04 4a um numero novo e outra obra, um numero repetido e recusado`() {
        servico.catalogarObra(revista(12, 3))

        val novo = servico.catalogarObra(revista(12, 4))

        assertEquals(2, repositorios.obrasGuardadas.filterIsInstance<Revista>().size)
        assertNull(novo.edicao)
        assertFailsWith<ObraJaRegistadaException> { servico.catalogarObra(revista(12, 3)) }
    }

    @Test
    fun `recusa codigo invalido sem guardar nada`() {
        assertFailsWith<CodigoInvalidoException> { servico.catalogarObra(livro(isbn = "978-972-0-04957-4")) }
        assertTrue(repositorios.obrasGuardadas.isEmpty())
    }

    @Test
    fun `recusa dados em falta ou fora dos limites e indica o campo`() {
        val casos =
            mapOf(
                "nomeObra" to livro().copy(nomeObra = "  "),
                "anoPublicacao" to livro().copy(anoPublicacao = 2029),
                "anoPublicacao" to livro().copy(anoPublicacao = 1200),
                "capa" to livro().copy(capa = "javascript:alert(1)"),
                "capa" to livro().copy(capa = "ficheiro.jpg"),
                "exemplares" to livro(exemplares = emptyList()),
                "exemplares" to livro(exemplares = List(51) { "A" }),
                "localizacaoEstante" to livro(exemplares = listOf("A-01", " ")),
                "volume" to revista().copy(volume = null),
                "numero" to revista().copy(numero = 0),
            )
        for ((campo, dados) in casos) {
            val erro = assertFailsWith<DadosObraInvalidosException>(campo) { servico.catalogarObra(dados) }
            assertEquals(campo, erro.campo)
        }
        assertTrue(repositorios.obrasGuardadas.isEmpty())
    }

    @Test
    fun `a capa e opcional e o ano seguinte e aceite`() {
        val obra = servico.catalogarObra(livro().copy(capa = " ", edicao = "", anoPublicacao = 2028))

        assertNull(obra.capa)
        assertNull(obra.edicao)
    }

    @Test
    fun `acrescentar exemplares a uma obra inexistente e recusado`() {
        assertFailsWith<ObraInexistenteException> { servico.adicionarExemplares(999, listOf("A-01")) }
    }
}
