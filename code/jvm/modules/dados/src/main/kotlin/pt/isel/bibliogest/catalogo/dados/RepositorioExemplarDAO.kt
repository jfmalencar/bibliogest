package pt.isel.bibliogest.catalogo.dados

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional
import pt.isel.bibliogest.catalogo.dominio.Exemplar
import pt.isel.bibliogest.catalogo.dominio.IRepositorioExemplar

internal interface ExemplarJpa : JpaRepository<Exemplar, Long> {
    fun findByObraIdOrderById(idObra: Long): List<Exemplar>

    fun existsByObraIdAndEstadoOperacional(
        idObra: Long,
        estado: EstadoOperacional,
    ): Boolean
}

@Repository
internal class RepositorioExemplarDAO(
    private val jpa: ExemplarJpa,
) : IRepositorioExemplar {
    override fun obterPorId(idExemplar: Long): Exemplar? = jpa.findById(idExemplar).orElse(null)

    override fun guardar(exemplar: Exemplar): Exemplar = jpa.save(exemplar)

    override fun listarPorObra(idObra: Long) = jpa.findByObraIdOrderById(idObra)

    override fun existeExemplarDisponivel(idObra: Long) =
        jpa.existsByObraIdAndEstadoOperacional(idObra, EstadoOperacional.DISPONIVEL)
}
