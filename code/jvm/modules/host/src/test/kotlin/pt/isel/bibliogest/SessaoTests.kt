package pt.isel.bibliogest

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.test.context.ActiveProfiles
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Uma operação por perfil, só para os testes, enquanto não há casos de utilização protegidos. */
@RestController
class OperacoesPorPerfil {
    @GetMapping("/api/teste/requisitante")
    @PreAuthorize("hasRole('REQUISITANTE')")
    fun requisitante() = "ok"

    @GetMapping("/api/teste/bibliotecario")
    @PreAuthorize("hasRole('BIBLIOTECARIO')")
    fun bibliotecario() = "ok"

    @GetMapping("/api/teste/gestor")
    @PreAuthorize("hasRole('GESTOR')")
    fun gestor() = "ok"
}

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class SessaoTests
    @Autowired
    constructor(
        @LocalServerPort porta: Int,
        private val jdbc: JdbcTemplate,
    ) {
        private val cliente = ClienteHttp(porta)
        private val perfis = listOf("requisitante", "bibliotecario", "gestor")

        @Test
        fun `UC12 inicia sessao e identifica o perfil`() {
            for (perfil in perfis) {
                val resposta = cliente.entrar(perfil)

                assertEquals(200, resposta.statusCode())
                assertContains(resposta.body(), """"perfil":"${perfil.uppercase()}"""")
                assertEquals(resposta.body(), cliente.get("/api/sessao").body())
            }
        }

        @Test
        fun `UC12 o nome de utilizador nao distingue maiusculas`() {
            assertEquals(200, cliente.entrar("GESTOR").statusCode())
        }

        @Test
        fun `UC12 4a credenciais invalidas nao dizem qual o dado errado`() {
            val palavraPasseErrada = cliente.entrar("gestor", "errada")
            val utilizadorInexistente = cliente.entrar("ninguem")

            assertEquals(401, palavraPasseErrada.statusCode())
            assertContains(palavraPasseErrada.body(), "CREDENCIAIS_INVALIDAS")
            assertEquals(401, utilizadorInexistente.statusCode())
            assertEquals(palavraPasseErrada.body(), utilizadorInexistente.body())
            assertEquals(204, cliente.get("/api/sessao").statusCode())
        }

        @Test
        fun `cada perfil so acede as suas operacoes`() {
            for (perfil in perfis) {
                cliente.entrar(perfil)
                for (operacao in perfis) {
                    val esperado = if (operacao == perfil) 200 else 403
                    val obtido = cliente.get("/api/teste/$operacao").statusCode()
                    assertEquals(esperado, obtido, "$perfil em $operacao")
                }
            }
        }

        @Test
        fun `sem sessao as operacoes protegidas respondem 401`() {
            val resposta = cliente.get("/api/teste/gestor")

            assertEquals(401, resposta.statusCode())
            assertContains(resposta.body(), "SESSAO_NECESSARIA")
        }

        @Test
        fun `um pedido sem token CSRF e recusado`() {
            cliente.entrar("gestor")

            assertEquals(403, cliente.enviar("DELETE", "/api/sessao", comCsrf = false).statusCode())
            assertEquals(200, cliente.get("/api/sessao").statusCode())
        }

        @Test
        fun `terminar sessao retira o acesso`() {
            cliente.entrar("gestor")

            assertEquals(204, cliente.delete("/api/sessao").statusCode())
            assertEquals(204, cliente.get("/api/sessao").statusCode())
            assertEquals(401, cliente.get("/api/teste/gestor").statusCode())
        }

        @Test
        fun `cada autenticacao usa um identificador de sessao novo`() {
            cliente.entrar("requisitante")
            val primeiro = assertNotNull(cliente.cookie("JSESSIONID"))
            cliente.entrar("gestor")

            assertNotEquals(primeiro, cliente.cookie("JSESSIONID"))
        }

        @Test
        fun `RS10 palavras-passe iguais ficam com valores guardados diferentes`() {
            // Só as contas com palavra-passe: as criadas pelos testes de empréstimos não a têm.
            val valores =
                jdbc.queryForList(
                    "select palavra_passe_hash from utilizador where palavra_passe_hash like '$2%'",
                    String::class.java,
                )

            assertTrue(valores.size >= 5)
            assertEquals(valores.size, valores.toSet().size)
            assertTrue(valores.none { "biblioteca" in it })
        }
    }
