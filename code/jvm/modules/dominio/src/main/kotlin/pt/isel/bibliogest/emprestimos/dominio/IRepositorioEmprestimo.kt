package pt.isel.bibliogest.emprestimos.dominio

import java.time.LocalDate

interface IRepositorioEmprestimo {
    fun obterPorId(idEmprestimo: Long): Emprestimo?

    /** Verificação de prazos: os empréstimos ATIVO cuja data limite é anterior a [hoje]. */
    fun idsAtivosComPrazoUltrapassado(hoje: LocalDate): List<Long>

    /** O empréstimo do exemplar que está ATIVO ou EM_ATRASO, se existir. */
    fun obterEmprestimoAtivo(idExemplar: Long): Emprestimo?

    /** Conta os empréstimos ATIVO ou EM_ATRASO do requisitante. */
    fun contarEmprestimosAtivos(idRequisitante: Long): Int

    fun guardar(emprestimo: Emprestimo): Emprestimo
}
