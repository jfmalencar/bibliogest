package pt.isel.bibliogest.contas.dominio

import java.time.LocalDateTime

/** UC13, passo 4: o código, já com o hífen, e a validade. */
data class DTOCodigoAutorizacao(
    val codigo: String,
    val dataEmissao: LocalDateTime,
    val dataValidade: LocalDateTime,
)

/** UC11, passo 3. */
data class DTONovaConta(
    val nome: String = "",
    val nomeUtilizador: String = "",
    val email: String = "",
    val palavraPasse: String = "",
    val confirmacaoPalavraPasse: String = "",
    val codigoAutorizacao: String = "",
)

/** UC11, passo 6. */
data class DTOContaCriada(
    val idUtilizador: Long,
    val nome: String,
    val nomeUtilizador: String,
    val numeroLeitor: String,
)
