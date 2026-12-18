package pt.isel.bibliogest.relatorios.api

import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.ContentDisposition
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import pt.isel.bibliogest.relatorios.dominio.DTORelatorio
import pt.isel.bibliogest.relatorios.dominio.ServicoRelatorios
import pt.isel.bibliogest.relatorios.dominio.TipoRelatorio
import java.nio.charset.StandardCharsets
import java.time.LocalDate

/** UC10 -- Consultar Relatórios de Utilização. Só o Gestor. */
@RestController
@PreAuthorize("hasRole('GESTOR')")
class ControladorRelatorios(
    private val servico: ServicoRelatorios,
) {
    @GetMapping("/api/relatorios/{tipo}")
    fun gerar(
        @PathVariable("tipo") tipo: String,
        @RequestParam("inicio") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) inicio: LocalDate,
        @RequestParam("fim") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) fim: LocalDate,
    ): DTORelatorio = servico.gerar(TipoRelatorio.doCaminho(tipo), inicio, fim)

    /** UC10, passos 5 e 6: o mesmo relatório em CSV, pronto a abrir numa folha de cálculo. */
    @GetMapping("/api/relatorios/{tipo}/csv")
    fun exportarCsv(
        @PathVariable("tipo") tipo: String,
        @RequestParam("inicio") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) inicio: LocalDate,
        @RequestParam("fim") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) fim: LocalDate,
        @RequestParam("idioma", defaultValue = "pt") idioma: String,
    ): ResponseEntity<ByteArray> {
        val relatorio = servico.gerar(TipoRelatorio.doCaminho(tipo), inicio, fim)
        val nome = "bibliogest-${relatorio.tipo.caminho}-$inicio-a-$fim.csv"
        return ResponseEntity
            .ok()
            .contentType(MediaType("text", "csv", StandardCharsets.UTF_8))
            .header(
                HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition
                    .attachment()
                    .filename(nome)
                    .build()
                    .toString(),
            ).body(
                ExportadorCsv
                    .exportar(relatorio, if (idioma == "en") ExportadorCsv.Idioma.EN else ExportadorCsv.Idioma.PT),
            )
    }
}
