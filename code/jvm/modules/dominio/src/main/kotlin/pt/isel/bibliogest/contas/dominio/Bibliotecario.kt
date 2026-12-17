package pt.isel.bibliogest.contas.dominio

import jakarta.persistence.Entity

@Entity
class Bibliotecario(
    nome: String,
    nomeUtilizador: String,
    email: String,
    palavraPasseHash: String,
    val numeroFuncionario: String,
) : Utilizador(nome, nomeUtilizador, email, palavraPasseHash) {
    override val perfil get() = Perfil.BIBLIOTECARIO
}
