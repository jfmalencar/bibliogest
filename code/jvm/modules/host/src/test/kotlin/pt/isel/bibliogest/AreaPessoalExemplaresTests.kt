package pt.isel.bibliogest

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.ActiveProfiles
import java.net.http.HttpResponse
import java.time.LocalDateTime
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** UC08 e UC09 através da API, com a base de dados real. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class AreaPessoalExemplaresTests
    @Autowired
    constructor(
        @param:LocalServerPort private val porta: Int,
        private val jdbc: JdbcTemplate,
    ) {
        private val dados = DadosTeste(jdbc)
        private val json = ObjectMapper()
        private val balcao = ClienteHttp(porta).also { it.entrar("bibliotecario") }

        private fun HttpResponse<String>.corpo(): JsonNode = json.readTree(body())

        private fun HttpResponse<String>.codigo() = corpo()["codigo"].asText()

        private fun sessao(leitor: DadosTeste.Leitor) = ClienteHttp(porta).also { it.entrar(leitor.nomeUtilizador) }

        private fun alterar(
            exemplar: Long,
            estado: String,
            justificacao: String = "Verificado no inventário",
        ) = balcao
            .post("/api/exemplares/$exemplar/estado", """{"novoEstado":"$estado","justificacao":"$justificacao"}""")

        private fun concluido(
            requisitante: Long,
            diasAtras: Long,
        ): Long {
            val id =
                dados
                    .emprestimo(
                        dados.exemplar(estado = "DISPONIVEL"),
                        requisitante,
                        dados.hoje.minusDays(diasAtras + 1),
                    )
            jdbc.update(
                "update emprestimo set estado = 'CONCLUIDO', data_devolucao_efetiva = ? where id = ?",
                LocalDateTime.now().minusDays(diasAtras),
                id,
            )
            return id
        }

        // ---------------------------------------------------------------- UC08

        @Test
        fun `UC08 cada requisitante ve so os seus emprestimos ativos e o historico`() {
            val ana = dados.requisitante()
            val rui = dados.requisitante()
            val atrasado = dados.emprestimo(dados.exemplar(estado = "EMPRESTADO"), ana.id, dados.hoje.minusDays(2))
            val noPrazo = dados.emprestimo(dados.exemplar(estado = "EMPRESTADO"), ana.id, dados.hoje.plusDays(9))
            dados.emprestimo(dados.exemplar(estado = "EMPRESTADO"), rui.id)
            val antigo = concluido(ana.id, diasAtras = 40)
            val recente = concluido(ana.id, diasAtras = 3)
            concluido(rui.id, diasAtras = 1)

            val cliente = sessao(ana)
            val ativos = cliente.get("/api/emprestimos/ativos").corpo()
            assertEquals(listOf(atrasado, noPrazo), ativos.map { it["idEmprestimo"].asLong() })
            assertTrue(ativos[0]["atrasado"].asBoolean())
            assertEquals(2, ativos[0]["diasAtraso"].asInt())

            val historico = cliente.get("/api/emprestimos/historico?size=1").corpo()
            assertEquals(2, historico["total"].asInt())
            assertEquals(listOf(recente), historico["itens"].map { it["idEmprestimo"].asLong() })
            val segunda = cliente.get("/api/emprestimos/historico?size=1&page=1").corpo()
            assertEquals(listOf(antigo), segunda["itens"].map { it["idEmprestimo"].asLong() })
        }

        @Test
        fun `UC08 2a e 4a um requisitante sem emprestimos`() {
            val cliente = sessao(dados.requisitante())

            assertEquals(0, cliente.get("/api/emprestimos/ativos").corpo().size())
            assertEquals(0, cliente.get("/api/emprestimos/historico").corpo()["total"].asInt())
        }

        @Test
        fun `UC08 so o requisitante consulta a area pessoal`() {
            assertEquals(403, balcao.get("/api/emprestimos/ativos").statusCode())
            val anonimo = ClienteHttp(porta).also { it.get("/api/sessao") }
            assertEquals(401, anonimo.get("/api/emprestimos/historico").statusCode())
        }

        // ---------------------------------------------------------------- UC09

        @Test
        fun `UC09 envia para manutencao, termina a manutencao e guarda o historico`() {
            val exemplar = dados.exemplar(estado = "DISPONIVEL")

            val ficha = balcao.get("/api/exemplares/$exemplar").corpo()
            assertEquals(listOf("EM_MANUTENCAO", "PERDIDO"), ficha["estadosPermitidos"].map { it.asText() })

            assertEquals(
                "EM_MANUTENCAO",
                alterar(exemplar, "EM_MANUTENCAO", "Capa rasgada").corpo()["estadoOperacional"].asText(),
            )
            jdbc.update("update exemplar set estado_conservacao = 'DANIFICADO' where id = ?", exemplar)

            val reparado = alterar(exemplar, "DISPONIVEL", "Capa reparada").corpo()
            assertEquals("DISPONIVEL", reparado["estadoOperacional"].asText())
            assertEquals("BOM_ESTADO", reparado["estadoConservacao"].asText())
            val historico = reparado["historico"]
            assertEquals(listOf("Capa reparada", "Capa rasgada"), historico.map { it["justificacao"].asText() })
            assertEquals("EM_MANUTENCAO", historico[0]["estadoAnterior"].asText())
            assertEquals("Bento Bibliotecário", historico[0]["bibliotecario"].asText())
        }

        @Test
        fun `UC09 5a o exemplar reparado vai para a reserva pendente`() {
            val obra = dados.obra()
            val exemplar = dados.exemplar(obra, "EM_MANUTENCAO")
            val reserva = dados.reservaPendente(obra, dados.requisitante().id)

            val ficha = alterar(exemplar, "DISPONIVEL").corpo()

            assertEquals("RESERVADO", ficha["estadoOperacional"].asText())
            assertEquals("AGUARDANDO_LEVANTAMENTO", dados.estadoReserva(reserva))
            assertEquals(exemplar, dados.exemplarDaReserva(reserva))
        }

        @Test
        fun `UC09 4a 4b e justificacao em falta`() {
            val emprestado = dados.exemplar(estado = "EMPRESTADO")
            val r4a = alterar(emprestado, "PERDIDO")
            assertEquals(409, r4a.statusCode())
            assertEquals("EXEMPLAR_EMPRESTADO", r4a.codigo())

            val reservado = dados.exemplar(estado = "RESERVADO")
            val r4b = alterar(reservado, "EM_MANUTENCAO")
            assertEquals(409, r4b.statusCode())
            assertEquals("TRANSICAO_INVALIDA", r4b.codigo())

            val disponivel = dados.exemplar(estado = "DISPONIVEL")
            val semJustificacao = alterar(disponivel, "PERDIDO", "  ")
            assertEquals(422, semJustificacao.statusCode())
            assertEquals("JUSTIFICACAO_OBRIGATORIA", semJustificacao.codigo())
            assertEquals(
                400,
                balcao.post("/api/exemplares/$disponivel/estado", """{"novoEstado":"ARDIDO"}""").statusCode(),
            )
            assertEquals(404, alterar(999_999_999, "PERDIDO").statusCode())

            for (id in listOf(emprestado, reservado, disponivel)) {
                assertEquals(
                    0,
                    jdbc
                        .queryForObject(
                            "select count(*) from alteracao_estado_exemplar where exemplar_id = ?",
                            Int::class.java,
                            id,
                        ),
                )
            }
        }

        @Test
        fun `RS09 dar como perdido e emprestar o mesmo exemplar ao mesmo tempo deixa dados coerentes`() {
            repeat(5) {
                val exemplar = dados.exemplar(estado = "DISPONIVEL")
                val leitor = dados.requisitante()
                val partida = CountDownLatch(1)
                val execucao = Executors.newFixedThreadPool(2)
                val outroBalcao = ClienteHttp(porta).also { it.entrar("bibliotecario") }
                val perdido =
                    execucao.submit(
                        Callable {
                            partida.await()
                            alterar(exemplar, "PERDIDO").statusCode()
                        },
                    )
                val emprestimo =
                    execucao.submit(
                        Callable {
                            partida.await()
                            outroBalcao
                                .post("/api/emprestimos", """{"idRequisitante":${leitor.id},"idExemplar":$exemplar}""")
                                .statusCode()
                        },
                    )
                partida.countDown()
                val estados = perdido.get(30, TimeUnit.SECONDS) to emprestimo.get(30, TimeUnit.SECONDS)
                execucao.shutdown()

                assertTrue((estados.first == 200) != (estados.second == 201), estados.toString())
                val esperado = if (estados.first == 200) "PERDIDO" else "EMPRESTADO"
                assertEquals(esperado, dados.estadoExemplar(exemplar))
            }
        }

        @Test
        fun `UC09 so o bibliotecario gere os exemplares`() {
            val exemplar = dados.exemplar(estado = "DISPONIVEL")
            for (nome in listOf("requisitante", "gestor")) {
                val cliente = ClienteHttp(porta).also { it.entrar(nome) }
                assertEquals(403, cliente.get("/api/exemplares/$exemplar").statusCode(), nome)
            }
        }
    }
