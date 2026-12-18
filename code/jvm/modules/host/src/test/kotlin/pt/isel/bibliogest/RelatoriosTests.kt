package pt.isel.bibliogest

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.ActiveProfiles
import java.net.http.HttpResponse
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * UC10 através da API, com SQL real. Cada teste usa um ano do passado só seu e categorias próprias, para não
 * contar os empréstimos dos dados de exemplo nem os dos outros testes.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class RelatoriosTests
    @Autowired
    constructor(
        @param:LocalServerPort private val porta: Int,
        private val jdbc: JdbcTemplate,
    ) {
        private val dados = DadosTeste(jdbc)
        private val json = ObjectMapper()
        private val gestor = ClienteHttp(porta).also { it.entrar("gestor") }

        private fun HttpResponse<String>.corpo(): JsonNode = json.readTree(body())

        private fun relatorio(
            tipo: String,
            ano: Int,
        ) = gestor.get("/api/relatorios/$tipo?inicio=$ano-01-01&fim=$ano-12-31")

        private fun JsonNode.indicador(chave: String) =
            this["indicadores"].first { it["chave"].asText() == chave }["valor"]

        /** Um empréstimo concluído, feito em [dia], com 15 dias de prazo e devolvido [diasAtraso] depois do limite. */
        private fun emprestimo(
            exemplar: Long,
            dia: LocalDate,
            diasAtraso: Long? = 0,
        ) {
            val requisitante = dados.requisitante().id
            val id = dados.emprestimo(exemplar, requisitante, dia.plusDays(15))
            if (diasAtraso != null) {
                jdbc.update(
                    "update emprestimo set estado = 'CONCLUIDO', data_devolucao_efetiva = ? where id = ?",
                    dia.plusDays(15 + diasAtraso).atTime(12, 0),
                    id,
                )
            } else {
                jdbc.update("update exemplar set estado_operacional = 'EMPRESTADO' where id = ?", exemplar)
            }
        }

        private fun categoria() = "Rel${System.nanoTime() % 1_000_000}"

        @Test
        fun `rotacao por categoria, sem os exemplares perdidos`() {
            val categoria = categoria()
            val obra = dados.obra("Muito lida", categoria)
            val (a, b) = dados.exemplar(obra) to dados.exemplar(obra)
            dados.exemplar(obra, "PERDIDO")
            listOf(a, a, b).forEachIndexed { i, ex -> emprestimo(ex, LocalDate.of(2001, 3, 1 + i * 5)) }
            emprestimo(a, LocalDate.of(2000, 12, 20))

            val corpo = relatorio("rotacao", 2001).corpo()

            val linha = corpo["linhas"].first { it["categoria"].asText() == categoria }
            assertEquals(2, linha["exemplares"].asInt())
            assertEquals(3, linha["emprestimos"].asInt())
            assertEquals(1.5, linha["taxa"].asDouble())
            assertEquals(3, corpo.indicador("emprestimos").asInt(), "só os empréstimos de 2001")
            assertFalse(corpo["semDados"].asBoolean())
        }

        @Test
        fun `obras mais requisitadas no periodo, por ordem`() {
            val categoria = categoria()
            val maisLida = dados.exemplar(dados.obra("B muito lida", categoria))
            val menosLida = dados.exemplar(dados.obra("A menos lida", categoria))
            repeat(3) { emprestimo(maisLida, LocalDate.of(2002, 5, 1 + it * 3)) }
            emprestimo(menosLida, LocalDate.of(2002, 6, 1))

            val linhas = relatorio("obras-mais-requisitadas", 2002).corpo()["linhas"]

            assertEquals(listOf("B muito lida", "A menos lida"), linhas.map { it["obra"].asText() })
            assertEquals(listOf(3, 1), linhas.map { it["emprestimos"].asInt() })
            assertEquals(listOf(1, 2), linhas.map { it["posicao"].asInt() })
        }

        @Test
        fun `reservas nao satisfeitas por categoria`() {
            val categoria = categoria()
            val obra = dados.obra("Disputada", categoria)
            val estados = listOf("CONCLUIDA", "EXPIRADA", "EXPIRADA", "CANCELADA", "PENDENTE")
            for ((i, estado) in estados.withIndex()) {
                val reserva =
                    dados.reservaPendente(obra, dados.requisitante().id, LocalDate.of(2003, 4, 1 + i).atTime(10, 0))
                if (estado != "PENDENTE") {
                    jdbc.update(
                        "update reserva set estado = ?, exemplar_id = ? where id = ?",
                        estado,
                        if (estado == "CONCLUIDA") dados.exemplar(obra, "EMPRESTADO") else null,
                        reserva,
                    )
                }
            }

            val corpo = relatorio("reservas-nao-satisfeitas", 2003).corpo()

            val linha = corpo["linhas"].first { it["categoria"].asText() == categoria }
            assertEquals(
                listOf(5, 1, 2, 1, 1, 3),
                listOf("reservas", "satisfeitas", "expiradas", "canceladas", "em_espera", "nao_satisfeitas").map {
                    linha[it].asInt()
                },
            )
            assertEquals(0.25, corpo.indicador("satisfacao").asDouble())
        }

        @Test
        fun `historico de atrasos por mes, com os que continuam por devolver`() {
            val exemplares = List(4) { dados.exemplar(dados.obra("Prazos", categoria())) }
            emprestimo(exemplares[0], LocalDate.of(2004, 1, 5), diasAtraso = 0)
            emprestimo(exemplares[1], LocalDate.of(2004, 1, 10), diasAtraso = 4)
            emprestimo(exemplares[2], LocalDate.of(2004, 1, 12), diasAtraso = 8)
            emprestimo(exemplares[3], LocalDate.of(2004, 2, 20), diasAtraso = null)

            val corpo = relatorio("atrasos", 2004).corpo()

            val janeiro = corpo["linhas"].first { it["mes"].asText() == "2004-01" }
            assertEquals(3, janeiro["com_prazo"].asInt())
            assertEquals(2, janeiro["atrasados"].asInt())
            assertEquals(6.0, janeiro["dias_medios"].asDouble())
            val marco = corpo["linhas"].first { it["mes"].asText() == "2004-03" }
            assertEquals(1, marco["atrasados"].asInt(), "o que continua por devolver também está atrasado")
            assertEquals(4, corpo.indicador("com_prazo").asInt())
        }

        @Test
        fun `4a periodo sem dados`() {
            val corpo = relatorio("obras-mais-requisitadas", 1990).corpo()

            assertTrue(corpo["semDados"].asBoolean())
            assertEquals(0, corpo["linhas"].size())
        }

        @Test
        fun `exporta em CSV com ponto e virgula, virgula decimal e acentos`() {
            val categoria = categoria()
            val obra = dados.obra("Exportada; com \"aspas\"", categoria)
            val exemplar = dados.exemplar(obra)
            dados.exemplar(obra)
            emprestimo(exemplar, LocalDate.of(2005, 2, 1))

            val resposta = gestor.get("/api/relatorios/obras-mais-requisitadas/csv?inicio=2005-01-01&fim=2005-12-31")

            assertEquals(200, resposta.statusCode())
            assertTrue(
                resposta
                    .headers()
                    .firstValue("Content-Type")
                    .get()
                    .startsWith("text/csv"),
            )
            assertTrue(
                resposta
                    .headers()
                    .firstValue("Content-Disposition")
                    .get()
                    .contains("bibliogest-obras-mais-requisitadas-2005-01-01-a-2005-12-31.csv"),
            )
            val linhas = resposta.body().removePrefix("\uFEFF").split("\r\n")
            assertEquals("Obras mais requisitadas", linhas[0])
            assertTrue(linhas.contains("Posição;Obra;Autor;Categoria;Empréstimos"), linhas.toString())
            assertTrue(linhas.contains("1;\"Exportada; com \"\"aspas\"\"\";Autor;$categoria;1"), linhas.toString())

            val rotacao = gestor.get("/api/relatorios/rotacao/csv?inicio=2005-01-01&fim=2005-12-31").body()
            assertTrue(rotacao.contains("$categoria;2;1;0,50"), rotacao)
            val ingles = gestor.get("/api/relatorios/rotacao/csv?inicio=2005-01-01&fim=2005-12-31&idioma=en").body()
            assertTrue(ingles.contains("$categoria,2,1,0.50"), ingles)
        }

        @Test
        fun `pedidos invalidos`() {
            assertEquals(404, gestor.get("/api/relatorios/vendas?inicio=2005-01-01&fim=2005-12-31").statusCode())
            val periodo = gestor.get("/api/relatorios/rotacao?inicio=2005-12-31&fim=2005-01-01")
            assertEquals(422, periodo.statusCode())
            assertEquals("PERIODO_INVALIDO", periodo.corpo()["codigo"].asText())
            assertEquals(400, gestor.get("/api/relatorios/rotacao?inicio=ontem&fim=2005-01-01").statusCode())
            assertEquals(400, gestor.get("/api/relatorios/rotacao").statusCode())
        }

        @Test
        fun `so o gestor consulta os relatorios`() {
            for (nome in listOf("bibliotecario", "requisitante")) {
                val cliente = ClienteHttp(porta).also { it.entrar(nome) }
                assertEquals(
                    403,
                    cliente.get("/api/relatorios/rotacao?inicio=2005-01-01&fim=2005-12-31").statusCode(),
                    nome,
                )
            }
        }
    }
