package pt.isel.bibliogest

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.ActiveProfiles
import java.net.http.HttpResponse
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** UC13 e UC11 através da API, com a base de dados real. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class RegistoTests
    @Autowired
    constructor(
        @param:LocalServerPort private val porta: Int,
        private val jdbc: JdbcTemplate,
    ) {
        private val json = ObjectMapper()
        private val bibliotecario = ClienteHttp(porta).also { it.entrar("bibliotecario") }

        private fun HttpResponse<String>.corpo(): JsonNode = json.readTree(body())

        private fun HttpResponse<String>.codigo() = corpo()["codigo"].asText()

        private fun HttpResponse<String>.campos() = corpo()["campos"].map { it.asText() }

        private fun emitir() = bibliotecario.post("/api/codigos-autorizacao", "").corpo()["codigo"].asText()

        private fun anonimo() = ClienteHttp(porta).also { it.get("/api/sessao") }

        private fun nome() = "leitor${System.nanoTime() % 1_000_000}x${sequencia.incrementAndGet()}"

        private fun conta(
            codigo: String,
            nomeUtilizador: String = nome(),
            email: String = "$nomeUtilizador@exemplo.pt",
            palavraPasse: String = "segredo123",
            confirmacao: String = palavraPasse,
        ) = """
            {"nome":"Maria Leitora","nomeUtilizador":"$nomeUtilizador","email":"$email","palavraPasse":"$palavraPasse",
             "confirmacaoPalavraPasse":"$confirmacao","codigoAutorizacao":"$codigo"}
            """.trimIndent()

        private fun estadoCodigo(codigo: String) =
            jdbc
                .queryForObject(
                    "select estado from codigo_autorizacao where codigo = ?",
                    String::class.java,
                    codigo.replace("-", ""),
                )

        @Test
        fun `UC13 o bibliotecario emite um codigo valido durante sete dias`() {
            val resposta = bibliotecario.post("/api/codigos-autorizacao", "")

            assertEquals(201, resposta.statusCode())
            val codigo = resposta.corpo()["codigo"].asText()
            assertTrue(Regex("[A-HJKMNP-Z2-9]{4}-[A-HJKMNP-Z2-9]{4}").matches(codigo), codigo)
            assertEquals("VALIDO", estadoCodigo(codigo))
            val dias =
                jdbc.queryForObject(
                    "select extract(epoch from data_validade - data_emissao) / 86400 from codigo_autorizacao where codigo = ?",
                    Double::class.java,
                    codigo.replace("-", ""),
                )
            assertEquals(7.0, dias)
            val emissor =
                jdbc.queryForObject(
                    "select u.nome_utilizador from codigo_autorizacao c " +
                        "join utilizador u on u.id = c.bibliotecario_id where c.codigo = ?",
                    String::class.java,
                    codigo.replace("-", ""),
                )
            assertEquals("bibliotecario", emissor)
        }

        @Test
        fun `UC11 cria a conta, o codigo fica utilizado e o leitor inicia sessao`() {
            val codigo = emitir()
            val nomeUtilizador = nome()

            val resposta = anonimo().post("/api/contas", conta(codigo.lowercase(), nomeUtilizador))

            assertEquals(201, resposta.statusCode(), resposta.body())
            assertTrue(Regex("L[0-9]{6}").matches(resposta.corpo()["numeroLeitor"].asText()))
            assertEquals("UTILIZADO", estadoCodigo(codigo))
            val (estadoConta, hash) =
                jdbc.queryForObject(
                    "select r.estado_conta, u.palavra_passe_hash from requisitante r join utilizador u using (id) " +
                        "where u.nome_utilizador = ?",
                    { rs, _ -> rs.getString(1) to rs.getString(2) },
                    nomeUtilizador,
                )!!
            assertEquals("ATIVA", estadoConta)
            assertTrue(hash.startsWith("\$2") && !hash.contains("segredo123"), "RS10")

            val leitor = ClienteHttp(porta)
            leitor.entrar(nomeUtilizador, "segredo123")
            assertEquals("REQUISITANTE", leitor.get("/api/sessao").corpo()["perfil"].asText())
        }

        @Test
        fun `UC11 os numeros de leitor seguem a sequencia`() {
            val primeiro = anonimo().post("/api/contas", conta(emitir())).corpo()["numeroLeitor"].asText()
            val segundo = anonimo().post("/api/contas", conta(emitir())).corpo()["numeroLeitor"].asText()

            assertEquals(primeiro.drop(1).toInt() + 1, segundo.drop(1).toInt())
        }

        @Test
        fun `UC11 4c codigo utilizado, expirado ou inexistente nao cria a conta`() {
            val codigo = emitir()
            assertEquals(201, anonimo().post("/api/contas", conta(codigo)).statusCode())

            val expirado = emitir()
            jdbc.update(
                "update codigo_autorizacao set data_emissao = data_emissao - interval '8 days', " +
                    "data_validade = data_validade - interval '8 days' where codigo = ?",
                expirado.replace("-", ""),
            )

            for (recusado in listOf(codigo, expirado, "ZZZZ-ZZZZ")) {
                val nomeUtilizador = nome()
                val resposta = anonimo().post("/api/contas", conta(recusado, nomeUtilizador))
                assertEquals(422, resposta.statusCode(), recusado)
                assertEquals("CODIGO_NAO_ACEITE", resposta.codigo())
                assertEquals(listOf("codigoAutorizacao"), resposta.campos())
                assertEquals(
                    0,
                    jdbc
                        .queryForObject(
                            "select count(*) from utilizador where nome_utilizador = ?",
                            Int::class.java,
                            nomeUtilizador,
                        ),
                )
            }
            assertEquals("VALIDO", estadoCodigo(expirado), "o estado expirado deduz-se da data, não é gravado")
        }

        @Test
        fun `UC11 4a nome de utilizador ou email em uso, e o codigo continua por utilizar`() {
            val codigo = emitir()

            val resposta = anonimo().post("/api/contas", conta(codigo, "Requisitante", "outro${nome()}@exemplo.pt"))
            assertEquals(409, resposta.statusCode())
            assertEquals("CREDENCIAIS_EM_USO", resposta.codigo())
            assertEquals(listOf("nomeUtilizador"), resposta.campos())

            val email = anonimo().post("/api/contas", conta(codigo, nome(), "REQUISITANTE@exemplo.pt"))
            assertEquals(listOf("email"), email.campos())

            assertEquals("VALIDO", estadoCodigo(codigo))
            assertEquals(201, anonimo().post("/api/contas", conta(codigo)).statusCode())
        }

        @Test
        fun `UC11 4b indica os campos a corrigir`() {
            val codigo = emitir()

            val resposta = anonimo().post("/api/contas", conta(codigo, "a b", "sem-arroba", "curta", "outra"))

            assertEquals(422, resposta.statusCode())
            assertEquals("DADOS_CONTA_INVALIDOS", resposta.codigo())
            assertEquals(
                listOf("nomeUtilizador", "email", "palavraPasse", "confirmacaoPalavraPasse"),
                resposta.campos(),
            )
            assertEquals("VALIDO", estadoCodigo(codigo))
        }

        @Test
        fun `RS09 RS13 o mesmo codigo usado em simultaneo cria uma so conta`() {
            val codigo = emitir()
            val pedidos = List(5) { conta(codigo) }
            val clientes = List(5) { anonimo() }
            val partida = CountDownLatch(1)
            val execucao = Executors.newFixedThreadPool(5)
            val futuros =
                pedidos.mapIndexed { i, corpo ->
                    execucao.submit(
                        Callable {
                            partida.await()
                            clientes[i].post("/api/contas", corpo).statusCode()
                        },
                    )
                }
            partida.countDown()
            val estados = futuros.map { it.get(30, TimeUnit.SECONDS) }
            execucao.shutdown()

            assertEquals(1, estados.count { it == 201 }, estados.toString())
            assertTrue(estados.all { it == 201 || it == 422 }, estados.toString())
            assertEquals(
                1,
                jdbc.queryForObject(
                    "select count(*) from requisitante r join codigo_autorizacao c on c.id = r.codigo_autorizacao_id " +
                        "where c.codigo = ?",
                    Int::class.java,
                    codigo.replace("-", ""),
                ),
            )
        }

        @Test
        fun `so o bibliotecario emite codigos`() {
            assertEquals(401, anonimo().post("/api/codigos-autorizacao", "").statusCode())
            for (nome in listOf("requisitante", "gestor")) {
                val cliente = ClienteHttp(porta).also { it.entrar(nome) }
                assertEquals(403, cliente.post("/api/codigos-autorizacao", "").statusCode(), nome)
            }
        }

        private companion object {
            val sequencia = AtomicInteger()
        }
    }
