package pt.isel.bibliogest.comum.api

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

data class DTOEstado(
    val estado: String,
)

/** Permite ao frontend e ao Docker saber se a aplicação está a responder. */
@RestController
class ControladorEstado {
    @GetMapping("/api/estado")
    fun obterEstado() = DTOEstado("DISPONIVEL")
}
