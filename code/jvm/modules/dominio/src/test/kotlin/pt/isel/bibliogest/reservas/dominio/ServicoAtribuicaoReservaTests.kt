package pt.isel.bibliogest.reservas.dominio

import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional
import pt.isel.bibliogest.contas.dominio.EstadoConta
import pt.isel.bibliogest.testes.Repositorios
import pt.isel.bibliogest.testes.agora
import pt.isel.bibliogest.testes.comEstado
import pt.isel.bibliogest.testes.novaObra
import pt.isel.bibliogest.testes.novoExemplar
import pt.isel.bibliogest.testes.novoRequisitante
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ServicoAtribuicaoReservaTests {
    private val obra = novaObra()
    private val exemplar = novoExemplar(obra, EstadoOperacional.EMPRESTADO)
    private val repositorios = Repositorios().com(exemplar)
    private val servico = repositorios.servicoAtribuicao()

    private fun reservar(
        nome: String,
        diasAtras: Long,
        estadoConta: EstadoConta = EstadoConta.ATIVA,
        obraReservada: pt.isel.bibliogest.catalogo.dominio.ObraBibliografica = obra,
    ): Reserva {
        val requisitante = novoRequisitante(nome, estadoConta)
        val reserva = Reserva(obraReservada, requisitante, agora.minusDays(diasAtras)).comEstado(EstadoReserva.PENDENTE)
        repositorios.com(requisitante, reserva)
        return reserva
    }

    @Test
    fun `UC06 atribui o exemplar a reserva pendente mais antiga`() {
        val recente = reservar("Rui", diasAtras = 1)
        val antiga = reservar("Ana", diasAtras = 5)

        val resultado = servico.atribuirExemplar(exemplar)

        assertEquals(ResultadoAtribuicao(EstadoOperacional.RESERVADO, antiga.id), resultado)
        assertEquals(EstadoReserva.AGUARDANDO_LEVANTAMENTO, antiga.estado)
        assertEquals(exemplar, antiga.exemplar)
        assertEquals(EstadoReserva.PENDENTE, recente.estado)
        assertEquals(EstadoOperacional.RESERVADO, exemplar.estadoOperacional)
    }

    @Test
    fun `UC06 define a data limite de levantamento`() {
        val reserva = reservar("Ana", diasAtras = 2)

        servico.atribuirExemplar(exemplar)

        assertEquals(agora.plusDays(3), reserva.dataLimiteLevantamento)
    }

    @Test
    fun `UC06 bloqueia a obra antes de ler a fila de espera`() {
        reservar("Ana", diasAtras = 2)

        servico.atribuirExemplar(exemplar)

        assertEquals(listOf("bloquear obra ${obra.id}", "ler fila da obra ${obra.id}"), repositorios.registo.take(2))
    }

    @Test
    fun `UC06 2a sem reservas o exemplar fica disponivel`() {
        val resultado = servico.atribuirExemplar(exemplar)

        assertEquals(ResultadoAtribuicao(EstadoOperacional.DISPONIVEL, null), resultado)
        assertEquals(EstadoOperacional.DISPONIVEL, exemplar.estadoOperacional)
    }

    @Test
    fun `UC06 2a as reservas de contas suspensas nao sao elegiveis`() {
        val suspensa = reservar("Simão", diasAtras = 9, estadoConta = EstadoConta.SUSPENSA)

        assertEquals(EstadoOperacional.DISPONIVEL, servico.atribuirExemplar(exemplar).estadoExemplar)
        assertEquals(EstadoReserva.PENDENTE, suspensa.estado)
    }

    @Test
    fun `UC06 salta a conta suspensa e atribui a seguinte`() {
        reservar("Simão", diasAtras = 9, estadoConta = EstadoConta.SUSPENSA)
        val seguinte = reservar("Ana", diasAtras = 2)

        assertEquals(seguinte.id, servico.atribuirExemplar(exemplar).idReserva)
    }

    @Test
    fun `UC06 ignora reservas de outras obras e reservas ja atendidas`() {
        val outraObra = reservar("Rui", diasAtras = 9, obraReservada = novaObra("Memorial do Convento"))
        val cancelada = reservar("Ana", diasAtras = 8).comEstado(EstadoReserva.CANCELADA)

        assertEquals(EstadoOperacional.DISPONIVEL, servico.atribuirExemplar(exemplar).estadoExemplar)
        assertNull(outraObra.exemplar)
        assertEquals(EstadoReserva.CANCELADA, cancelada.estado)
    }
}
