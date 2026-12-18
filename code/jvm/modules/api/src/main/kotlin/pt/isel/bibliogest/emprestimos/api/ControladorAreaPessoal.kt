package pt.isel.bibliogest.emprestimos.api

import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import pt.isel.bibliogest.catalogo.dominio.DTOPagina
import pt.isel.bibliogest.contas.api.UtilizadorAutenticado
import pt.isel.bibliogest.emprestimos.dominio.DTOEmprestimoAtivo
import pt.isel.bibliogest.emprestimos.dominio.DTOEmprestimoConcluido
import pt.isel.bibliogest.emprestimos.dominio.ServicoAreaPessoal

/** UC08 -- Consultar Empréstimos e Histórico. Cada requisitante vê só os seus (RS12). */
@RestController
@PreAuthorize("hasRole('REQUISITANTE')")
class ControladorAreaPessoal(
    private val servico: ServicoAreaPessoal,
) {
    @GetMapping("/api/emprestimos/ativos")
    fun listarAtivos(
        @AuthenticationPrincipal utilizador: UtilizadorAutenticado,
    ): List<DTOEmprestimoAtivo> = servico.listarEmprestimosAtivos(utilizador.sessao.idUtilizador)

    @GetMapping("/api/emprestimos/historico")
    fun consultarHistorico(
        @AuthenticationPrincipal utilizador: UtilizadorAutenticado,
        @RequestParam("page", defaultValue = "0") pagina: Int,
        @RequestParam("size", defaultValue = "10") tamanho: Int,
    ): DTOPagina<DTOEmprestimoConcluido> = servico.consultarHistorico(utilizador.sessao.idUtilizador, pagina, tamanho)
}
