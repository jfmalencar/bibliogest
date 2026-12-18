package pt.isel.bibliogest.reservas.api

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RestController
import pt.isel.bibliogest.contas.api.UtilizadorAutenticado
import pt.isel.bibliogest.reservas.dominio.DTOConfirmacaoReserva
import pt.isel.bibliogest.reservas.dominio.DTOReserva
import pt.isel.bibliogest.reservas.dominio.ServicoReserva

/**
 * UC03 -- Reservar Obra Bibliográfica e UC07 -- Cancelar Reserva. O requisitante é sempre o da sessão:
 * ninguém reserva nem cancela em nome de outra pessoa.
 */
@RestController
@PreAuthorize("hasRole('REQUISITANTE')")
class ControladorReserva(
    private val servico: ServicoReserva,
) {
    @PostMapping("/api/obras/{idObra}/reservas")
    fun reservarObra(
        @PathVariable("idObra") idObra: Long,
        @AuthenticationPrincipal utilizador: UtilizadorAutenticado,
    ): ResponseEntity<DTOConfirmacaoReserva> =
        ResponseEntity.status(HttpStatus.CREATED).body(servico.reservarObra(utilizador.sessao.idUtilizador, idObra))

    @GetMapping("/api/reservas")
    fun listarReservas(
        @AuthenticationPrincipal utilizador: UtilizadorAutenticado,
    ): List<DTOReserva> = servico.listarReservasAtivas(utilizador.sessao.idUtilizador)

    @DeleteMapping("/api/reservas/{idReserva}")
    fun cancelarReserva(
        @PathVariable("idReserva") idReserva: Long,
        @AuthenticationPrincipal utilizador: UtilizadorAutenticado,
    ): ResponseEntity<Unit> {
        servico.cancelarReserva(utilizador.sessao.idUtilizador, idReserva)
        return ResponseEntity.noContent().build()
    }
}
