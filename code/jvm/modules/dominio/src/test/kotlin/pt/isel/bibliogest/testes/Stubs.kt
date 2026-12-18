package pt.isel.bibliogest.testes

import org.springframework.transaction.support.TransactionOperations
import pt.isel.bibliogest.catalogo.dominio.AlteracaoEstadoExemplar
import pt.isel.bibliogest.catalogo.dominio.CriteriosPesquisa
import pt.isel.bibliogest.catalogo.dominio.DTOObraConsulta
import pt.isel.bibliogest.catalogo.dominio.DTOPagina
import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional
import pt.isel.bibliogest.catalogo.dominio.Exemplar
import pt.isel.bibliogest.catalogo.dominio.IRepositorioAlteracaoEstado
import pt.isel.bibliogest.catalogo.dominio.IRepositorioExemplar
import pt.isel.bibliogest.catalogo.dominio.IRepositorioObra
import pt.isel.bibliogest.catalogo.dominio.Livro
import pt.isel.bibliogest.catalogo.dominio.ObraBibliografica
import pt.isel.bibliogest.catalogo.dominio.Revista
import pt.isel.bibliogest.catalogo.dominio.ServicoCatalogacao
import pt.isel.bibliogest.catalogo.dominio.ServicoConsulta
import pt.isel.bibliogest.catalogo.dominio.ServicoGestaoExemplares
import pt.isel.bibliogest.catalogo.dominio.TipoObra
import pt.isel.bibliogest.comum.dominio.RegrasBiblioteca
import pt.isel.bibliogest.contas.dominio.Bibliotecario
import pt.isel.bibliogest.contas.dominio.EstadoConta
import pt.isel.bibliogest.contas.dominio.IRepositorioContas
import pt.isel.bibliogest.contas.dominio.IRepositorioRequisitante
import pt.isel.bibliogest.contas.dominio.Requisitante
import pt.isel.bibliogest.emprestimos.dominio.Emprestimo
import pt.isel.bibliogest.emprestimos.dominio.EstadoEmprestimo
import pt.isel.bibliogest.emprestimos.dominio.IRepositorioEmprestimo
import pt.isel.bibliogest.emprestimos.dominio.ServicoAreaPessoal
import pt.isel.bibliogest.emprestimos.dominio.ServicoDevolucao
import pt.isel.bibliogest.emprestimos.dominio.ServicoEmprestimo
import pt.isel.bibliogest.prazos.dominio.ServicoPrazos
import pt.isel.bibliogest.reservas.dominio.EstadoReserva
import pt.isel.bibliogest.reservas.dominio.IRepositorioReserva
import pt.isel.bibliogest.reservas.dominio.Reserva
import pt.isel.bibliogest.reservas.dominio.ServicoAtribuicaoReserva
import pt.isel.bibliogest.reservas.dominio.ServicoReserva
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Segunda-feira, 4 de janeiro de 2027, às 10:00 em Lisboa. */
val relogioFixo: Clock = Clock.fixed(Instant.parse("2027-01-04T10:00:00Z"), ZoneId.of("Europe/Lisbon"))
val hoje: LocalDate = LocalDate.now(relogioFixo)
val agora: LocalDateTime = LocalDateTime.now(relogioFixo)

val regras = RegrasBiblioteca(prazoEmprestimoDias = 15, limiteEmprestimos = 5, prazoLevantamentoDias = 3)

private var ultimoId = 0L

/** Faz o papel da base de dados, que atribui o identificador ao guardar. */
fun <T : Any> T.comId(): T {
    var classe: Class<*>? = javaClass
    while (classe != null) {
        val campo = classe.declaredFields.firstOrNull { it.name == "id" }
        if (campo != null) {
            campo.isAccessible = true
            if (campo.getLong(this) == 0L) campo.setLong(this, ++ultimoId)
            return this
        }
        classe = classe.superclass
    }
    error("${javaClass.simpleName} não tem identificador")
}

