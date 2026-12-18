package pt.isel.bibliogest.emprestimos.dados

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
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

    override fun idsAtivosComPrazoUltrapassado(hoje: LocalDate) = jpa.idsComPrazoAntesDe(hoje)

    override fun guardar(emprestimo: Emprestimo): Emprestimo = jpa.save(emprestimo)
}
