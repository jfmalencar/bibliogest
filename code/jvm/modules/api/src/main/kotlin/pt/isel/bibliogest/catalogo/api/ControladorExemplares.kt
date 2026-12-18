package pt.isel.bibliogest.catalogo.api

import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import pt.isel.bibliogest.catalogo.dominio.DTOFichaExemplar
import pt.isel.bibliogest.catalogo.dominio.EstadoOperacional
import pt.isel.bibliogest.catalogo.dominio.ServicoGestaoExemplares
import pt.isel.bibliogest.contas.api.UtilizadorAutenticado

class PedidoAlteracaoEstado(
    val novoEstado: EstadoOperacional,
    val justificacao: String = "",
)

/** UC09 -- Gerir Estado dos Exemplares. */
@RestController
@PreAuthorize("hasRole('BIBLIOTECARIO')")
class ControladorExemplares(
    private val servico: ServicoGestaoExemplares,
) {
    @GetMapping("/api/exemplares/{idExemplar}")
    fun obterFicha(
        @PathVariable("idExemplar") idExemplar: Long,
    ): DTOFichaExemplar = servico.obterFicha(idExemplar)

    @PostMapping("/api/exemplares/{idExemplar}/estado")
    fun alterarEstado(
        @PathVariable("idExemplar") idExemplar: Long,
        @RequestBody pedido: PedidoAlteracaoEstado,
        @AuthenticationPrincipal utilizador: UtilizadorAutenticado,
    ): DTOFichaExemplar =
        servico.alterarEstado(utilizador.sessao.idUtilizador, idExemplar, pedido.novoEstado, pedido.justificacao)
}
