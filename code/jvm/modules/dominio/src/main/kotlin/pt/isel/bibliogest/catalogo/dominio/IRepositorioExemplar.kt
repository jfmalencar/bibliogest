package pt.isel.bibliogest.catalogo.dominio

import pt.isel.bibliogest.comum.dominio.Categoria
import pt.isel.bibliogest.comum.dominio.RegraNegocioException

interface IRepositorioExemplar {
    fun obterPorId(idExemplar: Long): Exemplar?

    fun guardar(exemplar: Exemplar): Exemplar
}

interface IRepositorioObra {
    /**
     * Bloqueia a obra até ao fim da transação. Serializa a atribuição de exemplares à fila de espera,
     * para que dois exemplares devolvidos em simultâneo não fiquem para a mesma reserva (RS09).
     */
    fun bloquear(idObra: Long)
}

class ExemplarInexistenteException :
    RegraNegocioException("EXEMPLAR_INEXISTENTE", Categoria.INEXISTENTE, "O exemplar não existe")
