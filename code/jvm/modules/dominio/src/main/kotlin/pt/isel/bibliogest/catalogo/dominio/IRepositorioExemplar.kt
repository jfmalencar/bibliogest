package pt.isel.bibliogest.catalogo.dominio

import pt.isel.bibliogest.comum.dominio.Categoria
import pt.isel.bibliogest.comum.dominio.RegraNegocioException

interface IRepositorioExemplar {
    fun obterPorId(idExemplar: Long): Exemplar?

    fun guardar(exemplar: Exemplar): Exemplar

    /** Os exemplares de uma obra, por ordem de registo. */
    fun listarPorObra(idObra: Long): List<Exemplar>

    fun existeExemplarDisponivel(idObra: Long): Boolean
}

interface IRepositorioObra {
    /**
     * Bloqueia a obra até ao fim da transação. Serializa a atribuição de exemplares à fila de espera,
     * para que dois exemplares devolvidos em simultâneo não fiquem para a mesma reserva (RS09).
     */
    fun bloquear(idObra: Long)

    fun obterPorId(idObra: Long): ObraBibliografica?

    /** O livro com esse ISBN, ou os números da revista com esse ISSN, por volume e número. */
    fun procurarPorCodigo(
        tipo: TipoObra,
        codigo: String,
    ): List<ObraBibliografica>

    fun guardar(obra: ObraBibliografica): ObraBibliografica

    /**
     * UC05. Uma página de resultados, com a indicação de exemplares livres obtida na mesma consulta (RS05).
     */
    fun procurarObras(criterios: CriteriosPesquisa): DTOPagina<DTOObraConsulta>

    /** As categorias que têm pelo menos uma obra, por ordem alfabética. */
    fun categorias(): List<String>
}

class ExemplarInexistenteException :
    RegraNegocioException("EXEMPLAR_INEXISTENTE", Categoria.INEXISTENTE, "O exemplar não existe")
