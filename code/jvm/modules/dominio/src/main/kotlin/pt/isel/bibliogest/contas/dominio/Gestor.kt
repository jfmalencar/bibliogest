package pt.isel.bibliogest.contas.dominio

import jakarta.persistence.Entity

@Entity
class Gestor(
    nome: String,
    nomeUtilizador: String,
    email: String,
    palavraPasseHash: String,
    val cargo: String,
) : Utilizador(nome, nomeUtilizador, email, palavraPasseHash) {
    override val perfil get() = Perfil.GESTOR
}
