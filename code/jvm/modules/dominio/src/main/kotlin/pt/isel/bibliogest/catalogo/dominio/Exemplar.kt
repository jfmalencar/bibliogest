package pt.isel.bibliogest.catalogo.dominio

import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.ManyToOne
import jakarta.persistence.Version
import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional.DISPONIVEL
import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional.EMPRESTADO
import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional.EM_MANUTENCAO
import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional.PERDIDO
import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional.RESERVADO
import pt.isel.bibliogest.comum.dominio.exigirEstado

/**
 * Exemplar físico de uma obra. Os métodos são as transições do diagrama de estados do Exemplar
 * (Arquitetura, tabela 3.1): qualquer outra alteração é recusada.
 */
@Entity
class Exemplar(
    @field:ManyToOne(optional = false)
    val obra: ObraBibliografica,
    val localizacaoEstante: String,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

    @Enumerated(EnumType.STRING)
    var estadoOperacional: EstadoOperacional = DISPONIVEL
        protected set

    @Enumerated(EnumType.STRING)
    var estadoConservacao: EstadoConservacao = EstadoConservacao.BOM_ESTADO
        protected set

    /** Bloqueio otimista: duas operações em simultâneo sobre o mesmo exemplar não podem ambas ter sucesso. */
    @Version
    val versao: Long = 0

    /** UC01. Quem garante que um exemplar reservado vai para o titular da reserva é o serviço. */
    fun emprestar() {
        exigir("emprestar", DISPONIVEL, RESERVADO)
        estadoOperacional = EMPRESTADO
    }

    /** UC02, cenário 4a. */
    fun receberDanificado() {
        exigir("receber danificado", EMPRESTADO)
        estadoConservacao = EstadoConservacao.DANIFICADO
        estadoOperacional = EM_MANUTENCAO
    }

    /** UC06: o exemplar livre fica para a reserva seguinte. */
    fun reservar() {
        exigir("reservar", EMPRESTADO, RESERVADO, EM_MANUTENCAO)
        estadoOperacional = RESERVADO
    }

    /** UC06, cenário 2a: não há reservas elegíveis. */
    fun ficarDisponivel() {
        exigir("ficar disponível", EMPRESTADO, RESERVADO, EM_MANUTENCAO)
        estadoOperacional = DISPONIVEL
    }

    /** UC09. */
    fun enviarParaManutencao() {
        exigir("enviar para manutenção", DISPONIVEL)
        estadoOperacional = EM_MANUTENCAO
    }

    /** UC09. Um exemplar emprestado regressa sempre pela devolução (UC09, cenário 4a). */
    fun darComoPerdido() {
        exigir("dar como perdido", DISPONIVEL, EM_MANUTENCAO)
        estadoOperacional = PERDIDO
    }

    /**
     * UC09, cenário 5a: a manutenção terminou e o exemplar está reparado. Fica ainda em manutenção até o
     * UC06 decidir se vai para uma reserva ou fica disponível.
     */
    fun terminarManutencao() {
        exigir("terminar a manutenção", EM_MANUTENCAO)
        estadoConservacao = EstadoConservacao.BOM_ESTADO
    }

    /** Os estados que o Bibliotecário pode escolher no UC09, a partir do estado atual. */
    val estadosPermitidosNaGestao: List<EstadoOperacional>
        get() =
            when (estadoOperacional) {
                DISPONIVEL -> listOf(EM_MANUTENCAO, PERDIDO)
                EM_MANUTENCAO -> listOf(DISPONIVEL, PERDIDO)
                else -> emptyList()
            }

    private fun exigir(
        operacao: String,
        vararg permitidos: EstadoOperacional,
    ) = exigirEstado("Exemplar", estadoOperacional, operacao, *permitidos)
}
