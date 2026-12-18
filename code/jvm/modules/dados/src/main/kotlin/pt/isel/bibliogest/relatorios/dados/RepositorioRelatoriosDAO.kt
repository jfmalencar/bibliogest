package pt.isel.bibliogest.relatorios.dados

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Repository
import pt.isel.bibliogest.relatorios.dominio.IRepositorioRelatorios
import pt.isel.bibliogest.relatorios.dominio.LinhaAtrasos
import pt.isel.bibliogest.relatorios.dominio.LinhaObraRequisitada
import pt.isel.bibliogest.relatorios.dominio.LinhaReservas
import pt.isel.bibliogest.relatorios.dominio.LinhaRotacao
import java.time.LocalDate

/** UC10: SQL de agregação com JDBC. Os intervalos são fechados: [inicio, fim], em dias. */
@Repository
internal class RepositorioRelatoriosDAO(
    private val jdbc: NamedParameterJdbcTemplate,
) : IRepositorioRelatorios {
    private fun periodo(
        inicio: LocalDate,
        fim: LocalDate,
    ) = MapSqlParameterSource().addValue("inicio", inicio).addValue("fim", fim).addValue("depois", fim.plusDays(1))

    override fun rotacao(
        inicio: LocalDate,
        fim: LocalDate,
    ): List<LinhaRotacao> =
        jdbc.query(
            """
            with acervo as (
                select o.categoria, count(*) as exemplares
                from exemplar e join obra_bibliografica o on o.id = e.obra_id
                where e.estado_operacional <> 'PERDIDO'
                group by o.categoria
            ), uso as (
                select o.categoria, count(*) as emprestimos
                from emprestimo m
                join exemplar e on e.id = m.exemplar_id
                join obra_bibliografica o on o.id = e.obra_id
                where m.data_emprestimo between :inicio and :fim
                group by o.categoria
            )
            select coalesce(a.categoria, u.categoria) as categoria,
                   coalesce(a.exemplares, 0) as exemplares, coalesce(u.emprestimos, 0) as emprestimos
            from acervo a full join uso u on u.categoria = a.categoria
            """.trimIndent(),
            periodo(inicio, fim),
        ) { rs, _ -> LinhaRotacao(rs.getString("categoria"), rs.getLong("exemplares"), rs.getLong("emprestimos")) }

    override fun obrasMaisRequisitadas(
        inicio: LocalDate,
        fim: LocalDate,
        limite: Int,
    ): List<LinhaObraRequisitada> =
        jdbc.query(
            """
            select o.id, o.nome_obra, r.volume, r.numero, o.autor, o.categoria, count(*) as emprestimos
            from emprestimo m
            join exemplar e on e.id = m.exemplar_id
            join obra_bibliografica o on o.id = e.obra_id
            left join revista r on r.id = o.id
            where m.data_emprestimo between :inicio and :fim
            group by o.id, r.volume, r.numero
            order by emprestimos desc, o.nome_obra, o.id
            limit :limite
            """.trimIndent(),
            periodo(inicio, fim).addValue("limite", limite),
        ) { rs, _ ->
            LinhaObraRequisitada(
                idObra = rs.getLong("id"),
                nomeObra = rs.getString("nome_obra"),
                volume = rs.getObject("volume") as Int?,
                numero = rs.getObject("numero") as Int?,
                autor = rs.getString("autor"),
                categoria = rs.getString("categoria"),
                emprestimos = rs.getLong("emprestimos"),
            )
        }

    override fun reservas(
        inicio: LocalDate,
        fim: LocalDate,
    ): List<LinhaReservas> =
        jdbc.query(
            """
            select o.categoria,
                   count(*) as total,
                   count(*) filter (where r.estado = 'CONCLUIDA') as satisfeitas,
                   count(*) filter (where r.estado = 'EXPIRADA') as expiradas,
                   count(*) filter (where r.estado = 'CANCELADA') as canceladas,
                   count(*) filter (where r.estado in ('PENDENTE', 'AGUARDANDO_LEVANTAMENTO')) as em_espera
            from reserva r join obra_bibliografica o on o.id = r.obra_id
            where r.data_reserva >= :inicio and r.data_reserva < :depois
            group by o.categoria
            """.trimIndent(),
            periodo(inicio, fim),
        ) { rs, _ ->
            LinhaReservas(
                categoria = rs.getString("categoria"),
                total = rs.getLong("total"),
                satisfeitas = rs.getLong("satisfeitas"),
                expiradas = rs.getLong("expiradas"),
                canceladas = rs.getLong("canceladas"),
                emEspera = rs.getLong("em_espera"),
            )
        }

    override fun atrasos(
        inicio: LocalDate,
        fim: LocalDate,
        hoje: LocalDate,
    ): List<LinhaAtrasos> =
        jdbc.query(
            """
            with prazos as (
                select date_trunc('month', m.data_limite_devolucao)::date as mes,
                       coalesce(m.data_devolucao_efetiva::date, cast(:hoje as date)) - m.data_limite_devolucao as dias
                from emprestimo m
                where m.data_limite_devolucao between :inicio and :fim
                  -- Só os que já não podem ser devolvidos a tempo: um prazo que ainda corre não conta.
                  and m.data_limite_devolucao < cast(:hoje as date)
            )
            select mes, count(*) as com_prazo,
                   count(*) filter (where dias > 0) as atrasados,
                   avg(dias) filter (where dias > 0) as dias_medios
            from prazos
            group by mes
            order by mes
            """.trimIndent(),
            periodo(inicio, fim).addValue("hoje", hoje),
        ) { rs, _ ->
            LinhaAtrasos(
                mes = rs.getObject("mes", LocalDate::class.java),
                comPrazo = rs.getLong("com_prazo"),
                atrasados = rs.getLong("atrasados"),
                diasMedios = rs.getBigDecimal("dias_medios")?.toDouble(),
            )
        }
}
