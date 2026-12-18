package pt.isel.bibliogest.contas.api

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import pt.isel.bibliogest.contas.dominio.DTOCodigoAutorizacao
import pt.isel.bibliogest.contas.dominio.DTOContaCriada
import pt.isel.bibliogest.contas.dominio.DTONovaConta
import pt.isel.bibliogest.contas.dominio.ICodificadorPalavraPasse
import pt.isel.bibliogest.contas.dominio.ServicoRegisto

/** UC13 -- Emitir Código de Autorização e UC11 -- Registar Conta. */
@RestController
class ControladorRegisto(
    private val servico: ServicoRegisto,
) {
    @PostMapping("/api/codigos-autorizacao")
    @PreAuthorize("hasRole('BIBLIOTECARIO')")
    fun emitirCodigo(
        @AuthenticationPrincipal utilizador: UtilizadorAutenticado,
    ): ResponseEntity<DTOCodigoAutorizacao> =
        ResponseEntity.status(HttpStatus.CREATED).body(servico.emitirCodigo(utilizador.sessao.idUtilizador))

    /** Público: quem cria a conta ainda não tem sessão. O código de autorização é a proteção (RS13). */
    @PostMapping("/api/contas")
    fun registarConta(
        @RequestBody dados: DTONovaConta,
    ): ResponseEntity<DTOContaCriada> = ResponseEntity.status(HttpStatus.CREATED).body(servico.registarConta(dados))
}

/** Liga o domínio ao BCrypt configurado em ConfiguracaoSeguranca (RS10). */
@Component
class AdaptadorCodificadorPalavraPasse(
    private val codificador: PasswordEncoder,
) : ICodificadorPalavraPasse {
    override fun codificar(palavraPasse: String): String = codificador.encode(palavraPasse)
}
