package pt.isel.bibliogest.reservas.dominio

import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional
import pt.isel.bibliogest.catalogo.dominio.ObraInexistenteException
import pt.isel.bibliogest.comum.dominio.TransicaoEstadoInvalidaException
import pt.isel.bibliogest.contas.dominio.ContaInativaException
import pt.isel.bibliogest.contas.dominio.EstadoConta
import pt.isel.bibliogest.testes.Repositorios
import pt.isel.bibliogest.testes.agora
import pt.isel.bibliogest.testes.comEstado
import pt.isel.bibliogest.testes.novaObra
import pt.isel.bibliogest.testes.novoExemplar
import pt.isel.bibliogest.testes.novoRequisitante
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ServicoReservaTests {
    private val obra = novaObra("Memorial do Convento")
    private val emprestado = novoExemplar(obra, EstadoOperacional.EMPRESTADO)
    private val ana = novoRequisitante("Ana")
    private val repositorios = Repositorios().com(obra, emprestado, ana)
    private val servico = repositorios.servicoReserva()

    private fun pendente(
        nome: String,
        diasAtras: Long,
        estadoConta: EstadoConta = EstadoConta.ATIVA,
    ): Reserva {
        val requisitante = novoRequisitante(nome, estadoConta)
        val reserva = Reserva(obra, requisitante, agora.minusDays(diasAtras)).comEstado(EstadoReserva.PENDENTE)
        repositorios.com(requisitante, reserva)
        return reserva
    }

    @Test
    fun `UC03 coloca a reserva no fim da fila e indica a posicao`() {
        pendente("Rui", diasAtras = 3)
        pendente("Eva", diasAtras = 1)

        val confirmacao = servico.reservarObra(ana.id, obra.id)

        assertEquals(3, confirmacao.posicaoFila)
        assertEquals("Memorial do Convento", confirmacao.nomeObra)
        val reserva = repositorios.reservasGuardadas.single { it.id == confirmacao.idReserva }
        assertEquals(EstadoReserva.PENDENTE, reserva.estado)
        assertEquals(agora, reserva.dataReserva)
        assertNull(reserva.exemplar)
    }

    @Test
    fun `UC03 a posicao ignora as reservas de contas suspensas, como o UC06`() {
        pendente("Sara", diasAtras = 3, estadoConta = EstadoConta.SUSPENSA)

        assertEquals(1, servico.reservarObra(ana.id, obra.id).posicaoFila)
    }

    @Test
    fun `UC03 bloqueia a obra antes de verificar a disponibilidade (RS09)`() {
        servico.reservarObra(ana.id, obra.id)

        assertEquals("bloquear obra ${obra.id}", repositorios.registo.first())
    }

    @Test
    fun `UC03 2a com um exemplar disponivel a reserva e recusada`() {
        repositorios.com(novoExemplar(obra, EstadoOperacional.DISPONIVEL))

        assertFailsWith<ObraDisponivelException> { servico.reservarObra(ana.id, obra.id) }
        assertTrue(repositorios.reservasGuardadas.isEmpty())
    }

    @Test
    fun `UC03 um exemplar reservado para outra pessoa nao impede a reserva`() {
        repositorios.com(novoExemplar(obra, EstadoOperacional.RESERVADO))

        assertEquals(1, servico.reservarObra(ana.id, obra.id).posicaoFila)
    }

    @Test
    fun `UC03 3a reserva repetida ou conta suspensa`() {
        servico.reservarObra(ana.id, obra.id)
        assertFailsWith<ReservaDuplicadaException> { servico.reservarObra(ana.id, obra.id) }

        val suspenso = novoRequisitante("Simão", EstadoConta.SUSPENSA)
        repositorios.com(suspenso)
        assertFailsWith<ContaInativaException> { servico.reservarObra(suspenso.id, obra.id) }
        assertEquals(1, repositorios.reservasGuardadas.size)
    }

    @Test
    fun `UC03 obra inexistente`() {
        assertFailsWith<ObraInexistenteException> { servico.reservarObra(ana.id, 9999) }
    }

    @Test
    fun `UC07 cancela uma reserva pendente e a fila mantem a ordem`() {
        val primeira = pendente("Rui", diasAtras = 3)
        val segunda = pendente("Eva", diasAtras = 1)

        servico.cancelarReserva(primeira.requisitante.id, primeira.id)

        assertEquals(EstadoReserva.CANCELADA, primeira.estado)
        assertEquals(1, servico.listarReservasAtivas(segunda.requisitante.id).single().posicaoFila)
        assertEquals(EstadoOperacional.EMPRESTADO, emprestado.estadoOperacional)
    }

    @Test
    fun `UC07 5a o exemplar da reserva cancelada passa a reserva seguinte`() {
        val aguardando = pendente("Rui", diasAtras = 5)
        val seguinte = pendente("Eva", diasAtras = 2)
        val exemplar = novoExemplar(obra, EstadoOperacional.RESERVADO)
        repositorios.com(exemplar)
        aguardando.atribuir(exemplar, agora.plusDays(1))

        servico.cancelarReserva(aguardando.requisitante.id, aguardando.id)

        assertEquals(EstadoReserva.CANCELADA, aguardando.estado)
        assertEquals(EstadoReserva.AGUARDANDO_LEVANTAMENTO, seguinte.estado)
        assertEquals(exemplar, seguinte.exemplar)
        assertEquals(EstadoOperacional.RESERVADO, exemplar.estadoOperacional)
    }

    @Test
    fun `UC07 5a sem mais reservas o exemplar fica disponivel`() {
        val aguardando = pendente("Rui", diasAtras = 5)
        val exemplar = novoExemplar(obra, EstadoOperacional.RESERVADO)
        repositorios.com(exemplar)
        aguardando.atribuir(exemplar, agora.plusDays(1))

        servico.cancelarReserva(aguardando.requisitante.id, aguardando.id)

        assertEquals(EstadoOperacional.DISPONIVEL, exemplar.estadoOperacional)
    }

    @Test
    fun `UC07 so o titular cancela, e so reservas ativas`() {
        val reserva = pendente("Rui", diasAtras = 1)

        assertFailsWith<ReservaInexistenteException> { servico.cancelarReserva(ana.id, reserva.id) }
        assertEquals(EstadoReserva.PENDENTE, reserva.estado)

        servico.cancelarReserva(reserva.requisitante.id, reserva.id)
        assertFailsWith<TransicaoEstadoInvalidaException> {
            servico.cancelarReserva(reserva.requisitante.id, reserva.id)
        }
    }

    @Test
    fun `lista as reservas ativas do requisitante com a posicao ou o prazo`() {
        val outraObra = novaObra("Mensagem")
        val exemplar = novoExemplar(outraObra, EstadoOperacional.RESERVADO)
        repositorios.com(outraObra, exemplar)
        val aguardando = Reserva(outraObra, ana, agora.minusDays(4)).comEstado(EstadoReserva.PENDENTE)
        repositorios.com(aguardando)
        aguardando.atribuir(exemplar, agora.plusDays(2))
        pendente("Rui", diasAtras = 3)
        servico.reservarObra(ana.id, obra.id)

        val lista = servico.listarReservasAtivas(ana.id)

        assertEquals(listOf("Mensagem", "Memorial do Convento"), lista.map { it.nomeObra })
        assertEquals(agora.plusDays(2), lista[0].dataLimiteLevantamento)
        assertNull(lista[0].posicaoFila)
        assertEquals(2, lista[1].posicaoFila)
    }
}
