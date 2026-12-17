package pt.isel.bibliogest.contas.api

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.BadCredentialsException
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.Authentication
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import pt.isel.bibliogest.comum.api.DTOErro
import pt.isel.bibliogest.contas.dominio.DTOSessao

class PedidoSessao(
    val nomeUtilizador: String,
    val palavraPasse: String,
)

/** UC12 -- Autenticar-se. */
@RestController
@RequestMapping("/api/sessao")
class ControladorSessao(
    private val gestorAutenticacao: AuthenticationManager,
    private val contextos: SecurityContextRepository,
) {
    @PostMapping
    fun iniciarSessao(
        @RequestBody pedido: PedidoSessao,
        request: HttpServletRequest,
        response: HttpServletResponse,
    ): ResponseEntity<Any> {
        val autenticacao =
            try {
                gestorAutenticacao.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(pedido.nomeUtilizador, pedido.palavraPasse),
                )
            } catch (_: BadCredentialsException) {
                // Cenário 4a: não se diz qual dos dois dados está errado.
                return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(DTOErro("CREDENCIAIS_INVALIDAS", "Nome de utilizador ou palavra-passe inválidos"))
            }

        guardarSessao(autenticacao, request, response)
        return ResponseEntity.ok((autenticacao.principal as UtilizadorAutenticado).sessao)
    }

    /** Responde 204 quando não há sessão, para o frontend poder perguntar sem provocar um erro. */
    @GetMapping
    fun obterSessao(
        @AuthenticationPrincipal utilizador: UtilizadorAutenticado?,
    ): ResponseEntity<DTOSessao> =
        if (utilizador == null) ResponseEntity.noContent().build() else ResponseEntity.ok(utilizador.sessao)

    @DeleteMapping
    fun terminarSessao(
        request: HttpServletRequest,
        response: HttpServletResponse,
    ): ResponseEntity<Unit> {
        SecurityContextLogoutHandler().logout(request, response, SecurityContextHolder.getContext().authentication)
        return ResponseEntity.noContent().build()
    }

    private fun guardarSessao(
        autenticacao: Authentication,
        request: HttpServletRequest,
        response: HttpServletResponse,
    ) {
        // Identificador novo em cada autenticação, para não aproveitar um que outra pessoa conheça.
        if (request.getSession(false) != null) request.changeSessionId()

        val contexto = SecurityContextHolder.createEmptyContext()
        contexto.authentication = autenticacao
        SecurityContextHolder.setContext(contexto)
        contextos.saveContext(contexto, request, response)
    }
}
