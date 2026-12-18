package pt.isel.bibliogest

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.ActiveProfiles
import java.net.URLEncoder
import java.net.http.HttpResponse
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** UC04 e UC05 através da API, com a base de dados real e o controlo de acesso. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class CatalogoTests
    @Autowired
    constructor(
        @param:LocalServerPort private val porta: Int,
        private val jdbc: JdbcTemplate,
    ) {
        private val json = ObjectMapper()
        private val bibliotecario = ClienteHttp(porta).also { it.entrar("bibliotecario") }
        private val publico = ClienteHttp(porta)

        private fun HttpResponse<String>.corpo(): JsonNode = json.readTree(body())

        private fun HttpResponse<String>.codigo() = corpo()["codigo"].asText()

        /** Uma palavra que só existe nas obras deste teste. */
        private fun palavra() = "zq${sequencia.incrementAndGet()}w${System.nanoTime() % 100_000}"

        private fun isbnUnico(): String {
            val base = "978" + (1..9).joinToString("") { Random.nextInt(10).toString() }
            val soma = base.withIndex().sumOf { (i, c) -> (if (i % 2 == 0) 1 else 3) * c.digitToInt() }
            return base + (10 - soma % 10) % 10
        }

        private fun issnUnico(): String {
            val base = (1..7).joinToString("") { Random.nextInt(10).toString() }
            val resto = (11 - base.withIndex().sumOf { (i, c) -> (8 - i) * c.digitToInt() } % 11) % 11
            return base + if (resto == 10) "X" else resto.toString()
        }

        private fun livro(
            isbn: String,
            titulo: String,
            categoria: String = "Romance",
            exemplares: String = """["A-01","A-02"]""",
        ) = """
            {"tipo":"LIVRO","codigo":"$isbn","nomeObra":"$titulo","autor":"Eça de Queirós","editora":"Porto Editora",
             "anoPublicacao":2016,"categoria":"$categoria","exemplares":$exemplares}
            """.trimIndent()

        private fun revista(
            issn: String,
            titulo: String,
            volume: Int,
            numero: Int,
        ) = """
            {"tipo":"REVISTA","codigo":"$issn","nomeObra":"$titulo","autor":"Vários","editora":"Ciência Viva",
             "anoPublicacao":2026,"categoria":"Ciência","volume":$volume,"numero":$numero,"exemplares":["R-01"]}
            """.trimIndent()

        private fun ClienteHttp.catalogar(corpo: String) = post("/api/obras", corpo)

        private fun ClienteHttp.pesquisar(parametros: String) = get("/api/catalogo?$parametros")

        private fun q(texto: String) = "q=" + URLEncoder.encode(texto, Charsets.UTF_8)

        private fun JsonNode.titulos() = this["itens"].map { it["nomeObra"].asText() }

        // ---------------------------------------------------------------- UC04

        @Test
        fun `UC04 cataloga o livro e os exemplares, que ficam visiveis na pesquisa publica`() {
            val isbn = isbnUnico()
            val titulo = "Os Maias ${palavra()}"

            val verificacao = bibliotecario.get("/api/obras/verificacao?tipo=LIVRO&codigo=$isbn")
            assertEquals(200, verificacao.statusCode())
            assertEquals(0, verificacao.corpo()["obras"].size())

            val resposta = bibliotecario.catalogar(livro("${isbn.take(3)}-${isbn.drop(3)}", titulo))
            assertEquals(201, resposta.statusCode())
            val obra = resposta.corpo()
            assertEquals(isbn, obra["codigo"].asText())
            assertEquals(2, obra["exemplares"].size())
            assertTrue(obra["exemplares"].all { it["estadoOperacional"].asText() == "DISPONIVEL" })

            val pesquisa = publico.pesquisar(q(titulo.substringAfter(' ').substringAfter(' ')))
            assertEquals(200, pesquisa.statusCode())
            val encontrada = pesquisa.corpo()["itens"].single()
            assertEquals(titulo, encontrada["nomeObra"].asText())
            assertTrue(encontrada["existemExemplaresLivres"].asBoolean())
            assertNull(encontrada["exemplares"], "o catálogo público não mostra os exemplares")

            val ficha = publico.get("/api/catalogo/${obra["idObra"].asLong()}")
            assertEquals(200, ficha.statusCode())
            assertEquals("LIVRO", ficha.corpo()["tipo"].asText())
            assertNull(ficha.corpo()["exemplares"])
        }

        @Test
        fun `UC04 4b o livro existente e apresentado, nao e duplicado e recebe novos exemplares`() {
            val isbn = isbnUnico()
            val idObra = bibliotecario.catalogar(livro(isbn, "Livro ${palavra()}")).corpo()["idObra"].asLong()

            val verificacao = bibliotecario.get("/api/obras/verificacao?tipo=LIVRO&codigo=$isbn").corpo()
            assertEquals(idObra, verificacao["obras"].single()["idObra"].asLong())
            assertEquals(2, verificacao["obras"].single()["exemplares"].size())

            val repetida = bibliotecario.catalogar(livro(isbn, "Outro título"))
            assertEquals(409, repetida.statusCode())
            assertEquals("OBRA_JA_REGISTADA", repetida.codigo())

            val acrescento = bibliotecario.post("/api/obras/$idObra/exemplares", """{"localizacoes":["B-07"]}""")
            assertEquals(201, acrescento.statusCode())
            assertEquals(
                listOf("A-01", "A-02", "B-07"),
                acrescento.corpo()["exemplares"].map { it["localizacaoEstante"].asText() },
            )
            assertEquals(1, jdbc.queryForObject("select count(*) from livro where isbn = ?", Int::class.java, isbn))
        }

        @Test
        fun `UC04 4a os numeros registados da revista sao apresentados e um numero novo e outra obra`() {
            val issn = issnUnico()
            val titulo = "Revista ${palavra()}"
            assertEquals(201, bibliotecario.catalogar(revista(issn, titulo, 2, 1)).statusCode())
            assertEquals(201, bibliotecario.catalogar(revista(issn, titulo, 1, 4)).statusCode())

            val numeros = bibliotecario.get("/api/obras/verificacao?tipo=REVISTA&codigo=$issn").corpo()["obras"]
            assertEquals(listOf(1 to 4, 2 to 1), numeros.map { it["volume"].asInt() to it["numero"].asInt() })

            val repetido = bibliotecario.catalogar(revista(issn, titulo, 2, 1))
            assertEquals(409, repetido.statusCode())
            assertEquals("OBRA_JA_REGISTADA", repetido.codigo())
            assertEquals(2, publico.pesquisar(q(titulo)).corpo()["total"].asInt())
        }

        @Test
        fun `UC04 recusa codigos e dados invalidos sem guardar nada`() {
            val titulo = "Invalida ${palavra()}"
            val isbnErrado = isbnUnico().let { it.dropLast(1) + ((it.last().digitToInt() + 1) % 10) }

            val codigo = bibliotecario.catalogar(livro(isbnErrado, titulo))
            assertEquals(422, codigo.statusCode())
            assertEquals("CODIGO_INVALIDO", codigo.codigo())
            assertEquals(
                "CODIGO_INVALIDO",
                bibliotecario.get("/api/obras/verificacao?tipo=REVISTA&codigo=123").codigo(),
            )

            val semExemplares = bibliotecario.catalogar(livro(isbnUnico(), titulo, exemplares = "[]"))
            assertEquals(422, semExemplares.statusCode())
            assertEquals("DADOS_OBRA_INVALIDOS", semExemplares.codigo())

            for (pedido in listOf("/api/obras/verificacao?tipo=CD&codigo=1", "/api/obras/verificacao?tipo=LIVRO")) {
                val resposta = bibliotecario.get(pedido)
                assertEquals(400, resposta.statusCode(), pedido)
                assertEquals("DADOS_INVALIDOS", resposta.codigo())
            }
            assertEquals(400, bibliotecario.catalogar("""{"tipo":"LIVRO"}""").statusCode())
            assertEquals(
                404,
                bibliotecario.post("/api/obras/999999999/exemplares", """{"localizacoes":["A"]}""").statusCode(),
            )
            assertEquals(0, publico.pesquisar(q(titulo)).corpo()["total"].asInt())
        }

        @Test
        fun `RS09 o mesmo livro catalogado em simultaneo fica registado uma so vez`() {
            val isbn = isbnUnico()
            val clientes = List(5) { ClienteHttp(porta).also { it.entrar("bibliotecario") } }
            val partida = CountDownLatch(1)
            val execucao = Executors.newFixedThreadPool(clientes.size)
            val respostas =
                clientes.mapIndexed { i, cliente ->
                    execucao.submit<HttpResponse<String>> {
                        partida.await()
                        cliente.catalogar(livro(isbn, "Simultâneo $i"))
                    }
                }
            partida.countDown()
            val estados = respostas.map { it.get(30, TimeUnit.SECONDS).statusCode() }
            execucao.shutdown()

            assertEquals(1, estados.count { it == 201 }, estados.toString())
            assertTrue(estados.all { it == 201 || it == 409 }, estados.toString())
            assertEquals(1, jdbc.queryForObject("select count(*) from livro where isbn = ?", Int::class.java, isbn))
            assertEquals(
                2,
                jdbc.queryForObject(
                    "select count(*) from exemplar e join livro l on l.id = e.obra_id where l.isbn = ?",
                    Int::class.java,
                    isbn,
                ),
            )
        }

        // ---------------------------------------------------------------- UC05

        @Test
        fun `UC05 pesquisa por palavras sem acentos nem maiusculas, em qualquer ordem`() {
            val chave = palavra()
            bibliotecario.catalogar(livro(isbnUnico(), "Memória do Coração $chave"))

            val textos = listOf("memoria $chave", "CORAÇÃO ${chave.uppercase()}", "$chave eca queiros", "coraç $chave")
            for (texto in textos) {
                assertEquals(1, publico.pesquisar(q(texto)).corpo()["total"].asInt(), texto)
            }
            assertEquals(0, publico.pesquisar(q("$chave saramago")).corpo()["total"].asInt())
        }

        @Test
        fun `UC05 pesquisa pelo ISBN ou pelo ISSN, com ou sem hifenes`() {
            val isbn = isbnUnico()
            val issn = issnUnico()
            bibliotecario.catalogar(livro(isbn, "Por código ${palavra()}"))
            bibliotecario.catalogar(revista(issn, "Revista por código ${palavra()}", 1, 1))

            assertEquals(1, publico.pesquisar(q("${isbn.take(3)}-${isbn.drop(3)}")).corpo()["total"].asInt())
            assertEquals(1, publico.pesquisar(q("${issn.take(4)}-${issn.drop(4)}")).corpo()["total"].asInt())
        }

        @Test
        fun `UC05 filtra por categoria e por exemplares livres`() {
            val categoria = "Categoria ${palavra()}"
            val livre = bibliotecario.catalogar(livro(isbnUnico(), "B livre", categoria)).corpo()
            val ocupada = bibliotecario.catalogar(livro(isbnUnico(), "A ocupada", categoria, """["C-01"]""")).corpo()
            jdbc.update(
                "update exemplar set estado_operacional = 'EMPRESTADO' where obra_id = ?",
                ocupada["idObra"].asLong(),
            )

            val todas = publico.pesquisar("categoria=${URLEncoder.encode(categoria, Charsets.UTF_8)}").corpo()
            assertEquals(listOf("A ocupada", "B livre"), todas.titulos())
            assertEquals(listOf(false, true), todas["itens"].map { it["existemExemplaresLivres"].asBoolean() })

            val livres = publico.pesquisar("categoria=${URLEncoder.encode(categoria, Charsets.UTF_8)}&disponivel=true")
            assertEquals(listOf("B livre"), livres.corpo().titulos())
            assertTrue(
                publico
                    .get("/api/catalogo/categorias")
                    .corpo()
                    .map { it.asText() }
                    .contains(categoria),
            )
            assertFalse(
                publico
                    .get("/api/catalogo/${ocupada["idObra"].asLong()}")
                    .corpo()["existemExemplaresLivres"]
                    .asBoolean(),
            )
            assertTrue(
                publico.get("/api/catalogo/${livre["idObra"].asLong()}").corpo()["existemExemplaresLivres"].asBoolean(),
            )
        }

        @Test
        fun `UC05 pagina os resultados por ordem de titulo`() {
            val chave = palavra()
            listOf("C", "A", "B").forEach { bibliotecario.catalogar(livro(isbnUnico(), "$it $chave")) }

            val pagina = publico.pesquisar("${q(chave)}&page=1&size=2").corpo()
            assertEquals(3, pagina["total"].asInt())
            assertEquals(1, pagina["pagina"].asInt())
            assertEquals(listOf("C $chave"), pagina.titulos())
            assertEquals(listOf("A $chave", "B $chave"), publico.pesquisar("${q(chave)}&size=2").corpo().titulos())
        }

        @Test
        fun `UC05 3a pesquisa sem resultados e caracteres especiais tratados como texto`() {
            val vazia = publico.pesquisar(q("${palavra()} inexistente"))
            assertEquals(200, vazia.statusCode())
            assertEquals(0, vazia.corpo()["total"].asInt())
            assertEquals(0, vazia.corpo()["itens"].size())

            assertEquals(0, publico.pesquisar(q("%_${palavra()}")).corpo()["total"].asInt())
            assertEquals(0, publico.pesquisar(q("'; drop table livro; --")).corpo()["total"].asInt())
            assertEquals(404, publico.get("/api/catalogo/999999999").statusCode())
            assertEquals("OBRA_INEXISTENTE", publico.get("/api/catalogo/999999999").codigo())
        }

        // ---------------------------------------------------------------- Perfis

        @Test
        fun `o catalogo e publico e a catalogacao e so do bibliotecario`() {
            assertEquals(200, publico.get("/api/catalogo").statusCode())
            assertEquals(200, publico.get("/api/catalogo/categorias").statusCode())

            publico.get("/api/sessao")
            assertEquals(401, publico.get("/api/obras/verificacao?tipo=LIVRO&codigo=9789720049575").statusCode())
            assertEquals(401, publico.catalogar(livro(isbnUnico(), "Anónimo")).statusCode())

            for (nome in listOf("requisitante", "gestor")) {
                val cliente = ClienteHttp(porta).also { it.entrar(nome) }
                assertEquals(403, cliente.catalogar(livro(isbnUnico(), "Sem acesso")).statusCode(), nome)
                assertEquals(200, cliente.get("/api/catalogo").statusCode(), nome)
            }
        }

        private companion object {
            val sequencia = AtomicLong()
        }
    }
