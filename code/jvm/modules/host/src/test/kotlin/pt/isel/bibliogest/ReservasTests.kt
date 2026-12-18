package pt.isel.bibliogest

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.ActiveProfiles
import pt.isel.bibliogest.prazos.dominio.ServicoPrazos
import java.net.http.HttpResponse
import java.time.LocalDateTime
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** UC03, UC07 e a verificação de prazos, através da API e com a base de dados real. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ReservasTests
    @Autowired
    constructor(
        @param:LocalServerPort private val porta: Int,
        jdbc: JdbcTemplate,
        private val prazos: ServicoPrazos,
    ) {
        private val dados = DadosTeste(jdbc)
        private val json = ObjectMapper()

        private fun HttpResponse<String>.corpo(): JsonNode = json.readTree(body())

        private fun HttpResponse<String>.codigo() = corpo()["codigo"].asText()

        private fun sessao(leitor: DadosTeste.Leitor) = ClienteHttp(porta).also { it.entrar(leitor.nomeUtilizador) }

        private fun ClienteHttp.reservar(obra: Long) = post("/api/obras/$obra/reservas", "")

        /** Uma obra cujo único exemplar está emprestado, como no UC03. */
        private fun obraSemLivres(): Pair<Long, Long> {
            val obra = dados.obra("Sem livres")
            return obra to dados.exemplar(obra, "EMPRESTADO")
        }

        // ---------------------------------------------------------------- UC03

        @Test
        fun `UC03 a reserva entra no fim da fila e aparece na lista do requisitante`() {
            val (obra, _) = obraSemLivres()
            val primeiro = dados.requisitante()
            val segundo = dados.requisitante()

            val r1 = sessao(primeiro).reservar(obra)
            assertEquals(201, r1.statusCode(), r1.body())
            assertEquals(1, r1.corpo()["posicaoFila"].asInt())

            val cliente = sessao(segundo)
            val r2 = cliente.reservar(obra)
            assertEquals(2, r2.corpo()["posicaoFila"].asInt())
            assertEquals("PENDENTE", dados.estadoReserva(r2.corpo()["idReserva"].asLong()))

            val lista = cliente.get("/api/reservas").corpo()
            assertEquals(1, lista.size())
            assertEquals(obra, lista[0]["idObra"].asLong())
            assertEquals(2, lista[0]["posicaoFila"].asInt())
        }

        @Test
        fun `UC03 2a obra com exemplares disponiveis`() {
            val obra = dados.obra()
            dados.exemplar(obra, "DISPONIVEL")

            val resposta = sessao(dados.requisitante()).reservar(obra)

            assertEquals(409, resposta.statusCode())
            assertEquals("OBRA_DISPONIVEL", resposta.codigo())
        }

        @Test
        fun `UC03 3a reserva repetida e conta suspensa`() {
            val (obra, _) = obraSemLivres()
            val cliente = sessao(dados.requisitante())
            assertEquals(201, cliente.reservar(obra).statusCode())

            val repetida = cliente.reservar(obra)
            assertEquals(409, repetida.statusCode())
            assertEquals("RESERVA_DUPLICADA", repetida.codigo())

            val suspensa = sessao(dados.requisitante("SUSPENSA")).reservar(obra)
            assertEquals(422, suspensa.statusCode())
            assertEquals("CONTA_INATIVA", suspensa.codigo())
            assertEquals(404, cliente.reservar(999_999_999).statusCode())
        }

        @Test
        fun `RS09 a mesma reserva pedida em simultaneo fica registada uma so vez`() {
            val (obra, _) = obraSemLivres()
            val leitor = dados.requisitante()
            val clientes = List(5) { sessao(leitor) }

            val estados = emSimultaneo(clientes.map { c -> { c.reservar(obra).statusCode() } })

            assertEquals(1, estados.count { it == 201 }, estados.toString())
            assertTrue(estados.all { it == 201 || it == 409 }, estados.toString())
        }

        // ---------------------------------------------------------------- UC07

        @Test
        fun `UC07 cancela uma reserva pendente e a seguinte sobe na fila`() {
            val (obra, _) = obraSemLivres()
            val primeiro = sessao(dados.requisitante())
            val segundo = sessao(dados.requisitante())
            val idReserva = primeiro.reservar(obra).corpo()["idReserva"].asLong()
            segundo.reservar(obra)

            assertEquals(204, primeiro.delete("/api/reservas/$idReserva").statusCode())

            assertEquals("CANCELADA", dados.estadoReserva(idReserva))
            assertEquals(0, primeiro.get("/api/reservas").corpo().size())
            assertEquals(1, segundo.get("/api/reservas").corpo()[0]["posicaoFila"].asInt())
        }

        @Test
        fun `UC07 5a o exemplar da reserva cancelada passa a reserva seguinte`() {
            val obra = dados.obra()
            val exemplar = dados.exemplar(obra, "RESERVADO")
            val titular = dados.requisitante()
            val aguardando = dados.reservaAguardando(obra, titular.id, exemplar)
            val seguinte = dados.reservaPendente(obra, dados.requisitante().id)

            assertEquals(204, sessao(titular).delete("/api/reservas/$aguardando").statusCode())

            assertEquals("CANCELADA", dados.estadoReserva(aguardando))
            assertEquals("AGUARDANDO_LEVANTAMENTO", dados.estadoReserva(seguinte))
            assertEquals(exemplar, dados.exemplarDaReserva(seguinte))
            assertEquals("RESERVADO", dados.estadoExemplar(exemplar))
        }

        @Test
        fun `UC07 so o titular cancela e uma reserva cancelada nao volta a ser cancelada`() {
            val (obra, _) = obraSemLivres()
            val titular = sessao(dados.requisitante())
            val idReserva = titular.reservar(obra).corpo()["idReserva"].asLong()

            val alheia = sessao(dados.requisitante()).delete("/api/reservas/$idReserva")
            assertEquals(404, alheia.statusCode())
            assertEquals("RESERVA_INEXISTENTE", alheia.codigo())
            assertEquals("PENDENTE", dados.estadoReserva(idReserva))

            assertEquals(204, titular.delete("/api/reservas/$idReserva").statusCode())
            assertEquals(409, titular.delete("/api/reservas/$idReserva").statusCode())
        }

        @Test
        fun `RS09 cancelar e levantar o exemplar ao mesmo tempo deixa dados coerentes`() {
            repeat(5) {
                val obra = dados.obra()
                val exemplar = dados.exemplar(obra, "RESERVADO")
                val titular = dados.requisitante()
                val reserva = dados.reservaAguardando(obra, titular.id, exemplar)
                val leitor = sessao(titular)
                val balcao = ClienteHttp(porta).also { it.entrar("bibliotecario") }

                val estados =
                    emSimultaneo(
                        listOf(
                            { leitor.delete("/api/reservas/$reserva").statusCode() },
                            {
                                balcao
                                    .post(
                                        "/api/emprestimos",
                                        """{"idRequisitante":${titular.id},"idExemplar":$exemplar}""",
                                    ).statusCode()
                            },
                        ),
                    )

                // Se o cancelamento terminar primeiro, o exemplar fica disponível e o empréstimo ao mesmo
                // leitor é legítimo. O que não pode acontecer é um estado incoerente.
                val (cancelou, emprestou) = estados
                assertTrue(cancelou == 204 || emprestou == 201, estados.toString())
                if (emprestou == 201) {
                    assertEquals("EMPRESTADO", dados.estadoExemplar(exemplar))
                    assertTrue(dados.estadoReserva(reserva) in setOf("CONCLUIDA", "CANCELADA"))
                    assertEquals(1, dados.emprestimosAtivos(titular.id))
                } else {
                    assertEquals("DISPONIVEL", dados.estadoExemplar(exemplar))
                    assertEquals("CANCELADA", dados.estadoReserva(reserva))
                    assertEquals(0, dados.emprestimosAtivos(titular.id))
                }
            }
        }

        // ---------------------------------------------------------------- Prazos

        @Test
        fun `a reserva com o prazo terminado expira e o exemplar passa a reserva seguinte`() {
            val obra = dados.obra()
            val exemplar = dados.exemplar(obra, "RESERVADO")
            val expirada =
                dados.reservaAguardando(obra, dados.requisitante().id, exemplar, LocalDateTime.now().minusHours(1))
            val seguinte = dados.reservaPendente(obra, dados.requisitante().id)
            val noPrazo = dados.reservaAguardando(obra, dados.requisitante().id, dados.exemplar(obra, "RESERVADO"))

            assertTrue(prazos.verificarReservasExpiradas(LocalDateTime.now()) >= 1)

            assertEquals("EXPIRADA", dados.estadoReserva(expirada))
            assertEquals("AGUARDANDO_LEVANTAMENTO", dados.estadoReserva(seguinte))
            assertEquals(exemplar, dados.exemplarDaReserva(seguinte))
            assertEquals("AGUARDANDO_LEVANTAMENTO", dados.estadoReserva(noPrazo))
        }

        @Test
        fun `o emprestimo com a data limite ultrapassada passa a EM_ATRASO`() {
            val requisitante = dados.requisitante().id
            val atrasado =
                dados.emprestimo(dados.exemplar(estado = "EMPRESTADO"), requisitante, dados.hoje.minusDays(1))
            val noPrazo = dados.emprestimo(dados.exemplar(estado = "EMPRESTADO"), requisitante, dados.hoje)

            prazos.verificarAtrasos(LocalDateTime.now())

            assertEquals("EM_ATRASO", dados.estadoEmprestimo(atrasado))
            assertEquals("ATIVO", dados.estadoEmprestimo(noPrazo))
        }

        // ---------------------------------------------------------------- Perfis

        @Test
        fun `so o requisitante reserva e cancela`() {
            val (obra, _) = obraSemLivres()
            val anonimo = ClienteHttp(porta).also { it.get("/api/sessao") }
            assertEquals(401, anonimo.reservar(obra).statusCode())
            assertEquals(401, anonimo.get("/api/reservas").statusCode())

            for (nome in listOf("bibliotecario", "gestor")) {
                val cliente = ClienteHttp(porta).also { it.entrar(nome) }
                assertEquals(403, cliente.reservar(obra).statusCode(), nome)
                assertEquals(403, cliente.get("/api/reservas").statusCode(), nome)
            }
        }

        /** Lança as operações ao mesmo tempo e devolve os resultados pela mesma ordem. */
        private fun <T> emSimultaneo(operacoes: List<() -> T>): List<T> {
            val partida = CountDownLatch(1)
            val execucao = Executors.newFixedThreadPool(operacoes.size)
            try {
                val futuros =
                    operacoes.map { op ->
                        execucao.submit(
                            Callable {
                                partida.await()
                                op()
                            },
                        )
                    }
                partida.countDown()
                return futuros.map { it.get(30, TimeUnit.SECONDS) }
            } finally {
                execucao.shutdown()
            }
        }
    }
