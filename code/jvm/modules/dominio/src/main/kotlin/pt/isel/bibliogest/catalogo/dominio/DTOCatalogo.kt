package pt.isel.bibliogest.catalogo.dominio

/** UC04: dados de uma obra nova. Os [exemplares] são as localizações na estante, uma por exemplar. */
data class DTONovaObra(
    val tipo: TipoObra,
    val codigo: String,
    val nomeObra: String,
    val autor: String,
    val editora: String,
    val anoPublicacao: Int,
    val categoria: String,
    val capa: String? = null,
    val edicao: String? = null,
    val volume: Int? = null,
    val numero: Int? = null,
    val exemplares: List<String> = emptyList(),
)

data class DTOExemplar(
    val idExemplar: Long,
    val localizacaoEstante: String,
    val estadoOperacional: EstadoOperacional,
)

/** UC04: uma obra do catálogo vista pelo Bibliotecário, com os exemplares. */
data class DTOObra(
    val idObra: Long,
    val tipo: TipoObra,
    val codigo: String,
    val nomeObra: String,
    val autor: String,
    val editora: String,
    val anoPublicacao: Int,
    val categoria: String,
    val capa: String?,
    val edicao: String?,
    val volume: Int?,
    val numero: Int?,
    val exemplares: List<DTOExemplar>,
)

/** UC04, passo 4: as obras já registadas com o código (o livro, ou os números da revista). */
data class DTOVerificacaoCodigo(
    val tipo: TipoObra,
    val codigo: String,
    val obras: List<DTOObra>,
)

/** UC05: uma obra vista no catálogo público. Diz se há exemplares livres, sem identificar nenhum. */
data class DTOObraConsulta(
    val idObra: Long,
    val tipo: TipoObra,
    val codigo: String,
    val nomeObra: String,
    val autor: String,
    val editora: String,
    val anoPublicacao: Int,
    val categoria: String,
    val capa: String?,
    val edicao: String?,
    val volume: Int?,
    val numero: Int?,
    val existemExemplaresLivres: Boolean,
)

data class DTOPagina<T>(
    val itens: List<T>,
    val pagina: Int,
    val tamanho: Int,
    val total: Long,
)

/**
 * UC05, passo 2. Uma obra corresponde se tiver todas as [palavras] no título, no autor, na editora ou na
 * categoria (sem distinguir acentos nem maiúsculas), ou se o seu código for igual a [codigo].
 */
data class CriteriosPesquisa(
    val palavras: List<String> = emptyList(),
    val codigo: String? = null,
    val categoria: String? = null,
    val soDisponiveis: Boolean = false,
    val pagina: Int = 0,
    val tamanho: Int = 20,
)

internal fun ObraBibliografica.paraDTO(exemplares: List<Exemplar>) =
    DTOObra(
        idObra = id,
        tipo = tipo,
        codigo = codigo,
        nomeObra = nomeObra,
        autor = autor,
        editora = editora,
        anoPublicacao = anoPublicacao,
        categoria = categoria,
        capa = capa,
        edicao = (this as? Livro)?.edicao,
        volume = (this as? Revista)?.volume,
        numero = (this as? Revista)?.numero,
        exemplares = exemplares.map { DTOExemplar(it.id, it.localizacaoEstante, it.estadoOperacional) },
    )

internal fun ObraBibliografica.paraConsulta(existemExemplaresLivres: Boolean) =
    DTOObraConsulta(
        idObra = id,
        tipo = tipo,
        codigo = codigo,
        nomeObra = nomeObra,
        autor = autor,
        editora = editora,
        anoPublicacao = anoPublicacao,
        categoria = categoria,
        capa = capa,
        edicao = (this as? Livro)?.edicao,
        volume = (this as? Revista)?.volume,
        numero = (this as? Revista)?.numero,
        existemExemplaresLivres = existemExemplaresLivres,
    )
