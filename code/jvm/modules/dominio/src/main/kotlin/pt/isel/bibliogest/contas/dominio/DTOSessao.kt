package pt.isel.bibliogest.contas.dominio

/** Dados do utilizador autenticado que o frontend precisa de conhecer. */
data class DTOSessao(
    val idUtilizador: Long,
    val nome: String,
    val nomeUtilizador: String,
    val perfil: Perfil,
)
