package pt.isel.bibliogest.catalogo.api

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import pt.isel.bibliogest.catalogo.dominio.DTOObraConsulta
import pt.isel.bibliogest.catalogo.dominio.DTOPagina
import pt.isel.bibliogest.catalogo.dominio.ServicoConsulta

/** UC05 -- Consultar Catálogo Público. Aberto a qualquer pessoa, com ou sem sessão. */
@RestController
class ControladorCatalogo(
    private val servico: ServicoConsulta,
) {
    @GetMapping("/api/catalogo")
    fun pesquisar(
        @RequestParam("q", required = false) texto: String?,
        @RequestParam("categoria", required = false) categoria: String?,
        @RequestParam("disponivel", defaultValue = "false") soDisponiveis: Boolean,
        @RequestParam("page", defaultValue = "0") pagina: Int,
        @RequestParam("size", defaultValue = "20") tamanho: Int,
    ): DTOPagina<DTOObraConsulta> = servico.pesquisar(texto, categoria, soDisponiveis, pagina, tamanho)

    @GetMapping("/api/catalogo/categorias")
    fun categorias(): List<String> = servico.categorias()

    @GetMapping("/api/catalogo/{idObra}")
    fun obterFicha(
        @PathVariable("idObra") idObra: Long,
    ): DTOObraConsulta = servico.obterFicha(idObra)
}
