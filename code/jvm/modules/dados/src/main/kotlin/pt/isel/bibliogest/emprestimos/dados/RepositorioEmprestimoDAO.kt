package pt.isel.bibliogest.emprestimos.dados

import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import pt.isel.bibliogest.catalogo.dominio.DTOPagina
import pt.isel.bibliogest.emprestimos.dominio.Emprestimo
import pt.isel.bibliogest.emprestimos.dominio.EstadoEmprestimo
import pt.isel.bibliogest.emprestimos.dominio.IRepositorioEmprestimo
import java.time.LocalDate

private val ativos = listOf(EstadoEmprestimo.ATIVO, EstadoEmprestimo.EM_ATRASO)

internal interface EmprestimoJpa : JpaRepository<Emprestimo, Long> {
    fun findByExemplarIdAndEstadoIn(
        idExemplar: Long,
        estados: Collection<EstadoEmprestimo>,
    ): Emprestimo?

    fun countByRequisitanteIdAndEstadoIn(
        idRequisitante: Long,
        estados: Collection<EstadoEmprestimo>,
    ): Long

    @Query(
        "select e from Emprestimo e join fetch e.exemplar x join fetch x.obra " +
            "where e.requisitante.id = :idRequisitante and e.estado in :estados order by e.dataLimiteDevolucao, e.id",
    )
    fun listarAtivos(
        idRequisitante: Long,
        estados: Collection<EstadoEmprestimo> = ativos,
    ): List<Emprestimo>

    @Query(
        value =
            "select e from Emprestimo e join fetch e.exemplar x join fetch x.obra " +
                "where e.requisitante.id = :idRequisitante and e.estado = :estado " +
                "order by e.dataDevolucaoEfetiva desc, e.id desc",
        countQuery =
            "select count(e) from Emprestimo e where e.requisitante.id = :idRequisitante and e.estado = :estado",
    )
    fun historico(
        idRequisitante: Long,
        pagina: Pageable,
        estado: EstadoEmprestimo = EstadoEmprestimo.CONCLUIDO,
    ): Page<Emprestimo>

    @Query("select e.id from Emprestimo e where e.estado = :estado and e.dataLimiteDevolucao < :hoje order by e.id")
    fun idsComPrazoAntesDe(
        hoje: LocalDate,
        estado: EstadoEmprestimo = EstadoEmprestimo.ATIVO,
    ): List<Long>
}

@Repository
internal class RepositorioEmprestimoDAO(
    private val jpa: EmprestimoJpa,
) : IRepositorioEmprestimo {
    override fun obterEmprestimoAtivo(idExemplar: Long) = jpa.findByExemplarIdAndEstadoIn(idExemplar, ativos)

    override fun contarEmprestimosAtivos(idRequisitante: Long) =
        jpa.countByRequisitanteIdAndEstadoIn(idRequisitante, ativos).toInt()

    override fun obterPorId(idEmprestimo: Long): Emprestimo? = jpa.findById(idEmprestimo).orElse(null)

    override fun listarAtivos(idRequisitante: Long) = jpa.listarAtivos(idRequisitante)

    override fun historico(
        idRequisitante: Long,
        pagina: Int,
        tamanho: Int,
    ): DTOPagina<Emprestimo> {
        val resultado = jpa.historico(idRequisitante, PageRequest.of(pagina, tamanho))
        return DTOPagina(resultado.content, pagina, tamanho, resultado.totalElements)
    }

    override fun idsAtivosComPrazoUltrapassado(hoje: LocalDate) = jpa.idsComPrazoAntesDe(hoje)

    override fun guardar(emprestimo: Emprestimo): Emprestimo = jpa.save(emprestimo)
}
