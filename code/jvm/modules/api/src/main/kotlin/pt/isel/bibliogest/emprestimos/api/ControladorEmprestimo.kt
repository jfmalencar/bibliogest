package pt.isel.bibliogest.emprestimos.api

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import pt.isel.bibliogest.emprestimos.dominio.DTOConfirmacaoEmprestimo
import pt.isel.bibliogest.emprestimos.dominio.DTORequisitante
import pt.isel.bibliogest.emprestimos.dominio.ServicoEmprestimo

class PedidoEmprestimo(
    val idRequisitante: Long,
    val idExemplar: Long,
)

/** UC01 -- Emprestar Exemplar. */
@RestController
@PreAuthorize("hasRole('BIBLIOTECARIO')")
class ControladorEmprestimo(
    private val servico: ServicoEmprestimo,
) {
    @GetMapping("/api/requisitantes/{numeroLeitor}/elegibilidade")
    fun validarRequisitante(
        @PathVariable("numeroLeitor") numeroLeitor: String,
    ): DTORequisitante = servico.validarRequisitante(numeroLeitor)

    @PostMapping("/api/emprestimos")
    fun registarEmprestimo(
        @RequestBody pedido: PedidoEmprestimo,
    ): ResponseEntity<DTOConfirmacaoEmprestimo> =
        ResponseEntity
            .status(HttpStatus.CREATED)
            .body(servico.registarEmprestimo(pedido.idRequisitante, pedido.idExemplar))
}
