package pt.isel.bibliogest.contas.dominio

import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated

@Entity
class Requisitante(
    nome: String,
    nomeUtilizador: String,
    email: String,
    palavraPasseHash: String,
    val numeroLeitor: String,
) : Utilizador(nome, nomeUtilizador, email, palavraPasseHash) {
    @Enumerated(EnumType.STRING)
    var estadoConta: EstadoConta = EstadoConta.ATIVA
        protected set

    override val perfil get() = Perfil.REQUISITANTE
}