private fun <T : Any> T.alterar(
    nome: String,
    valor: Any?,
): T {
    var classe: Class<*>? = javaClass
    while (classe != null) {
        classe.declaredFields.firstOrNull { it.name == nome }?.let {
            it.isAccessible = true
            it.set(this, valor)
            return this
        }
        classe = classe.superclass
    }
    error("${javaClass.simpleName} não tem $nome")
}

fun novaObra(nome: String = "Os Maias"): ObraBibliografica =
    Livro(nome, "Eça de Queirós", "Porto Editora", 2016, "Romance", isbn = "978972${ultimoId + 1}").comId()

fun novoRequisitante(
    nome: String = "Ana",
    estado: EstadoConta = EstadoConta.ATIVA,
): Requisitante =
    Requisitante(nome, nome.lowercase(), "${nome.lowercase()}@exemplo.pt", "hash", "L${ultimoId + 1}")
        .comId()
        .alterar("estadoConta", estado)

fun novoExemplar(
    obra: ObraBibliografica = novaObra(),
    estado: EstadoOperacional = EstadoOperacional.DISPONIVEL,
): Exemplar = Exemplar(obra, "A1").comId().alterar("estadoOperacional", estado)

fun Reserva.comEstado(
    estado: EstadoReserva,
    exemplar: Exemplar? = null,
): Reserva = comId().alterar("estado", estado).alterar("exemplar", exemplar)

fun Emprestimo.comEstado(estado: EstadoEmprestimo): Emprestimo = comId().alterar("estado", estado)

/** Repositórios em memória (Arquitetura, secção 5.5: adaptadores), com dados partilhados entre si. */
class Repositorios {
    val requisitantesGuardados = mutableListOf<Requisitante>()
    val obrasGuardadas = mutableListOf<ObraBibliografica>()
    val exemplaresGuardados = mutableListOf<Exemplar>()
    val reservasGuardadas = mutableListOf<Reserva>()
    val emprestimosGuardados = mutableListOf<Emprestimo>()

    /** Ordem pela qual os serviços pediram bloqueios e gravações, para verificar o protocolo de concorrência. */
    val registo = mutableListOf<String>()

    fun com(vararg objetos: Any) =
        apply {
            objetos.forEach {
                when (it) {
                    is Requisitante -> requisitantesGuardados += it
                    is ObraBibliografica -> obrasGuardadas += it
                    is Exemplar -> exemplaresGuardados += it
                    is Reserva -> reservasGuardadas += it
                    is Emprestimo -> emprestimosGuardados += it
                    else -> error("Tipo desconhecido")
                }
            }
        }

    val requisitantes =
        object : IRepositorioRequisitante {
            override fun obterPorId(idRequisitante: Long) =
                requisitantesGuardados.firstOrNull { it.id == idRequisitante }

            override fun obterPorNumeroLeitor(numeroLeitor: String) =
                requisitantesGuardados.firstOrNull { it.numeroLeitor == numeroLeitor }

            override fun bloquear(idRequisitante: Long): Boolean {
                registo += "bloquear requisitante $idRequisitante"
                return obterPorId(idRequisitante) != null
            }
        }

    val obras = ObrasEmMemoria()

    val exemplares =
        object : IRepositorioExemplar {
            override fun obterPorId(idExemplar: Long) = exemplaresGuardados.firstOrNull { it.id == idExemplar }

            override fun guardar(exemplar: Exemplar): Exemplar {
                if (exemplar !in exemplaresGuardados) exemplaresGuardados += exemplar.comId()
                registo += "guardar exemplar ${exemplar.id}"
                return exemplar
            }

            override fun listarPorObra(idObra: Long) = exemplaresGuardados.filter { it.obra.id == idObra }

            override fun existeExemplarDisponivel(idObra: Long) =
                exemplaresGuardados.any { it.obra.id == idObra && it.estadoOperacional == EstadoOperacional.DISPONIVEL }
        }

    val reservas =
        object : IRepositorioReserva {
            override fun obterPorId(idReserva: Long) = reservasGuardadas.firstOrNull { it.id == idReserva }

