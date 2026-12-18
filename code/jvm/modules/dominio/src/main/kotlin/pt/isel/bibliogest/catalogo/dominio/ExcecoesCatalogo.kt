package pt.isel.bibliogest.catalogo.dominio

import pt.isel.bibliogest.comum.dominio.Categoria
import pt.isel.bibliogest.comum.dominio.RegraNegocioException

class ObraInexistenteException :
    RegraNegocioException("OBRA_INEXISTENTE", Categoria.INEXISTENTE, "A obra não existe")

/** UC04, cenários 4a e 4b: a obra já está no catálogo e só se lhe podem acrescentar exemplares. */
class ObraJaRegistadaException :
    RegraNegocioException("OBRA_JA_REGISTADA", Categoria.CONFLITO, "A obra já está registada no catálogo")

class CodigoInvalidoException(
    tipo: TipoObra,
) : RegraNegocioException(
        "CODIGO_INVALIDO",
        Categoria.REGRA_NAO_CUMPRIDA,
        if (tipo == TipoObra.LIVRO) "O ISBN não é válido" else "O ISSN não é válido",
    )

/** Um dado da obra ou de um exemplar está em falta ou fora dos limites. O [campo] diz qual. */
class DadosObraInvalidosException(
    val campo: String,
) : RegraNegocioException("DADOS_OBRA_INVALIDOS", Categoria.REGRA_NAO_CUMPRIDA, "Dados da obra inválidos: $campo")
