package pt.isel.bibliogest.catalogo.dominio

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.net.URI
import java.time.Clock
import java.time.LocalDate

/** UC04 -- Catalogar Obra Bibliográfica. */
@Service
class ServicoCatalogacao(
    private val obras: IRepositorioObra,
    private val exemplares: IRepositorioExemplar,
    private val relogio: Clock,
) {
    /** Passo 4: diz se a obra já existe (cenários 4a e 4b). */
    @Transactional(readOnly = true)
    fun verificarCodigo(
        tipo: TipoObra,
        codigo: String,
    ): DTOVerificacaoCodigo {
        val normalizado = CodigoObra.normalizar(tipo, codigo)
        val registadas = obras.procurarPorCodigo(tipo, normalizado)
        return DTOVerificacaoCodigo(tipo, normalizado, registadas.map { it.paraDTO(exemplares.listarPorObra(it.id)) })
    }

    /**
     * Passos 5 a 8: regista a obra e os exemplares numa só transação. Se outro pedido registar a mesma obra
     * ao mesmo tempo, o índice único da base de dados recusa o segundo (RS09).
     */
    @Transactional
    fun catalogarObra(dados: DTONovaObra): DTOObra {
        val codigo = CodigoObra.normalizar(dados.tipo, dados.codigo)
        val localizacoes = validarLocalizacoes(dados.exemplares)
        val registadas = obras.procurarPorCodigo(dados.tipo, codigo)
        val obra =
            when (dados.tipo) {
                TipoObra.LIVRO -> {
                    if (registadas.isNotEmpty()) throw ObraJaRegistadaException()
                    Livro(
                        nomeObra = texto(dados.nomeObra, "nomeObra", 500),
                        autor = texto(dados.autor, "autor", 300),
                        editora = texto(dados.editora, "editora", 200),
                        anoPublicacao = ano(dados.anoPublicacao),
                        categoria = texto(dados.categoria, "categoria", 100),
                        isbn = codigo,
                        edicao = opcional(dados.edicao, "edicao", 50),
                        capa = capa(dados.capa),
                    )
                }

                TipoObra.REVISTA -> {
                    val volume = positivo(dados.volume, "volume")
                    val numero = positivo(dados.numero, "numero")
                    if (registadas.any { it is Revista && it.volume == volume && it.numero == numero }) {
                        throw ObraJaRegistadaException()
                    }
                    Revista(
                        nomeObra = texto(dados.nomeObra, "nomeObra", 500),
                        autor = texto(dados.autor, "autor", 300),
                        editora = texto(dados.editora, "editora", 200),
                        anoPublicacao = ano(dados.anoPublicacao),
                        categoria = texto(dados.categoria, "categoria", 100),
                        issn = codigo,
                        volume = volume,
                        numero = numero,
                        capa = capa(dados.capa),
                    )
                }
            }
        val guardada = obras.guardar(obra)
        val novos = localizacoes.map { exemplares.guardar(Exemplar(guardada, it)) }
        return guardada.paraDTO(novos)
    }

    /** Cenários 4a e 4b: novos exemplares de uma obra já registada. */
    @Transactional
    fun adicionarExemplares(
        idObra: Long,
        localizacoesEstante: List<String>,
    ): DTOObra {
        val localizacoes = validarLocalizacoes(localizacoesEstante)
        val obra = obras.obterPorId(idObra) ?: throw ObraInexistenteException()
        localizacoes.forEach { exemplares.guardar(Exemplar(obra, it)) }
        return obra.paraDTO(exemplares.listarPorObra(idObra))
    }

    private fun validarLocalizacoes(localizacoes: List<String>): List<String> {
        if (localizacoes.isEmpty() || localizacoes.size > MAXIMO_EXEMPLARES) {
            throw DadosObraInvalidosException("exemplares")
        }
        return localizacoes.map { texto(it, "localizacaoEstante", 100) }
    }

    private fun texto(
        valor: String,
        campo: String,
        maximo: Int,
    ) = valor.trim().takeIf { it.isNotEmpty() && it.length <= maximo } ?: throw DadosObraInvalidosException(campo)

    private fun opcional(
        valor: String?,
        campo: String,
        maximo: Int,
    ) = valor?.trim()?.takeIf { it.isNotEmpty() }?.let { texto(it, campo, maximo) }

    private fun positivo(
        valor: Int?,
        campo: String,
    ) = valor?.takeIf { it in 1..99_999 } ?: throw DadosObraInvalidosException(campo)

    /** Desde a imprensa de Gutenberg até ao ano seguinte, para as obras anunciadas. */
    private fun ano(valor: Int) =
        valor.takeIf { it in 1450..LocalDate.now(relogio).year + 1 }
            ?: throw DadosObraInvalidosException("anoPublicacao")

    /** A capa é o endereço de uma imagem (o servidor não guarda ficheiros). Sem capa, a vista usa uma imagem por omissão. */
    private fun capa(valor: String?): String? {
        val endereco = valor?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val uri = runCatching { URI(endereco) }.getOrNull()
        val valida = endereco.length <= 1000 && uri?.scheme in setOf("http", "https") && !uri?.host.isNullOrEmpty()
        return endereco.takeIf { valida } ?: throw DadosObraInvalidosException("capa")
    }

    companion object {
        const val MAXIMO_EXEMPLARES = 50
    }
}
