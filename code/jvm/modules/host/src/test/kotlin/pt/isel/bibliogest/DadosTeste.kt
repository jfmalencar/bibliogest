package pt.isel.bibliogest

import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicInteger

/**
 * Cria dados com valores únicos, guardados de imediato: os pedidos HTTP dos testes correm noutra transação
 * e têm de os ver. Cada teste usa só os registos que criou.
 */
class DadosTeste(
    private val jdbc: JdbcTemplate,
) {
    val hoje: LocalDate = LocalDate.now(ZoneId.of("Europe/Lisbon"))

    private fun unico() = "t${contador.incrementAndGet()}x${System.nanoTime() % 1_000_000}"

    private fun inserir(
        sql: String,
        vararg valores: Any?,
    ): Long = jdbc.queryForObject("$sql returning id", Long::class.java, *valores)!!

    fun obra(
        nome: String = "Obra de teste",
        categoria: String = "Teste",
    ): Long {
        val obra =
            inserir(
                "insert into obra_bibliografica (nome_obra, autor, editora, ano_publicacao, categoria) " +
                    "values (?, 'Autor', 'Editora', 2020, ?)",
                nome,
                categoria,
            )
        jdbc.update("insert into livro (id, isbn) values (?, ?)", obra, unico().take(13))
        return obra
    }

    fun exemplar(
        obra: Long = obra(),
        estado: String = "DISPONIVEL",
    ): Long =
        inserir(
            "insert into exemplar (obra_id, localizacao_estante, estado_operacional, estado_conservacao) " +
                "values (?, 'T-01', ?, 'BOM_ESTADO')",
            obra,
            estado,
        )

    /** O número de leitor serve também de nome de utilizador; a palavra-passe é "biblioteca". */
    data class Leitor(
        val id: Long,
        val numeroLeitor: String,
    ) {
        val nomeUtilizador get() = numeroLeitor
    }

    fun requisitante(estadoConta: String = "ATIVA"): Leitor {
        val nome = unico()
        val id =
            inserir(
                "insert into utilizador (nome, nome_utilizador, email, palavra_passe_hash) values (?, ?, ?, ?)",
                "Leitor $nome",
                nome,
                "$nome@exemplo.pt",
                codificador.encode("biblioteca"),
            )
        jdbc
            .update(
                "insert into requisitante (id, numero_leitor, estado_conta) values (?, ?, ?)",
                id,
                nome,
                estadoConta,
            )
        return Leitor(id, nome)
    }

    fun emprestimo(
        exemplar: Long,
        requisitante: Long,
        dataLimite: LocalDate = hoje.plusDays(10),
    ): Long =
        inserir(
            "insert into emprestimo (exemplar_id, requisitante_id, data_emprestimo, data_limite_devolucao, estado) " +
                "values (?, ?, ?, ?, 'ATIVO')",
            exemplar,
            requisitante,
            dataLimite.minusDays(15),
            dataLimite,
        )

    fun reservaPendente(
        obra: Long,
        requisitante: Long,
        dataReserva: LocalDateTime = LocalDateTime.now().minusDays(1),
    ): Long =
        inserir(
            "insert into reserva (obra_id, requisitante_id, data_reserva, estado) values (?, ?, ?, 'PENDENTE')",
            obra,
            requisitante,
            dataReserva,
        )

    fun reservaAguardando(
        obra: Long,
        requisitante: Long,
        exemplar: Long,
        dataLimite: LocalDateTime = LocalDateTime.now().plusDays(1),
    ): Long =
        inserir(
            "insert into reserva " +
                "(obra_id, requisitante_id, exemplar_id, data_reserva, data_limite_levantamento, estado) " +
                "values (?, ?, ?, localtimestamp - interval '5 days', ?, 'AGUARDANDO_LEVANTAMENTO')",
            obra,
            requisitante,
            exemplar,
            dataLimite,
        )

    fun estadoEmprestimo(id: Long): String =
        jdbc.queryForObject("select estado from emprestimo where id = ?", String::class.java, id)!!

    fun estadoExemplar(id: Long): String =
        jdbc.queryForObject("select estado_operacional from exemplar where id = ?", String::class.java, id)!!

    fun estadoReserva(id: Long): String =
        jdbc.queryForObject("select estado from reserva where id = ?", String::class.java, id)!!

    fun exemplarDaReserva(id: Long): Long? =
        jdbc.queryForObject("select exemplar_id from reserva where id = ?", Long::class.java, id)

    fun emprestimosAtivos(requisitante: Long): Int =
        jdbc.queryForObject(
            "select count(*) from emprestimo where requisitante_id = ? and estado <> 'CONCLUIDO'",
            Int::class.java,
            requisitante,
        )!!

    companion object {
        private val contador = AtomicInteger()

        /**
         * Cada conta recebe um valor diferente, como na aplicação (RS10). O custo baixo só acelera os testes:
         * o custo fica registado no próprio valor, e a aplicação verifica-o na mesma.
         */
        private val codificador = BCryptPasswordEncoder(4)
    }
}
