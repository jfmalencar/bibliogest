package pt.isel.bibliogest.catalogo.api

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import pt.isel.bibliogest.catalogo.dominio.DTONovaObra
import pt.isel.bibliogest.catalogo.dominio.DTOObra
import pt.isel.bibliogest.catalogo.dominio.DTOVerificacaoCodigo
import pt.isel.bibliogest.catalogo.dominio.ServicoCatalogacao
import pt.isel.bibliogest.catalogo.dominio.TipoObra

class PedidoExemplares(
    val localizacoes: List<String>,
)

/** UC04 -- Catalogar Obra Bibliográfica. */
@RestController
@PreAuthorize("hasRole('BIBLIOTECARIO')")
class ControladorCatalogacao(
    private val servico: ServicoCatalogacao,
) {
    @GetMapping("/api/obras/verificacao")
    fun verificarCodigo(
        @RequestParam("tipo") tipo: TipoObra,
        @RequestParam("codigo") codigo: String,
    ): DTOVerificacaoCodigo = servico.verificarCodigo(tipo, codigo)

    @PostMapping("/api/obras")
    fun catalogarObra(
        @RequestBody dados: DTONovaObra,
    ): ResponseEntity<DTOObra> = ResponseEntity.status(HttpStatus.CREATED).body(servico.catalogarObra(dados))

    @PostMapping("/api/obras/{idObra}/exemplares")
    fun adicionarExemplares(
        @PathVariable("idObra") idObra: Long,
        @RequestBody pedido: PedidoExemplares,
    ): ResponseEntity<DTOObra> =
        ResponseEntity.status(HttpStatus.CREATED).body(servico.adicionarExemplares(idObra, pedido.localizacoes))
}
