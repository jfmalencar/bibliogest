package pt.isel.bibliogest.emprestimos.dominio

import pt.isel.bibliogest.catalogo.dominio.DTOPagina
import java.time.LocalDate

interface IRepositorioEmprestimo {
    fun obterPorId(idEmprestimo: Long): Emprestimo?

    /** UC08: os empréstimos ATIVO e EM_ATRASO do requisitante, pela data limite de devolução. */
    fun listarAtivos(idRequisitante: Long): List<Emprestimo>

    /** UC08, passo 5: os empréstimos concluídos, dos devolvidos mais recentemente para os mais antigos. */
    fun historico(
        idRequisitante: Long,
        pagina: Int,
        tamanho: Int,
    ): DTOPagina<Emprestimo>

    /** Verificação de prazos: os empréstimos ATIVO cuja data limite é anterior a [hoje]. */
    fun idsAtivosComPrazoUltrapassado(hoje: LocalDate): List<Long>

    /** O empréstimo do exemplar que está ATIVO ou EM_ATRASO, se existir. */
    fun obterEmprestimoAtivo(idExemplar: Long): Emprestimo?

    /** Conta os empréstimos ATIVO ou EM_ATRASO do requisitante. */
    fun contarEmprestimosAtivos(idRequisitante: Long): Int

    fun guardar(emprestimo: Emprestimo): Emprestimo
}
