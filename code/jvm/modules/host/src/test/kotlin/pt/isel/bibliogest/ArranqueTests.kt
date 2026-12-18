package pt.isel.bibliogest

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.client.TestRestTemplate
import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.ActiveProfiles
import pt.isel.bibliogest.comum.dominio.RegrasBiblioteca
import kotlin.test.Test
import kotlin.test.assertEquals

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ArranqueTests
    @Autowired
    constructor(
        private val rest: TestRestTemplate,
        private val jdbc: JdbcTemplate,
        private val regras: RegrasBiblioteca,
    ) {
        @Test
        fun `a aplicacao arranca e responde`() {
            val resposta = rest.getForEntity("/api/estado", Map::class.java)

            assertEquals(HttpStatus.OK, resposta.statusCode)
            assertEquals("DISPONIVEL", resposta.body?.get("estado"))
        }

        @Test
        fun `as regras da biblioteca vem da configuracao`() {
            assertEquals(RegrasBiblioteca(15, 5, 3), regras)
        }

        @Test
        fun `a migracao cria as tabelas do modelo de dominio`() {
            val tabelas =
                jdbc.queryForList(
                    "select table_name from information_schema.tables where table_schema = 'public'",
                    String::class.java,
                )

            assertEquals(
                setOf(
                    "utilizador",
                    "requisitante",
                    "bibliotecario",
                    "gestor",
                    "codigo_autorizacao",
                    "obra_bibliografica",
                    "livro",
                    "revista",
                    "exemplar",
                    "emprestimo",
                    "reserva",
                    // UC09: o histórico das alterações de estado dos exemplares (não está no modelo de domínio).
                    "alteracao_estado_exemplar",
                ),
                tabelas.toSet() - "flyway_schema_history",
            )
        }
    }
