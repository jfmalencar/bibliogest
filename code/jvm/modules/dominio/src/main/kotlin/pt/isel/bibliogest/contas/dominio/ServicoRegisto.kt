package pt.isel.bibliogest.contas.dominio

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.SecureRandom
import java.time.Clock
import java.time.LocalDateTime
import java.util.Random

/** UC13 -- Emitir Código de Autorização e UC11 -- Registar Conta. */
@Service
class ServicoRegisto(
    private val contas: IRepositorioContas,
    private val codigos: IRepositorioCodigoAutorizacao,
    private val codificador: ICodificadorPalavraPasse,
    private val relogio: Clock,
    /** Gerador criptográfico (RS13): os códigos não podem ser previstos a partir dos anteriores. */
    private val aleatorio: Random = SecureRandom(),
) {
    /** UC13, passos 2 a 4. */
    @Transactional
    fun emitirCodigo(idBibliotecario: Long): DTOCodigoAutorizacao {
        val bibliotecario =
            contas.obterBibliotecario(idBibliotecario) ?: error("O utilizador $idBibliotecario não é bibliotecário")
        val texto = generateSequence { novoCodigo() }.take(TENTATIVAS).firstOrNull { !codigos.existeCodigo(it) }
        checkNotNull(texto) { "Não foi possível gerar um código livre" }
        val agora = LocalDateTime.now(relogio)
        val codigo = codigos.guardar(CodigoAutorizacao(texto, agora, agora.plusDays(VALIDADE_DIAS), bibliotecario))
        return DTOCodigoAutorizacao(formatarCodigo(codigo.codigo), codigo.dataEmissao, codigo.dataValidade)
    }

    /**
     * UC11, passos 4 e 5. Primeiro os dados (4b), depois o código (4c) e só então se o nome de utilizador e o
     * email estão livres (4a): assim, quem não tem um código válido não consegue descobrir que contas existem
     * (RS12).
     */
    @Transactional
    fun registarConta(dados: DTONovaConta): DTOContaCriada {
        val nome = dados.nome.trim()
        val nomeUtilizador = dados.nomeUtilizador.trim()
        val email = dados.email.trim()
        val codigoTexto = normalizarCodigo(dados.codigoAutorizacao)

        val invalidos =
            buildList {
                if (nome.isEmpty() || nome.length > 200) add("nome")
                if (!NOME_UTILIZADOR.matches(nomeUtilizador)) add("nomeUtilizador")
                if (email.length > 254 || !EMAIL.matches(email)) add("email")
                if (dados.palavraPasse.length !in PALAVRA_PASSE) add("palavraPasse")
                if (dados.confirmacaoPalavraPasse != dados.palavraPasse) add("confirmacaoPalavraPasse")
                if (codigoTexto.isEmpty()) add("codigoAutorizacao")
            }
        if (invalidos.isNotEmpty()) throw DadosContaInvalidosException(invalidos)

        val agora = LocalDateTime.now(relogio)
        val codigo = codigos.obterParaUtilizar(codigoTexto) ?: throw CodigoNaoAceiteException()
        codigo.utilizar(agora)

        val emUso =
            buildList {
                if (contas.existeNomeUtilizador(nomeUtilizador)) add("nomeUtilizador")
                if (contas.existeEmail(email)) add("email")
            }
        if (emUso.isNotEmpty()) throw CredenciaisEmUsoException(emUso)

        val requisitante =
            contas.guardar(
                Requisitante(
                    nome = nome,
                    nomeUtilizador = nomeUtilizador,
                    email = email,
                    palavraPasseHash = codificador.codificar(dados.palavraPasse),
                    numeroLeitor = "L%06d".format(contas.proximoNumeroLeitor()),
                    codigoAutorizacao = codigo,
                ),
            )
        codigos.guardar(codigo)
        return DTOContaCriada(
            requisitante.id,
            requisitante.nome,
            requisitante.nomeUtilizador,
            requisitante.numeroLeitor,
        )
    }

    private fun novoCodigo() = String(CharArray(COMPRIMENTO) { ALFABETO[aleatorio.nextInt(ALFABETO.length)] })

    companion object {
        /** Sem 0, O, 1, I e L, que se confundem ao ditar ou ao copiar. */
        const val ALFABETO = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
        const val COMPRIMENTO = 8
        const val VALIDADE_DIAS = 7L
        private const val TENTATIVAS = 5
        val PALAVRA_PASSE = 8..64
        private val NOME_UTILIZADOR = Regex("[A-Za-z0-9._-]{3,50}")
        private val EMAIL = Regex("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")

        /** Aceita o código como o leitor o escrever: com ou sem hífen, espaços e minúsculas. */
        fun normalizarCodigo(texto: String) = texto.replace(Regex("[\\s-]"), "").uppercase()

        fun formatarCodigo(codigo: String) = "${codigo.take(4)}-${codigo.drop(4)}"
    }
}