            override fun existeReservaAtiva(
                idRequisitante: Long,
                idObra: Long,
            ) = reservasGuardadas.any { it.requisitante.id == idRequisitante && it.obra.id == idObra && it.ativa }

            override fun posicaoNaFila(reserva: Reserva) =
                reservasGuardadas.count {
                    it.obra.id == reserva.obra.id &&
                        it.estado == EstadoReserva.PENDENTE &&
                        it.requisitante.estadoConta == EstadoConta.ATIVA &&
                        compareValuesBy(it, reserva, { r -> r.dataReserva }, { r -> r.id }) <= 0
                }

            override fun listarAtivas(idRequisitante: Long) =
                reservasGuardadas
                    .filter { it.requisitante.id == idRequisitante && it.ativa }
                    .sortedWith(compareBy({ it.dataReserva }, { it.id }))

            override fun idsAguardandoComPrazoUltrapassado(agora: LocalDateTime) =
                reservasGuardadas
                    .filter { it.estado == EstadoReserva.AGUARDANDO_LEVANTAMENTO && it.prazoUltrapassadoEm(agora) }
                    .map { it.id }

            override fun obterReservaAguardando(idExemplar: Long) =
                reservasGuardadas.firstOrNull {
                    it.estado == EstadoReserva.AGUARDANDO_LEVANTAMENTO && it.exemplar?.id == idExemplar
                }

            override fun obterReservaPendenteMaisAntiga(idObra: Long): Reserva? {
                registo += "ler fila da obra $idObra"
                return reservasGuardadas
                    .filter {
                        it.obra.id == idObra &&
                            it.estado == EstadoReserva.PENDENTE &&
                            it.requisitante.estadoConta == EstadoConta.ATIVA
                    }.minWithOrNull(compareBy({ it.dataReserva }, { it.id }))
            }

            override fun guardar(reserva: Reserva): Reserva {
                if (reserva !in reservasGuardadas) reservasGuardadas += reserva.comId()
                registo += "guardar reserva ${reserva.id}"
                return reserva
            }
        }

    val emprestimos =
        object : IRepositorioEmprestimo {
            override fun obterPorId(idEmprestimo: Long) = emprestimosGuardados.firstOrNull { it.id == idEmprestimo }

            override fun listarAtivos(idRequisitante: Long) =
                emprestimosGuardados
                    .filter { it.requisitante.id == idRequisitante && it.estado != EstadoEmprestimo.CONCLUIDO }
                    .sortedWith(compareBy({ it.dataLimiteDevolucao }, { it.id }))

            override fun historico(
                idRequisitante: Long,
                pagina: Int,
                tamanho: Int,
            ): DTOPagina<Emprestimo> {
                val todos =
                    emprestimosGuardados
                        .filter { it.requisitante.id == idRequisitante && it.estado == EstadoEmprestimo.CONCLUIDO }
                        .sortedWith(
                            compareByDescending<Emprestimo> { it.dataDevolucaoEfetiva }.thenByDescending { it.id },
                        )
                return DTOPagina(todos.drop(pagina * tamanho).take(tamanho), pagina, tamanho, todos.size.toLong())
            }

            override fun idsAtivosComPrazoUltrapassado(hoje: LocalDate) =
                emprestimosGuardados
                    .filter { it.estado == EstadoEmprestimo.ATIVO && it.estaAtrasadoEm(hoje) }
                    .map { it.id }

            override fun obterEmprestimoAtivo(idExemplar: Long) =
                emprestimosGuardados.firstOrNull {
                    it.exemplar.id == idExemplar && it.estado != EstadoEmprestimo.CONCLUIDO
                }

            override fun contarEmprestimosAtivos(idRequisitante: Long): Int {
                registo += "contar empréstimos de $idRequisitante"
                return emprestimosGuardados.count {
                    it.requisitante.id == idRequisitante && it.estado != EstadoEmprestimo.CONCLUIDO
                }
            }

