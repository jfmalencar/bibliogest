package pt.isel.bibliogest

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.ActiveProfiles
import org.springframework.transaction.annotation.Transactional
import kotlin.test.Test
import kotlin.test.assertFailsWith

/** Regras de negócio que a base de dados garante, mesmo com pedidos em simultâneo (RS09). */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class EsquemaTests
    @Autowired
    constructor(
        private val jdbc: JdbcTemplate,
    ) {
        @Test
        fun `um exemplar nao pode ter dois emprestimos ativos`() {
            val exemplar = inserirExemplar(inserirObra())
            inserirEmprestimo(exemplar, inserirRequisitante("ana"), "EM_ATRASO")

            assertFailsWith<DataIntegrityViolationException> {
                inserirEmprestimo(exemplar, inserirRequisitante("rui"), "ATIVO")
            }
        }

        @Test
        fun `um exemplar nao pode aguardar levantamento em duas reservas`() {
            val obra = inserirObra()
            val exemplar = inserirExemplar(obra)
            inserirReserva(obra, inserirRequisitante("ana"), exemplar)

            assertFailsWith<DataIntegrityViolationException> {
                inserirReserva(obra, inserirRequisitante("rui"), exemplar)
            }
        }

        @Test
        fun `um requisitante nao pode ter duas reservas ativas da mesma obra`() {
            val obra = inserirObra()
            val requisitante = inserirRequisitante("ana")
            inserirReserva(obra, requisitante, exemplar = null)

            assertFailsWith<DataIntegrityViolationException> {
                inserirReserva(obra, requisitante, exemplar = null)
            }
        }

        private fun inserir(
            sql: String,
            vararg valores: Any?,
        ): Long = jdbc.queryForObject("$sql returning id", Long::class.java, *valores)!!

        private fun inserirObra() =
            inserir(
                """
                insert into obra_bibliografica (nome_obra, autor, editora, ano_publicacao, categoria)
                values ('Os Maias', 'Eça de Queirós', 'Porto Editora', 2016, 'Romance')
                """.trimIndent(),
            )

        private fun inserirExemplar(obra: Long) =
            inserir(
                """
                insert into exemplar (obra_id, localizacao_estante, estado_operacional, estado_conservacao)
                values (?, 'A1', 'DISPONIVEL', 'BOM_ESTADO')
                """.trimIndent(),
                obra,
            )

        private fun inserirRequisitante(nome: String): Long {
            val utilizador =
                inserir(
                    """
                    insert into utilizador (nome, nome_utilizador, email, palavra_passe_hash)
                    values (?, ?, ?, 'x')
                    """.trimIndent(),
                    nome,
                    nome,
                    "$nome@exemplo.pt",
                )
            return inserir(
                "insert into requisitante (id, numero_leitor, estado_conta) values (?, ?, 'ATIVA')",
                utilizador,
                "L-$nome",
            )
        }

        private fun inserirEmprestimo(
            exemplar: Long,
            requisitante: Long,
            estado: String,
        ) = inserir(
            """
            insert into emprestimo (exemplar_id, requisitante_id, data_emprestimo, data_limite_devolucao, estado)
            values (?, ?, date '2027-01-04', date '2027-01-19', ?)
            """.trimIndent(),
            exemplar,
            requisitante,
            estado,
        )

        private fun inserirReserva(
            obra: Long,
            requisitante: Long,
            exemplar: Long?,
        ): Long {
            val estado = if (exemplar == null) "PENDENTE" else "AGUARDANDO_LEVANTAMENTO"
            val prazo = if (exemplar == null) "null" else "timestamp '2027-01-07 10:00'"
            return inserir(
                """
                insert into reserva
                    (obra_id, requisitante_id, exemplar_id, data_reserva, data_limite_levantamento, estado)
                values (?, ?, ?::bigint, timestamp '2027-01-04 10:00', $prazo, ?)
                """.trimIndent(),
                obra,
                requisitante,
                exemplar,
                estado,
            )
        }
    }
