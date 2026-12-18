package pt.isel.bibliogest.catalogo.dominio

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** UC05 -- Consultar Catálogo Público. Só lê: a consulta não altera registos nem estados. */
@Service
@Transactional(readOnly = true)
class ServicoConsulta(
    private val obras: IRepositorioObra,
    private val exemplares: IRepositorioExemplar,
) {
    /** Passos 2 a 4. Sem resultados (cenário 3a), devolve uma página vazia. */
    fun pesquisar(
        texto: String?,
        categoria: String?,
        soDisponiveis: Boolean,
        pagina: Int,
        tamanho: Int,
    ): DTOPagina<DTOObraConsulta> {
        val limpo = texto?.trim().orEmpty()
        val criterios =
            CriteriosPesquisa(
                palavras =
                    limpo
                        .split(Regex("\\s+"))
                        .filter { it.isNotEmpty() }
                        .map { it.take(100) }
                        .take(MAXIMO_PALAVRAS),
                codigo = CodigoObra.candidato(limpo),
                categoria = categoria?.trim()?.takeIf { it.isNotEmpty() },
                soDisponiveis = soDisponiveis,
                pagina = pagina.coerceAtLeast(0),
                tamanho = tamanho.coerceIn(1, TAMANHO_MAXIMO),
            )
        return obras.procurarObras(criterios)
    }

    /** Passos 5 e 6: a ficha da obra, sem os exemplares nem a situação de cada um. */
    fun obterFicha(idObra: Long): DTOObraConsulta {
        val obra = obras.obterPorId(idObra) ?: throw ObraInexistenteException()
        return obra.paraConsulta(exemplares.existeExemplarDisponivel(idObra))
    }

    fun categorias(): List<String> = obras.categorias()

    companion object {
        const val MAXIMO_PALAVRAS = 10
        const val TAMANHO_MAXIMO = 50
    }
}
