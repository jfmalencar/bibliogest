package pt.isel.bibliogest.catalogo.dados

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import pt.isel.bibliogest.catalogo.dominio.Exemplar
import pt.isel.bibliogest.catalogo.dominio.IRepositorioExemplar
import pt.isel.bibliogest.catalogo.dominio.IRepositorioObra
import pt.isel.bibliogest.catalogo.dominio.ObraBibliografica

internal interface ExemplarJpa : JpaRepository<Exemplar, Long>

internal interface ObraJpa : JpaRepository<ObraBibliografica, Long> {
    // SQL nativo: com JPQL, o PostgreSQL recusaria o bloqueio por causa das junções às subclasses.
    @Query("select id from obra_bibliografica where id = ?1 for update", nativeQuery = true)
    fun bloquear(idObra: Long): Long?
}

@Repository
internal class RepositorioExemplarDAO(
    private val jpa: ExemplarJpa,
) : IRepositorioExemplar {
    override fun obterPorId(idExemplar: Long): Exemplar? = jpa.findById(idExemplar).orElse(null)

    override fun guardar(exemplar: Exemplar): Exemplar = jpa.save(exemplar)
}

@Repository
internal class RepositorioObraDAO(
    private val jpa: ObraJpa,
) : IRepositorioObra {
    override fun bloquear(idObra: Long) {
        jpa.bloquear(idObra)
    }
}
