package pt.isel.bibliogest.comum.dominio

/** Prazos e limites definidos pela biblioteca. Os valores vêm da configuração da aplicação. */
data class RegrasBiblioteca(
    val prazoEmprestimoDias: Int,
    val limiteEmprestimos: Int,
    val prazoLevantamentoDias: Int,
) {
    init {
        require(prazoEmprestimoDias > 0) { "O prazo de empréstimo tem de ser positivo" }
        require(limiteEmprestimos > 0) { "O limite de empréstimos tem de ser positivo" }
        require(prazoLevantamentoDias > 0) { "O prazo de levantamento tem de ser positivo" }
    }
}
