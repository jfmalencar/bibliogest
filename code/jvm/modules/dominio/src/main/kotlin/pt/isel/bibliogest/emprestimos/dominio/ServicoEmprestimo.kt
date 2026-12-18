package pt.isel.bibliogest.emprestimos.dominio

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional
import pt.isel.bibliogest.catalogo.dominio.ExemplarInexistenteException
import pt.isel.bibliogest.catalogo.dominio.IRepositorioExemplar
import pt.isel.bibliogest.catalogo.dominio.IRepositorioObra
import pt.isel.bibliogest.comum.dominio.RegrasBiblioteca
import pt.isel.bibliogest.contas.dominio.IRepositorioRequisitante
import pt.isel.bibliogest.contas.dominio.RequisitanteInexistenteException
import pt.isel.bibliogest.contas.dominio.exigirContaAtiva
import pt.isel.bibliogest.reservas.dominio.IRepositorioReserva
import java.time.Clock
import java.time.LocalDate

/** UC01 -- Emprestar Exemplar. */
@Service
class ServicoEmprestimo(
    private val requisitantes: IRepositorioRequisitante,
    private val obras: IRepositorioObra,
    private val exemplares: IRepositorioExemplar,
    private val reservas: IRepositorioReserva,
    private val emprestimos: IRepositorioEmprestimo,
    private val regras: RegrasBiblioteca,
    private val relogio: Clock,
) {
    /** Passos 2 e 3. O Bibliotecário identifica o requisitante pelo número de leitor. */
    @Transactional(readOnly = true)
    fun validarRequisitante(numeroLeitor: String): DTORequisitante {
        val requisitante =
            requisitantes.obterPorNumeroLeitor(numeroLeitor.trim()) ?: throw RequisitanteInexistenteException()
        requisitante.exigirContaAtiva()
        return DTORequisitante(
            requisitante.id,
            requisitante.nome,
            requisitante.numeroLeitor,
            emprestimos.contarEmprestimosAtivos(requisitante.id),
            regras.limiteEmprestimos,
        )
    }

    /** Passos 4 a 8. As alterações são guardadas em conjunto ou nenhuma é guardada (RS09). */
    @Transactional
    fun registarEmprestimo(
        idRequisitante: Long,
        idExemplar: Long,
    ): DTOConfirmacaoEmprestimo {
        if (!requisitantes.bloquear(idRequisitante)) throw RequisitanteInexistenteException()
        val requisitante = requisitantes.obterPorId(idRequisitante) ?: throw RequisitanteInexistenteException()
        requisitante.exigirContaAtiva()

        val exemplar = exemplares.obterPorId(idExemplar) ?: throw ExemplarInexistenteException()
        // Ordem dos bloqueios em todas as operações: requisitante, depois obra, e só então os exemplares e as
        // reservas. Com a mesma ordem em todo o lado, duas operações não ficam à espera uma da outra.
        obras.bloquear(exemplar.obra.id)
        val reserva =
            when (exemplar.estadoOperacional) {
                EstadoOperacional.DISPONIVEL -> {
                    null
                }

                EstadoOperacional.RESERVADO -> {
                    reservas
                        .obterReservaAguardando(idExemplar)
                        ?.takeIf { it.requisitante.id == idRequisitante }
                        ?: throw ExemplarIndisponivelException(reservadoParaOutro = true)
                }

                else -> {
                    throw ExemplarIndisponivelException(reservadoParaOutro = false)
                }
            }

        if (emprestimos.contarEmprestimosAtivos(idRequisitante) >= regras.limiteEmprestimos) {
            throw LimiteEmprestimosException(regras.limiteEmprestimos)
        }

        val hoje = LocalDate.now(relogio)
        val emprestimo = Emprestimo(exemplar, requisitante, hoje, calcularDataLimite(hoje))
        exemplar.emprestar()
        reserva?.concluir()

        val guardado = emprestimos.guardar(emprestimo)
        exemplares.guardar(exemplar)
        reserva?.let(reservas::guardar)

        return DTOConfirmacaoEmprestimo(
            guardado.id,
            exemplar.id,
            exemplar.obra.nomeObra,
            requisitante.nome,
            guardado.dataLimiteDevolucao,
        )
    }

    /** Passo 6: data do empréstimo somada do prazo definido pela biblioteca. */
    private fun calcularDataLimite(dataEmprestimo: LocalDate) =
        dataEmprestimo.plusDays(regras.prazoEmprestimoDias.toLong())
}
