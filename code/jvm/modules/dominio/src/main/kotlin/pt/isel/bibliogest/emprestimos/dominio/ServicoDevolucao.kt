package pt.isel.bibliogest.emprestimos.dominio

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import pt.isel.bibliogest.catalogo.dominio.ExemplarInexistenteException
import pt.isel.bibliogest.catalogo.dominio.IRepositorioExemplar
import pt.isel.bibliogest.catalogo.dominio.IRepositorioObra
import pt.isel.bibliogest.reservas.dominio.ServicoAtribuicaoReserva
import java.time.Clock
import java.time.LocalDateTime

/** UC02 -- Devolver Exemplar. */
@Service
class ServicoDevolucao(
    private val emprestimos: IRepositorioEmprestimo,
    private val obras: IRepositorioObra,
    private val exemplares: IRepositorioExemplar,
    private val atribuicao: ServicoAtribuicaoReserva,
    private val relogio: Clock,
) {
    /** As alterações são guardadas em conjunto ou nenhuma é guardada (RS09). */
    @Transactional
    fun registarDevolucao(
        idExemplar: Long,
        danificado: Boolean,
    ): DTOConfirmacaoDevolucao {
        val emprestimo =
            emprestimos.obterEmprestimoAtivo(idExemplar)
                ?: throw if (exemplares.obterPorId(idExemplar) == null) {
                    ExemplarInexistenteException()
                } else {
                    SemEmprestimoAtivoException()
                }
        val exemplar = emprestimo.exemplar
        // A obra é bloqueada antes de qualquer alteração, como no UC01, UC03 e UC07 (ver ServicoEmprestimo).
        obras.bloquear(exemplar.obra.id)
        val agora = LocalDateTime.now(relogio)

        // Cenário 3a: o atraso fica registado e a devolução prossegue.
        if (emprestimo.estaAtrasadoEm(agora.toLocalDate())) emprestimo.registarAtraso()
        emprestimo.concluir(agora)

        if (danificado) {
            // Cenário 4a: o exemplar não vai para reservas nem para empréstimo.
            exemplar.receberDanificado()
            exemplares.guardar(exemplar)
        } else {
            atribuicao.atribuirExemplar(exemplar)
        }
        emprestimos.guardar(emprestimo)

        return DTOConfirmacaoDevolucao(
            emprestimo.id,
            exemplar.id,
            exemplar.obra.nomeObra,
            emprestimo.diasAtraso() > 0,
            emprestimo.diasAtraso(),
            exemplar.estadoOperacional,
        )
    }
}
