package pt.isel.bibliogest.contas.dominio

interface IRepositorioUtilizador {
    /** Procura sem distinguir maiúsculas de minúsculas. */
    fun obterPorNomeUtilizador(nomeUtilizador: String): Utilizador?
}
