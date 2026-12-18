package pt.isel.bibliogest.catalogo.dados

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import pt.isel.bibliogest.catalogo.dominio.AlteracaoEstadoExemplar
import pt.isel.bibliogest.catalogo.dominio.IRepositorioAlteracaoEstado

internal interface AlteracaoEstadoJpa : JpaRepository<AlteracaoEstadoExemplar, Long> {
    @Query(
        "select a from AlteracaoEstadoExemplar a join fetch a.bibliotecario " +
            "where a.exemplar.id = ?1 order by a.data desc, a.id desc",
    )
    fun listarPorExemplar(idExemplar: Long): List<AlteracaoEstadoExemplar>
}

@Repository
internal class RepositorioAlteracaoEstadoDAO(
    private val jpa: AlteracaoEstadoJpa,
) : IRepositorioAlteracaoEstado {
    override fun listarPorExemplar(idExemplar: Long) = jpa.listarPorExemplar(idExemplar)

    override fun guardar(alteracao: AlteracaoEstadoExemplar): AlteracaoEstadoExemplar = jpa.save(alteracao)
}
