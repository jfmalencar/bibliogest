package pt.isel.bibliogest.emprestimos.dominio

import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.ManyToOne
import jakarta.persistence.Version
import pt.isel.bibliogest.catalogo.dominio.Exemplar
import pt.isel.bibliogest.comum.dominio.exigirEstado
import pt.isel.bibliogest.contas.dominio.Requisitante
import pt.isel.bibliogest.emprestimos.dominio.EstadoEmprestimo.ATIVO
import pt.isel.bibliogest.emprestimos.dominio.EstadoEmprestimo.CONCLUIDO
import pt.isel.bibliogest.emprestimos.dominio.EstadoEmprestimo.EM_ATRASO
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

enum class EstadoEmprestimo {
    ATIVO,
    EM_ATRASO,
    CONCLUIDO,
}

/** Os métodos são as transições do diagrama de estados do Empréstimo (Arquitetura, tabela 3.2). */
@Entity
class Emprestimo(
    @field:ManyToOne(optional = false)
    val exemplar: Exemplar,
    @field:ManyToOne(optional = false)
    val requisitante: Requisitante,
    val dataEmprestimo: LocalDate,
    val dataLimiteDevolucao: LocalDate,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

    @Enumerated(EnumType.STRING)
    var estado: EstadoEmprestimo = ATIVO
        protected set

    var dataDevolucaoEfetiva: LocalDateTime? = null
        protected set

    /** A verificação de prazos e uma devolução em simultâneo não podem ambas gravar o empréstimo. */
    @Version
    val versao: Long = 0

    init {
        require(!dataLimiteDevolucao.isBefore(dataEmprestimo)) { "A data limite é anterior ao empréstimo" }
    }

    /** Evento temporal do modelo de dinâmica; também usado no UC02, cenário 3a. */
    fun registarAtraso() {
        exigirEstado("Empréstimo", estado, "registar atraso", ATIVO, EM_ATRASO)
        estado = EM_ATRASO
    }

    /** UC02, passo 4. */
    fun concluir(dataHora: LocalDateTime) {
        exigirEstado("Empréstimo", estado, "concluir", ATIVO, EM_ATRASO)
        dataDevolucaoEfetiva = dataHora
        estado = CONCLUIDO
    }

    fun estaAtrasadoEm(dia: LocalDate) = dia.isAfter(dataLimiteDevolucao)

    /** Dias entre a data limite e a devolução, ou zero se foi devolvido a tempo. */
    fun diasAtraso(): Long {
        val devolucao = dataDevolucaoEfetiva?.toLocalDate() ?: return 0
        return ChronoUnit.DAYS.between(dataLimiteDevolucao, devolucao).coerceAtLeast(0)
    }
}