            override fun guardar(emprestimo: Emprestimo): Emprestimo {
                if (emprestimo !in emprestimosGuardados) emprestimosGuardados += emprestimo.comId()
                registo += "guardar empréstimo ${emprestimo.id}"
                return emprestimo
            }
        }

    inner class ObrasEmMemoria : IRepositorioObra {
        /** Os últimos critérios recebidos, para verificar o que o serviço pediu. */
        var criterios: CriteriosPesquisa? = null

        override fun bloquear(idObra: Long) {
            registo += "bloquear obra $idObra"
        }

        override fun obterPorId(idObra: Long) = obrasGuardadas.firstOrNull { it.id == idObra }

        override fun procurarPorCodigo(
            tipo: TipoObra,
            codigo: String,
        ) = obrasGuardadas
            .filter { it.tipo == tipo && it.codigo == codigo }
            .sortedWith(compareBy({ (it as? Revista)?.volume }, { (it as? Revista)?.numero }))

        override fun guardar(obra: ObraBibliografica): ObraBibliografica {
            if (obra !in obrasGuardadas) obrasGuardadas += obra.comId()
            registo += "guardar obra ${obra.id}"
            return obra
        }

        override fun procurarObras(criterios: CriteriosPesquisa): DTOPagina<DTOObraConsulta> {
            this.criterios = criterios
            return DTOPagina(emptyList(), criterios.pagina, criterios.tamanho, 0)
        }

        override fun categorias() = obrasGuardadas.map { it.categoria }.distinct().sorted()
    }

    fun servicoAtribuicao() = ServicoAtribuicaoReserva(obras, reservas, exemplares, regras, relogioFixo)

    fun servicoEmprestimo() =
        ServicoEmprestimo(requisitantes, obras, exemplares, reservas, emprestimos, regras, relogioFixo)

    fun servicoReserva() = ServicoReserva(obras, exemplares, requisitantes, reservas, servicoAtribuicao(), relogioFixo)

    fun servicoPrazos() =
        ServicoPrazos(emprestimos, reservas, obras, servicoAtribuicao(), TransactionOperations.withoutTransaction())

    val alteracoesGuardadas = mutableListOf<AlteracaoEstadoExemplar>()

    val alteracoes =
        object : IRepositorioAlteracaoEstado {
            override fun listarPorExemplar(idExemplar: Long) =
                alteracoesGuardadas.filter { it.exemplar.id == idExemplar }.sortedByDescending { it.data }

            override fun guardar(alteracao: AlteracaoEstadoExemplar): AlteracaoEstadoExemplar {
                alteracoesGuardadas += alteracao.comId()
                registo += "registar alteração ${alteracao.estadoAnterior} -> ${alteracao.estadoNovo}"
                return alteracao
            }
        }

    /** O único bibliotecário destes testes. */
    val bibliotecario = Bibliotecario("Bento Bibliotecário", "bibliotecario", "bento@exemplo.pt", "x", "F001").comId()

    val contas =
        object : IRepositorioContas {
            override fun obterBibliotecario(idUtilizador: Long) = bibliotecario.takeIf { it.id == idUtilizador }

            override fun existeNomeUtilizador(nomeUtilizador: String) = false

            override fun existeEmail(email: String) = false

            override fun proximoNumeroLeitor() = 1L

            override fun guardar(requisitante: Requisitante) = requisitante
        }

    fun servicoGestaoExemplares(relogio: Clock = relogioFixo) =
        ServicoGestaoExemplares(exemplares, obras, alteracoes, contas, servicoAtribuicao(), relogio)

    fun servicoAreaPessoal() = ServicoAreaPessoal(emprestimos, relogioFixo)

    fun servicoCatalogacao() = ServicoCatalogacao(obras, exemplares, relogioFixo)

    fun servicoConsulta() = ServicoConsulta(obras, exemplares)

    fun servicoDevolucao() = ServicoDevolucao(emprestimos, obras, exemplares, servicoAtribuicao(), relogioFixo)
}
