package pt.isel.bibliogest.catalogo.dominio

import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Inheritance
import jakarta.persistence.InheritanceType

/** Regra de negócio 7: todas as obras são um [Livro] ou uma [Revista]. */
@Entity
@Inheritance(strategy = InheritanceType.JOINED)
abstract class ObraBibliografica(
    val nomeObra: String,
    val autor: String,
    val editora: String,
    val anoPublicacao: Int,
    val categoria: String,
    val capa: String? = null,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

    abstract val tipo: TipoObra

    /** ISBN dos livros ou ISSN das revistas, sem hífenes. */
    abstract val codigo: String
}

@Entity
class Livro(
    nomeObra: String,
    autor: String,
    editora: String,
    anoPublicacao: Int,
    categoria: String,
    val isbn: String,
    val edicao: String? = null,
    capa: String? = null,
) : ObraBibliografica(nomeObra, autor, editora, anoPublicacao, categoria, capa) {
    override val tipo get() = TipoObra.LIVRO
    override val codigo get() = isbn
}

/** Cada número de uma revista é uma obra; os números da mesma revista partilham o ISSN. */
@Entity
class Revista(
    nomeObra: String,
    autor: String,
    editora: String,
    anoPublicacao: Int,
    categoria: String,
    val issn: String,
    val volume: Int,
    val numero: Int,
    capa: String? = null,
) : ObraBibliografica(nomeObra, autor, editora, anoPublicacao, categoria, capa) {
    override val tipo get() = TipoObra.REVISTA
    override val codigo get() = issn
}

enum class TipoObra { LIVRO, REVISTA }
