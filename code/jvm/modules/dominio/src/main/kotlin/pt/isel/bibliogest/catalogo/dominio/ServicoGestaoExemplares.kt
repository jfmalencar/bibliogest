package pt.isel.bibliogest.catalogo.dominio

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import pt.isel.bibliogest.comum.dominio.Categoria
import pt.isel.bibliogest.comum.dominio.RegraNegocioException
import pt.isel.bibliogest.comum.dominio.TransicaoEstadoInvalidaException
import pt.isel.bibliogest.contas.dominio.IRepositorioContas
import pt.isel.bibliogest.reservas.dominio.ServicoAtribuicaoReserva
import java.time.Clock
import java.time.LocalDateTime

/** UC09, cenário 4a: um exemplar emprestado só muda de estado pela devolução (UC02). */
class ExemplarEmprestadoException :
    RegraNegocioException(
        "EXEMPLAR_EMPRESTADO",
        Categoria.CONFLITO,
        "O exemplar está emprestado: registe primeiro a devolução",
    )

class JustificacaoObrigatoriaException :
    RegraNegocioException(
        "JUSTIFICACAO_OBRIGATORIA",
        Categoria.REGRA_NAO_CUMPRIDA,
        "A alteração de estado precisa de uma justificação",
        listOf("justificacao"),
    )

data class DTOAlteracaoEstado(
    val data: LocalDateTime,
    val estadoAnterior: EstadoOperacional,
    val estadoNovo: EstadoOperacional,
    val justificacao: String,
    val bibliotecario: String,
)

/** UC09, passo 2: a ficha do exemplar, com o histórico e os estados que se podem escolher. */
data class DTOFichaExemplar(
    val idExemplar: Long,
    val idObra: Long,
    val nomeObra: String,
    val localizacaoEstante: String,
    val estadoOperacional: EstadoOperacional,
    val estadoConservacao: EstadoConservacao,
    val estadosPermitidos: List<EstadoOperacional>,
    val historico: List<DTOAlteracaoEstado>,
)

/** UC09 -- Gerir Estado dos Exemplares. */
@Service
class ServicoGestaoExemplares(
    private val exemplares: IRepositorioExemplar,
    private val obras: IRepositorioObra,
    private val alteracoes: IRepositorioAlteracaoEstado,
    private val contas: IRepositorioContas,
    private val atribuicao: ServicoAtribuicaoReserva,
    private val relogio: Clock,
) {
    @Transactional(readOnly = true)
    fun obterFicha(idExemplar: Long): DTOFichaExemplar {
        val exemplar = exemplares.obterPorId(idExemplar) ?: throw ExemplarInexistenteException()
        return ficha(exemplar)
    }

    /**
     * Passos 4 a 6. A obra é bloqueada antes de qualquer alteração, como nas outras operações sobre
     * exemplares (ver ServicoEmprestimo), porque o fim da manutenção pode atribuir o exemplar à fila (5a).
     */
    @Transactional
    fun alterarEstado(
        idBibliotecario: Long,
        idExemplar: Long,
        novoEstado: EstadoOperacional,
        justificacao: String,
    ): DTOFichaExemplar {
        val texto =
            justificacao.trim().takeIf { it.isNotEmpty() && it.length <= 500 }
                ?: throw JustificacaoObrigatoriaException()
        val exemplar = exemplares.obterPorId(idExemplar) ?: throw ExemplarInexistenteException()
        obras.bloquear(exemplar.obra.id)
        val bibliotecario =
            contas.obterBibliotecario(idBibliotecario) ?: error("O utilizador $idBibliotecario não é bibliotecário")

        val anterior = exemplar.estadoOperacional
        if (anterior == EstadoOperacional.EMPRESTADO) throw ExemplarEmprestadoException()
        if (novoEstado !in exemplar.estadosPermitidosNaGestao) {
            throw TransicaoEstadoInvalidaException("Exemplar", anterior, "passar a $novoEstado")
        }

        when (novoEstado) {
            EstadoOperacional.EM_MANUTENCAO -> {
                exemplar.enviarParaManutencao()
            }

            EstadoOperacional.PERDIDO -> {
                exemplar.darComoPerdido()
            }

            EstadoOperacional.DISPONIVEL -> {
                // Cenário 5a: o UC06 decide se fica disponível ou para a reserva seguinte.
                exemplar.terminarManutencao()
                atribuicao.atribuirExemplar(exemplar)
            }

            else -> {
                error("Estado $novoEstado não pode ser escolhido")
            }
        }
        exemplares.guardar(exemplar)
        alteracoes.guardar(
            AlteracaoEstadoExemplar(
                exemplar,
                LocalDateTime.now(relogio),
                anterior,
                exemplar.estadoOperacional,
                texto,
                bibliotecario,
            ),
        )
        return ficha(exemplar)
    }

    private fun ficha(exemplar: Exemplar) =
        DTOFichaExemplar(
            idExemplar = exemplar.id,
            idObra = exemplar.obra.id,
            nomeObra = exemplar.obra.nomeObra,
            localizacaoEstante = exemplar.localizacaoEstante,
            estadoOperacional = exemplar.estadoOperacional,
            estadoConservacao = exemplar.estadoConservacao,
            estadosPermitidos = exemplar.estadosPermitidosNaGestao,
            historico =
                alteracoes.listarPorExemplar(exemplar.id).map {
                    DTOAlteracaoEstado(
                        it.data,
                        it.estadoAnterior,
                        it.estadoNovo,
                        it.justificacao,
                        it.bibliotecario.nome,
                    )
                },
        )
}
