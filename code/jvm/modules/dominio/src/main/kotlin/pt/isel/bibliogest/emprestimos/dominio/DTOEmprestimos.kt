package pt.isel.bibliogest.emprestimos.dominio

import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional
import java.time.LocalDate

/** UC01, passo 3: o requisitante pode levar exemplares. */
data class DTORequisitante(
    val idRequisitante: Long,
    val nome: String,
    val numeroLeitor: String,
    val emprestimosAtivos: Int,
    val limiteEmprestimos: Int,
)

data class DTOConfirmacaoEmprestimo(
    val idEmprestimo: Long,
    val idExemplar: Long,
    val nomeObra: String,
    val nomeRequisitante: String,
    val dataLimiteDevolucao: LocalDate,
)

data class DTOConfirmacaoDevolucao(
    val idEmprestimo: Long,
    val idExemplar: Long,
    val nomeObra: String,
    val atraso: Boolean,
    val diasAtraso: Long,
    /** RESERVADO: colocar o exemplar no local das reservas (UC06, passo 7). */
    val destinoExemplar: EstadoOperacional,
)
