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
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** UC01, UC02 e UC06 através da API, com a base de dados real e o controlo de acesso. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class EmprestimosTests
    @Autowired
    constructor(
        @param:LocalServerPort private val porta: Int,
        jdbc: JdbcTemplate,
    ) {
        private val dados = DadosTeste(jdbc)
        private val json = ObjectMapper()

        private fun balcao() = ClienteHttp(porta).also { it.entrar("bibliotecario") }

        private val bibliotecario = balcao()

        private fun HttpResponse<String>.corpo(): JsonNode = json.readTree(body())

        private fun HttpResponse<String>.codigo() = corpo()["codigo"].asText()

        private fun ClienteHttp.emprestar(
            requisitante: Long,
            exemplar: Long,
        ) = post("/api/emprestimos", """{"idRequisitante":$requisitante,"idExemplar":$exemplar}""")

        private fun ClienteHttp.devolver(
            exemplar: Long,
            danificado: Boolean = false,
        ) = post("/api/devolucoes", """{"idExemplar":$exemplar,"danificado":$danificado}""")

        // ---------------------------------------------------------------- UC01

        @Test
        fun `UC01 valida o requisitante e regista o emprestimo`() {
            val leitor = dados.requisitante()
            val exemplar = dados.exemplar(dados.obra("Os Maias"))

            val validacao = bibliotecario.get("/api/requisitantes/${leitor.numeroLeitor}/elegibilidade")
            assertEquals(200, validacao.statusCode())
            assertEquals(leitor.id, validacao.corpo()["idRequisitante"].asLong())
            assertEquals(0, validacao.corpo()["emprestimosAtivos"].asInt())
            assertEquals(5, validacao.corpo()["limiteEmprestimos"].asInt())

            val resposta = bibliotecario.emprestar(leitor.id, exemplar)
            assertEquals(201, resposta.statusCode())
            assertEquals(dados.hoje.plusDays(15).toString(), resposta.corpo()["dataLimiteDevolucao"].asText())
            assertEquals("Os Maias", resposta.corpo()["nomeObra"].asText())
            assertEquals("EMPRESTADO", dados.estadoExemplar(exemplar))
            assertEquals(1, dados.emprestimosAtivos(leitor.id))
        }

        @Test
        fun `UC01 o titular levanta o exemplar reservado`() {
            val leitor = dados.requisitante()
            val obra = dados.obra()
            val exemplar = dados.exemplar(obra, "RESERVADO")
            val reserva = dados.reservaAguardando(obra, leitor.id, exemplar)

            assertEquals(201, bibliotecario.emprestar(leitor.id, exemplar).statusCode())
            assertEquals("CONCLUIDA", dados.estadoReserva(reserva))
        }

        @Test
        fun `UC01 3a conta suspensa`() {
            val suspenso = dados.requisitante("SUSPENSA")

            val validacao = bibliotecario.get("/api/requisitantes/${suspenso.numeroLeitor}/elegibilidade")
            assertEquals(422, validacao.statusCode())
            assertEquals("CONTA_INATIVA", validacao.codigo())

            val emprestimo = bibliotecario.emprestar(suspenso.id, dados.exemplar())
            assertEquals(422, emprestimo.statusCode())
            assertEquals("CONTA_INATIVA", emprestimo.codigo())
        }

        @Test
        fun `UC01 numero de leitor desconhecido`() {
            val resposta = bibliotecario.get("/api/requisitantes/NAO-EXISTE/elegibilidade")

            assertEquals(404, resposta.statusCode())
            assertEquals("REQUISITANTE_INEXISTENTE", resposta.codigo())
        }

        @Test
        fun `UC01 5a exemplar emprestado`() {
            val exemplar = dados.exemplar()
            assertEquals(201, bibliotecario.emprestar(dados.requisitante().id, exemplar).statusCode())

            val resposta = bibliotecario.emprestar(dados.requisitante().id, exemplar)
            assertEquals(409, resposta.statusCode())
            assertEquals("EXEMPLAR_INDISPONIVEL", resposta.codigo())
        }

        @Test
        fun `UC01 5a exemplar reservado para outro requisitante`() {
            val obra = dados.obra()
            val exemplar = dados.exemplar(obra, "RESERVADO")
            val reserva = dados.reservaAguardando(obra, dados.requisitante().id, exemplar)

            val resposta = bibliotecario.emprestar(dados.requisitante().id, exemplar)
            assertEquals(409, resposta.statusCode())
            assertEquals("EXEMPLAR_RESERVADO", resposta.codigo())
            assertEquals("AGUARDANDO_LEVANTAMENTO", dados.estadoReserva(reserva))
        }

        @Test
        fun `UC01 5b limite de emprestimos`() {
            val leitor = dados.requisitante()
            repeat(5) { assertEquals(201, bibliotecario.emprestar(leitor.id, dados.exemplar()).statusCode()) }
            val sexto = dados.exemplar()

            val resposta = bibliotecario.emprestar(leitor.id, sexto)
            assertEquals(422, resposta.statusCode())
            assertEquals("LIMITE_EMPRESTIMOS", resposta.codigo())
            assertEquals("DISPONIVEL", dados.estadoExemplar(sexto))
        }

        @Test
        fun `UC01 exemplar inexistente e pedido mal formado`() {
            val leitor = dados.requisitante()

            assertEquals("EXEMPLAR_INEXISTENTE", bibliotecario.emprestar(leitor.id, 999_999_999).codigo())
            val malFormado = bibliotecario.post("/api/emprestimos", """{"idRequisitante":"abc"}""")
            assertEquals(400, malFormado.statusCode())
            assertEquals("DADOS_INVALIDOS", malFormado.codigo())
        }

        @Test
        fun `RS09 dois pedidos simultaneos do mesmo exemplar so registam um emprestimo`() {
            repeat(5) {
                val exemplar = dados.exemplar()
                val leitores = List(2) { dados.requisitante() }

                val balcoes = leitores.map { balcao() }

                val estados = emSimultaneo(leitores.zip(balcoes) { leitor, b -> { b.emprestar(leitor.id, exemplar) } })

                assertEquals(listOf(201, 409), estados.map { it.statusCode() }.sorted())
                assertEquals(1, leitores.sumOf { dados.emprestimosAtivos(it.id) })
            }
        }

        @Test
        fun `RS09 dois balcoes ao mesmo tempo nao ultrapassam o limite de emprestimos`() {
            repeat(5) {
                val leitor = dados.requisitante()
                repeat(4) { dados.emprestimo(dados.exemplar(estado = "EMPRESTADO"), leitor.id) }
                val exemplares = List(2) { dados.exemplar() }

                val balcoes = exemplares.map { balcao() }

                val estados =
                    emSimultaneo(exemplares.zip(balcoes) { exemplar, b -> { b.emprestar(leitor.id, exemplar) } })

                assertEquals(listOf(201, 422), estados.map { it.statusCode() }.sorted())
                assertEquals(5, dados.emprestimosAtivos(leitor.id))
            }
        }

        // ---------------------------------------------------------------- UC02 e UC06

        @Test
        fun `UC02 regista a devolucao e o exemplar fica disponivel`() {
            val leitor = dados.requisitante()
            val exemplar = dados.exemplar(estado = "EMPRESTADO")
            dados.emprestimo(exemplar, leitor.id)

            val resposta = bibliotecario.devolver(exemplar)

            assertEquals(200, resposta.statusCode())
            assertEquals("DISPONIVEL", resposta.corpo()["destinoExemplar"].asText())
            assertFalse(resposta.corpo()["atraso"].asBoolean())
            assertEquals("DISPONIVEL", dados.estadoExemplar(exemplar))
            assertEquals(0, dados.emprestimosAtivos(leitor.id))
        }

        @Test
        fun `UC02 3a devolucao fora do prazo`() {
            val exemplar = dados.exemplar(estado = "EMPRESTADO")
            dados.emprestimo(exemplar, dados.requisitante().id, dataLimite = dados.hoje.minusDays(4))

            val resposta = bibliotecario.devolver(exemplar)

            assertTrue(resposta.corpo()["atraso"].asBoolean())
            assertEquals(4, resposta.corpo()["diasAtraso"].asInt())
        }

        @Test
        fun `UC02 4a exemplar danificado vai para manutencao e a reserva continua pendente`() {
            val obra = dados.obra()
            val exemplar = dados.exemplar(obra, "EMPRESTADO")
            dados.emprestimo(exemplar, dados.requisitante().id)
            val reserva = dados.reservaPendente(obra, dados.requisitante().id)

            val resposta = bibliotecario.devolver(exemplar, danificado = true)

            assertEquals("EM_MANUTENCAO", resposta.corpo()["destinoExemplar"].asText())
            assertEquals("EM_MANUTENCAO", dados.estadoExemplar(exemplar))
            assertEquals("PENDENTE", dados.estadoReserva(reserva))
        }

        @Test
        fun `UC02 exemplar sem emprestimo ativo`() {
            val resposta = bibliotecario.devolver(dados.exemplar())

            assertEquals(409, resposta.statusCode())
            assertEquals("SEM_EMPRESTIMO_ATIVO", resposta.codigo())
        }

        @Test
        fun `UC06 o exemplar devolvido vai para a reserva mais antiga de uma conta ativa`() {
            val obra = dados.obra()
            val exemplar = dados.exemplar(obra, "EMPRESTADO")
            dados.emprestimo(exemplar, dados.requisitante().id)
            val agora = LocalDateTime.now()
            val suspensa = dados.reservaPendente(obra, dados.requisitante("SUSPENSA").id, agora.minusDays(9))
            val antiga = dados.reservaPendente(obra, dados.requisitante().id, agora.minusDays(5))
            val recente = dados.reservaPendente(obra, dados.requisitante().id, agora.minusDays(1))

            val resposta = bibliotecario.devolver(exemplar)

            assertEquals("RESERVADO", resposta.corpo()["destinoExemplar"].asText())
            assertEquals("RESERVADO", dados.estadoExemplar(exemplar))
            assertEquals("AGUARDANDO_LEVANTAMENTO", dados.estadoReserva(antiga))
            assertEquals(exemplar, dados.exemplarDaReserva(antiga))
            assertEquals("PENDENTE", dados.estadoReserva(suspensa))
            assertEquals("PENDENTE", dados.estadoReserva(recente))
        }

        @Test
        fun `RS09 dois exemplares devolvidos ao mesmo tempo nao ficam para a mesma reserva`() {
            repeat(5) {
                val obra = dados.obra()
                val exemplares = List(2) { dados.exemplar(obra, "EMPRESTADO") }
                exemplares.forEach { dados.emprestimo(it, dados.requisitante().id) }
                val reserva = dados.reservaPendente(obra, dados.requisitante().id)

                val balcoes = exemplares.map { balcao() }

                val estados = emSimultaneo(exemplares.zip(balcoes) { exemplar, b -> { b.devolver(exemplar) } })

                assertEquals(listOf(200, 200), estados.map { it.statusCode() })
                assertEquals(listOf("DISPONIVEL", "RESERVADO"), exemplares.map(dados::estadoExemplar).sorted())
                assertTrue(dados.exemplarDaReserva(reserva) in exemplares)
            }
        }

        @Test
        fun `RS09 o mesmo exemplar devolvido em dois balcoes so conta uma vez`() {
            val exemplar = dados.exemplar(estado = "EMPRESTADO")
            dados.emprestimo(exemplar, dados.requisitante().id)

            val balcoes = List(2) { balcao() }

            val estados = emSimultaneo(balcoes.map { b -> { b.devolver(exemplar) } })

            assertEquals(listOf(200, 409), estados.map { it.statusCode() }.sorted())
        }

        // ---------------------------------------------------------------- Perfis

        @Test
        fun `so o bibliotecario regista emprestimos e devolucoes`() {
            val exemplar = dados.exemplar()
            val leitor = dados.requisitante()

            for (perfil in listOf("requisitante", "gestor")) {
                val cliente = ClienteHttp(porta).also { it.entrar(perfil) }
                assertEquals(403, cliente.emprestar(leitor.id, exemplar).statusCode())
                assertEquals(403, cliente.devolver(exemplar).statusCode())
                assertEquals(403, cliente.get("/api/requisitantes/${leitor.numeroLeitor}/elegibilidade").statusCode())
            }
            // Sem sessão: como um navegador, recebe primeiro o token CSRF e só depois faz o pedido.
            val anonimo = ClienteHttp(porta).also { it.get("/api/sessao") }
            assertEquals(401, anonimo.emprestar(leitor.id, exemplar).statusCode())
            assertEquals(401, anonimo.get("/api/requisitantes/${leitor.numeroLeitor}/elegibilidade").statusCode())
            assertEquals("DISPONIVEL", dados.estadoExemplar(exemplar))
        }

        /** Arranca os pedidos o mais perto possível do mesmo instante, cada um na sua sessão, e espera pelas respostas. */
        private fun emSimultaneo(preparados: List<() -> HttpResponse<String>>): List<HttpResponse<String>> {
            val partida = CountDownLatch(1)
            val execucao = Executors.newFixedThreadPool(preparados.size)
            try {
                val futuros =
                    preparados.map { pedido ->
                        execucao.submit<HttpResponse<String>> {
                            partida.await()
                            pedido()
                        }
                    }
                partida.countDown()
                return futuros.map { it.get(30, TimeUnit.SECONDS) }
            } finally {
                execucao.shutdownNow()
            }
        }
    }
