package pt.isel.bibliogest.contas.dominio

import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.ManyToOne
import java.time.LocalDateTime

enum class EstadoCodigo { VALIDO, UTILIZADO, EXPIRADO }

/**
 * Código que um bibliotecário entrega ao balcão para a pessoa criar a conta de requisitante (UC13). Serve
 * para um só registo e só durante a validade (RS13).
 */
@Entity
class CodigoAutorizacao(
    /** 8 caracteres, guardado sem o hífen com que é mostrado. */
    val codigo: String,
    val dataEmissao: LocalDateTime,
    val dataValidade: LocalDateTime,
    @field:ManyToOne(fetch = FetchType.LAZY)
    val bibliotecario: Bibliotecario,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

    @Enumerated(EnumType.STRING)
    var estado: EstadoCodigo = EstadoCodigo.VALIDO
        protected set

    /**
     * O estado no instante dado. Nenhuma tarefa passa os códigos a EXPIRADO: um código VALIDO cuja validade
     * terminou já é tratado como expirado sempre que é lido.
     */
    fun estadoEm(agora: LocalDateTime) =
        if (estado == EstadoCodigo.VALIDO && agora.isAfter(dataValidade)) EstadoCodigo.EXPIRADO else estado

    /** UC11, passo 5. Recusa um código já utilizado ou expirado (cenário 4c). */
    fun utilizar(agora: LocalDateTime) {
        if (estadoEm(agora) != EstadoCodigo.VALIDO) throw CodigoNaoAceiteException()
        estado = EstadoCodigo.UTILIZADO
    }
}
