package pt.isel.bibliogest.emprestimos.api

import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import pt.isel.bibliogest.emprestimos.dominio.DTOConfirmacaoDevolucao
import pt.isel.bibliogest.emprestimos.dominio.ServicoDevolucao

class PedidoDevolucao(
    val idExemplar: Long,
    val danificado: Boolean = false,
)

/** UC02 -- Devolver Exemplar, que inclui o UC06. */
@RestController
@PreAuthorize("hasRole('BIBLIOTECARIO')")
class ControladorDevolucao(
    private val servico: ServicoDevolucao,
) {
    @PostMapping("/api/devolucoes")
    fun registarDevolucao(
        @RequestBody pedido: PedidoDevolucao,
    ): DTOConfirmacaoDevolucao = servico.registarDevolucao(pedido.idExemplar, pedido.danificado)
}
