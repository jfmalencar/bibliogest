package pt.isel.bibliogest.emprestimos.dados

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import pt.isel.bibliogest.emprestimos.dominio.Emprestimo
import pt.isel.bibliogest.emprestimos.dominio.EstadoEmprestimo
import pt.isel.bibliogest.emprestimos.dominio.IRepositorioEmprestimo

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
}

@Repository
internal class RepositorioEmprestimoDAO(
    private val jpa: EmprestimoJpa,
) : IRepositorioEmprestimo {
    override fun obterEmprestimoAtivo(idExemplar: Long) = jpa.findByExemplarIdAndEstadoIn(idExemplar, ativos)

    override fun contarEmprestimosAtivos(idRequisitante: Long) =
        jpa.countByRequisitanteIdAndEstadoIn(idRequisitante, ativos).toInt()

    override fun guardar(emprestimo: Emprestimo): Emprestimo = jpa.save(emprestimo)
}
