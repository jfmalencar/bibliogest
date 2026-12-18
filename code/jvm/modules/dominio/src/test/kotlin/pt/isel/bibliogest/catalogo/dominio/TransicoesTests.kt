package pt.isel.bibliogest.catalogo.dominio

import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional.DISPONIVEL
import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional.EMPRESTADO
import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional.EM_MANUTENCAO
import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional.PERDIDO
import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional.RESERVADO
import pt.isel.bibliogest.comum.dominio.TransicaoEstadoInvalidaException
import pt.isel.bibliogest.emprestimos.dominio.Emprestimo
import pt.isel.bibliogest.emprestimos.dominio.EstadoEmprestimo
import pt.isel.bibliogest.reservas.dominio.EstadoReserva
import pt.isel.bibliogest.reservas.dominio.Reserva
import pt.isel.bibliogest.testes.agora
import pt.isel.bibliogest.testes.comEstado
import pt.isel.bibliogest.testes.hoje
import pt.isel.bibliogest.testes.novaObra
import pt.isel.bibliogest.testes.novoExemplar
import pt.isel.bibliogest.testes.novoRequisitante
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Transições do modelo de dinâmica (Arquitetura, capítulo 3) usadas pelo UC01, UC02 e UC06. */
class TransicoesTests {
    /** Para cada operação, os estados de origem em que é permitida e o estado que resulta. */
    private val operacoes: List<Triple<String, Set<EstadoOperacional>, (Exemplar) -> Unit>> =
        listOf(
            Triple("emprestar", setOf(DISPONIVEL, RESERVADO), Exemplar::emprestar),
            Triple("receberDanificado", setOf(EMPRESTADO), Exemplar::receberDanificado),
            Triple("reservar", setOf(EMPRESTADO, RESERVADO, EM_MANUTENCAO), Exemplar::reservar),
            Triple("ficarDisponivel", setOf(EMPRESTADO, RESERVADO, EM_MANUTENCAO), Exemplar::ficarDisponivel),
        )

    @Test
    fun `Exemplar so muda de estado pelas transicoes previstas`() {
        for ((nome, permitidos, operacao) in operacoes) {
            for (origem in EstadoOperacional.entries) {
                val exemplar = novoExemplar(estado = origem)
                if (origem in permitidos) {
                    operacao(exemplar)
                } else {
                    assertFailsWith<TransicaoEstadoInvalidaException>("$nome em $origem") { operacao(exemplar) }
                    assertEquals(origem, exemplar.estadoOperacional)
                }
            }
        }
    }

    @Test
    fun `Exemplar perdido nao volta a circular`() {
        for ((_, _, operacao) in operacoes) {
            assertFailsWith<TransicaoEstadoInvalidaException> { operacao(novoExemplar(estado = PERDIDO)) }
        }
    }

    @Test
    fun `Emprestimo concluido nao muda de estado`() {
        val emprestimo = Emprestimo(novoExemplar(), novoRequisitante(), hoje, hoje.plusDays(15))
        emprestimo.concluir(agora)

        assertFailsWith<TransicaoEstadoInvalidaException> { emprestimo.concluir(agora) }
        assertFailsWith<TransicaoEstadoInvalidaException> { emprestimo.registarAtraso() }
        assertEquals(EstadoEmprestimo.CONCLUIDO, emprestimo.estado)
    }

    @Test
    fun `Emprestimo nao aceita data limite anterior ao emprestimo`() {
        assertFailsWith<IllegalArgumentException> {
            Emprestimo(novoExemplar(), novoRequisitante(), hoje, hoje.minusDays(1))
        }
    }

    @Test
    fun `Reserva so recebe exemplares da obra reservada e uma unica vez`() {
        val obra = novaObra()
        val reserva = Reserva(obra, novoRequisitante(), agora).comEstado(EstadoReserva.PENDENTE)

        assertFailsWith<IllegalArgumentException> { reserva.atribuir(novoExemplar(novaObra("Outra")), agora) }
        reserva.atribuir(novoExemplar(obra), agora.plusDays(3))
        assertFailsWith<TransicaoEstadoInvalidaException> { reserva.atribuir(novoExemplar(obra), agora) }
    }

    @Test
    fun `Reserva pendente nao pode ser concluida`() {
        val reserva = Reserva(novaObra(), novoRequisitante(), agora).comEstado(EstadoReserva.PENDENTE)

        assertFailsWith<TransicaoEstadoInvalidaException> { reserva.concluir() }
    }
}
