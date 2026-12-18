package pt.isel.bibliogest.emprestimos.dominio

interface IRepositorioEmprestimo {
    /** O empréstimo do exemplar que está ATIVO ou EM_ATRASO, se existir. */
    fun obterEmprestimoAtivo(idExemplar: Long): Emprestimo?

    /** Conta os empréstimos ATIVO ou EM_ATRASO do requisitante. */
    fun contarEmprestimosAtivos(idRequisitante: Long): Int

    fun guardar(emprestimo: Emprestimo): Emprestimo
}
