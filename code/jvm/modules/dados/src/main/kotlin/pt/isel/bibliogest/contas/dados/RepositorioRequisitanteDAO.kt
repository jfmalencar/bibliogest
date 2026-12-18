package pt.isel.bibliogest.contas.dados

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import pt.isel.bibliogest.contas.dominio.IRepositorioRequisitante
import pt.isel.bibliogest.contas.dominio.Requisitante

internal interface RequisitanteJpa : JpaRepository<Requisitante, Long> {
    fun findByNumeroLeitor(numeroLeitor: String): Requisitante?

    @Query("select id from requisitante where id = ?1 for update", nativeQuery = true)
    fun bloquear(idRequisitante: Long): Long?
}

@Repository
internal class RepositorioRequisitanteDAO(
    private val jpa: RequisitanteJpa,
) : IRepositorioRequisitante {
    override fun obterPorId(idRequisitante: Long): Requisitante? = jpa.findById(idRequisitante).orElse(null)

    override fun obterPorNumeroLeitor(numeroLeitor: String) = jpa.findByNumeroLeitor(numeroLeitor)

    override fun bloquear(idRequisitante: Long) = jpa.bloquear(idRequisitante) != null
}
