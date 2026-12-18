package pt.isel.bibliogest.contas

import pt.isel.bibliogest.contas.dominio.Bibliotecario
import pt.isel.bibliogest.contas.dominio.CodigoAutorizacao
import pt.isel.bibliogest.contas.dominio.CodigoNaoAceiteException
import pt.isel.bibliogest.contas.dominio.CredenciaisEmUsoException
import pt.isel.bibliogest.contas.dominio.DTONovaConta
import pt.isel.bibliogest.contas.dominio.DadosContaInvalidosException
import pt.isel.bibliogest.contas.dominio.EstadoCodigo
import pt.isel.bibliogest.contas.dominio.EstadoConta
import pt.isel.bibliogest.contas.dominio.IRepositorioCodigoAutorizacao
import pt.isel.bibliogest.contas.dominio.IRepositorioContas
import pt.isel.bibliogest.contas.dominio.Requisitante
import pt.isel.bibliogest.contas.dominio.ServicoRegisto
import pt.isel.bibliogest.testes.agora
import pt.isel.bibliogest.testes.comId
import pt.isel.bibliogest.testes.relogioFixo
import java.time.Clock
import java.time.Duration
import kotlin.random.Random
import kotlin.random.asJavaRandom
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ServicoRegistoTests {
    private val bento = Bibliotecario("Bento", "bibliotecario", "bento@exemplo.pt", "x", "F001").comId()
    private val codigos = CodigosEmMemoria()
    private val contas = ContasEmMemoria(bento)
    private var relogio: Clock = relogioFixo
    private val aleatorio = Random(7).asJavaRandom()

    // Lido de novo em cada uso, para os testes da validade poderem avançar o relógio.
    private val servico get() = ServicoRegisto(contas, codigos, { "hash:$it" }, relogio, aleatorio)

    private fun pedido(
        codigo: String,
        nomeUtilizador: String = "maria",
        email: String = "maria@exemplo.pt",
    ) = DTONovaConta("Maria Leitora", nomeUtilizador, email, "biblioteca1", "biblioteca1", codigo)

    @Test
    fun `UC13 emite um codigo de 8 caracteres sem ambiguos, valido durante sete dias`() {
        val emitido = servico.emitirCodigo(bento.id)

        assertTrue(Regex("[A-HJKMNP-Z2-9]{4}-[A-HJKMNP-Z2-9]{4}").matches(emitido.codigo), emitido.codigo)
        assertEquals(agora, emitido.dataEmissao)
        assertEquals(agora.plusDays(7), emitido.dataValidade)
        val guardado = codigos.todos.single()
        assertEquals(emitido.codigo.replace("-", ""), guardado.codigo)
        assertEquals(EstadoCodigo.VALIDO, guardado.estado)
        assertEquals(bento, guardado.bibliotecario)
    }

    @Test
    fun `UC13 cada codigo emitido e diferente dos anteriores`() {
        val emitidos = List(50) { servico.emitirCodigo(bento.id).codigo }

        assertEquals(50, emitidos.toSet().size)
    }

    @Test
    fun `UC11 cria a conta ativa com numero de leitor e o codigo fica utilizado`() {
        val codigo = servico.emitirCodigo(bento.id).codigo

        val conta = servico.registarConta(pedido(codigo.lowercase().replace("-", " ")))

        assertEquals("L000004", conta.numeroLeitor)
        val requisitante = contas.guardados.single()
        assertEquals(EstadoConta.ATIVA, requisitante.estadoConta)
        assertEquals("hash:biblioteca1", requisitante.palavraPasseHash)
        assertEquals(EstadoCodigo.UTILIZADO, codigos.todos.single().estado)
        assertEquals(codigos.todos.single(), requisitante.codigoAutorizacao)
    }

    @Test
    fun `UC11 4c um codigo so cria uma conta`() {
        val codigo = servico.emitirCodigo(bento.id).codigo
        servico.registarConta(pedido(codigo))

        assertFailsWith<CodigoNaoAceiteException> { servico.registarConta(pedido(codigo, "outra", "outra@exemplo.pt")) }
        assertEquals(1, contas.guardados.size)
    }

    @Test
    fun `UC11 4c um codigo expira ao fim de sete dias`() {
        val codigo = servico.emitirCodigo(bento.id).codigo

        relogio = Clock.offset(relogioFixo, Duration.ofDays(7).plusSeconds(1))
        assertEquals(EstadoCodigo.EXPIRADO, codigos.todos.single().estadoEm(java.time.LocalDateTime.now(relogio)))
        assertFailsWith<CodigoNaoAceiteException> { servico.registarConta(pedido(codigo)) }
        assertTrue(contas.guardados.isEmpty())
    }

    @Test
    fun `UC11 4c no ultimo instante da validade o codigo ainda e aceite`() {
        val codigo = servico.emitirCodigo(bento.id).codigo

        relogio = Clock.offset(relogioFixo, Duration.ofDays(7))
        servico.registarConta(pedido(codigo))
    }

    @Test
    fun `UC11 4c codigo inexistente`() {
        val erro = assertFailsWith<CodigoNaoAceiteException> { servico.registarConta(pedido("ABCD-EFGH")) }
        assertEquals(listOf("codigoAutorizacao"), erro.campos)
    }

    @Test
    fun `UC11 4b indica todos os campos a corrigir`() {
        val erro =
            assertFailsWith<DadosContaInvalidosException> {
                servico.registarConta(DTONovaConta(" ", "a b", "sem-arroba", "curta", "outra", ""))
            }

        assertEquals(
            listOf("nome", "nomeUtilizador", "email", "palavraPasse", "confirmacaoPalavraPasse", "codigoAutorizacao"),
            erro.campos,
        )
    }

    @Test
    fun `UC11 4a indica o dado ja em uso, sem distinguir maiusculas, e o codigo continua valido`() {
        val codigo = servico.emitirCodigo(bento.id).codigo

        val erro =
            assertFailsWith<CredenciaisEmUsoException> {
                servico.registarConta(pedido(codigo, nomeUtilizador = "BIBLIOTECARIO", email = "BENTO@exemplo.pt"))
            }

        assertEquals(listOf("nomeUtilizador", "email"), erro.campos)
        // O serviço é transacional: a recusa desfaz a utilização do código. Aqui, sem transação, confirma-se
        // que a conta não foi criada; o teste de integração confirma que o código continua utilizável.
        assertTrue(contas.guardados.isEmpty())
    }

    @Test
    fun `UC11 4a so e verificado depois do codigo, para nao revelar contas a quem nao tem codigo (RS12)`() {
        assertFailsWith<CodigoNaoAceiteException> {
            servico.registarConta(pedido("ABCD-EFGH", nomeUtilizador = "bibliotecario"))
        }
    }

    @Test
    fun `a palavra-passe tem de 8 a 64 caracteres`() {
        val codigo = servico.emitirCodigo(bento.id).codigo
        for (palavraPasse in listOf("1234567", "x".repeat(65))) {
            val erro =
                assertFailsWith<DadosContaInvalidosException> {
                    servico
                        .registarConta(
                            pedido(codigo).copy(palavraPasse = palavraPasse, confirmacaoPalavraPasse = palavraPasse),
                        )
                }
            assertEquals(listOf("palavraPasse"), erro.campos)
        }
        assertNotEquals(EstadoCodigo.UTILIZADO, codigos.todos.single().estado)
    }

    private class CodigosEmMemoria : IRepositorioCodigoAutorizacao {
        val todos = mutableListOf<CodigoAutorizacao>()

        override fun existeCodigo(codigo: String) = todos.any { it.codigo == codigo }

        override fun obterParaUtilizar(codigo: String) = todos.firstOrNull { it.codigo == codigo }

        override fun guardar(codigo: CodigoAutorizacao): CodigoAutorizacao {
            if (codigo !in todos) todos += codigo.comId()
            return codigo
        }
    }

    private class ContasEmMemoria(
        private val bibliotecario: Bibliotecario,
    ) : IRepositorioContas {
        val guardados = mutableListOf<Requisitante>()
        private var sequencia = 3L

        override fun obterBibliotecario(idUtilizador: Long) = bibliotecario.takeIf { it.id == idUtilizador }

        override fun existeNomeUtilizador(nomeUtilizador: String) =
            (guardados.map { it.nomeUtilizador } + bibliotecario.nomeUtilizador).any { it.equals(nomeUtilizador, true) }

        override fun existeEmail(email: String) =
            (guardados.map { it.email } + bibliotecario.email).any { it.equals(email, true) }

        override fun proximoNumeroLeitor() = ++sequencia

        override fun guardar(requisitante: Requisitante): Requisitante {
            guardados += requisitante.comId()
            return requisitante
        }
    }
}
