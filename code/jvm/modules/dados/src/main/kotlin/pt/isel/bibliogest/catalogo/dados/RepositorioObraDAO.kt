package pt.isel.bibliogest.catalogo.dados

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Repository
import pt.isel.bibliogest.catalogo.dominio.CriteriosPesquisa
import pt.isel.bibliogest.catalogo.dominio.DTOObraConsulta
import pt.isel.bibliogest.catalogo.dominio.DTOPagina
import pt.isel.bibliogest.catalogo.dominio.IRepositorioObra
import pt.isel.bibliogest.catalogo.dominio.Livro
import pt.isel.bibliogest.catalogo.dominio.ObraBibliografica
import pt.isel.bibliogest.catalogo.dominio.Revista
import pt.isel.bibliogest.catalogo.dominio.TipoObra
import java.sql.ResultSet

internal interface ObraJpa : JpaRepository<ObraBibliografica, Long> {
    // SQL nativo: com JPQL, o PostgreSQL recusaria o bloqueio por causa das junções às subclasses.
    @Query("select id from obra_bibliografica where id = ?1 for update", nativeQuery = true)
    fun bloquear(idObra: Long): Long?

    @Query("select l from Livro l where l.isbn = ?1")
    fun livrosComIsbn(isbn: String): List<Livro>

    @Query("select r from Revista r where r.issn = ?1 order by r.volume, r.numero")
    fun revistasComIssn(issn: String): List<Revista>

    @Query("select distinct o.categoria from ObraBibliografica o order by o.categoria")
    fun categorias(): List<String>
}

@Repository
internal class RepositorioObraDAO(
    private val jpa: ObraJpa,
    private val jdbc: NamedParameterJdbcTemplate,
) : IRepositorioObra {
    override fun bloquear(idObra: Long) {
        jpa.bloquear(idObra)
    }

    override fun obterPorId(idObra: Long): ObraBibliografica? = jpa.findById(idObra).orElse(null)

    override fun procurarPorCodigo(
        tipo: TipoObra,
        codigo: String,
    ): List<ObraBibliografica> =
        when (tipo) {
            TipoObra.LIVRO -> jpa.livrosComIsbn(codigo)
            TipoObra.REVISTA -> jpa.revistasComIssn(codigo)
        }

    override fun guardar(obra: ObraBibliografica): ObraBibliografica = jpa.save(obra)

    override fun categorias(): List<String> = jpa.categorias()

    /**
     * SQL com JDBC, porque os filtros variam com os critérios. Os valores vão sempre como parâmetros.
     * A existência de exemplares livres é uma subconsulta da mesma instrução (RS05): uma página de 20 obras
     * é uma só consulta, e não 21.
     */
    override fun procurarObras(criterios: CriteriosPesquisa): DTOPagina<DTOObraConsulta> {
        val parametros = MapSqlParameterSource()
        val filtros = mutableListOf<String>()

        val porPalavras =
            criterios.palavras.mapIndexed { i, palavra ->
                parametros.addValue("p$i", "%${escaparLike(palavra)}%")
                "o.texto_pesquisa like normalizar_pesquisa(:p$i)"
            }
        val porCodigo =
            criterios.codigo?.let {
                parametros.addValue("codigo", it)
                "l.isbn = :codigo or r.issn = :codigo"
            }
        val texto = listOfNotNull(porPalavras.takeIf { it.isNotEmpty() }?.joinToString(" and "), porCodigo)
        if (texto.isNotEmpty()) filtros += texto.joinToString(" or ", "(", ")") { "($it)" }

        criterios.categoria?.let {
            parametros.addValue("categoria", it)
            filtros += "o.categoria = :categoria"
        }
        if (criterios.soDisponiveis) filtros += LIVRE

        val onde = if (filtros.isEmpty()) "" else filtros.joinToString(" and ", "where ")
        val total = jdbc.queryForObject("select count(*) $DE $onde", parametros, Long::class.java) ?: 0

        parametros.addValue("limite", criterios.tamanho)
        parametros.addValue("desvio", criterios.pagina.toLong() * criterios.tamanho)
        val itens =
            jdbc.query(
                """
                select o.id, o.nome_obra, o.autor, o.editora, o.ano_publicacao, o.categoria, o.capa,
                       l.isbn, l.edicao, r.issn, r.volume, r.numero, $LIVRE as livre
                $DE $onde
                order by o.nome_obra, r.volume nulls first, r.numero nulls first, o.id
                limit :limite offset :desvio
                """.trimIndent(),
                parametros,
            ) { rs, _ -> rs.paraConsulta() }

        return DTOPagina(itens, criterios.pagina, criterios.tamanho, total)
    }

    private fun ResultSet.paraConsulta(): DTOObraConsulta {
        val isbn = getString("isbn")
        return DTOObraConsulta(
            idObra = getLong("id"),
            tipo = if (isbn != null) TipoObra.LIVRO else TipoObra.REVISTA,
            codigo = isbn ?: getString("issn"),
            nomeObra = getString("nome_obra"),
            autor = getString("autor"),
            editora = getString("editora"),
            anoPublicacao = getInt("ano_publicacao"),
            categoria = getString("categoria"),
            capa = getString("capa"),
            edicao = getString("edicao"),
            volume = getObject("volume") as Int?,
            numero = getObject("numero") as Int?,
            existemExemplaresLivres = getBoolean("livre"),
        )
    }

    /** No PostgreSQL, % e _ são caracteres especiais do like e a barra invertida é o carácter de escape. */
    private fun escaparLike(texto: String) = texto.replace(Regex("""[\\%_]"""), """\\$0""")

    private companion object {
        const val DE =
            "from obra_bibliografica o left join livro l on l.id = o.id left join revista r on r.id = o.id"
        const val LIVRE =
            "exists (select 1 from exemplar e where e.obra_id = o.id and e.estado_operacional = 'DISPONIVEL')"
    }
}
