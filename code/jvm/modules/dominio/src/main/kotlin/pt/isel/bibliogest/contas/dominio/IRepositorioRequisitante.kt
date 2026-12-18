package pt.isel.bibliogest.contas.dominio

interface IRepositorioRequisitante {
    fun obterPorId(idRequisitante: Long): Requisitante?

    fun obterPorNumeroLeitor(numeroLeitor: String): Requisitante?

    /**
     * Bloqueia o requisitante até ao fim da transação, para que dois balcões não ultrapassem
     * em simultâneo o limite de empréstimos (RS09). Devolve false se o requisitante não existir.
     */
    fun bloquear(idRequisitante: Long): Boolean
}
