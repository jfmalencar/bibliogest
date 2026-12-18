package pt.isel.bibliogest.contas.dominio

import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.JoinColumn
import jakarta.persistence.OneToOne

@Entity
class Requisitante(
    nome: String,
    nomeUtilizador: String,
    email: String,
    palavraPasseHash: String,
    val numeroLeitor: String,
    /** O código com que a conta foi criada (UC11); as contas antigas e as de teste não têm. */
    @field:OneToOne(fetch = FetchType.LAZY)
    @field:JoinColumn(name = "codigo_autorizacao_id")
    val codigoAutorizacao: CodigoAutorizacao? = null,
) : Utilizador(nome, nomeUtilizador, email, palavraPasseHash) {
    @Enumerated(EnumType.STRING)
    var estadoConta: EstadoConta = EstadoConta.ATIVA
        protected set

    override val perfil get() = Perfil.REQUISITANTE
}
