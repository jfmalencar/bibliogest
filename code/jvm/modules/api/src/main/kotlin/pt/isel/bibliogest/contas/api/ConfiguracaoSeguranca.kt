package pt.isel.bibliogest.contas.api

import jakarta.servlet.DispatcherType
import jakarta.servlet.http.HttpServletResponse
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.ProviderManager
import org.springframework.security.authentication.dao.DaoAuthenticationProvider
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.context.HttpSessionSecurityContextRepository
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.security.web.csrf.CookieCsrfTokenRepository
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler

/**
 * Sessão em cookie com proteção CSRF. Aqui só se distingue o que é público do que exige sessão:
 * o perfil necessário declara-se em cada operação, com `@PreAuthorize("hasRole('...')")`.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
class ConfiguracaoSeguranca {
    @Bean
    fun codificadorPalavraPasse(): PasswordEncoder = BCryptPasswordEncoder()

    @Bean
    fun contextosSeguranca(): SecurityContextRepository = HttpSessionSecurityContextRepository()

    @Bean
    fun gestorAutenticacao(
        detalhes: UserDetailsService,
        codificador: PasswordEncoder,
    ): AuthenticationManager {
        val fornecedor = DaoAuthenticationProvider(detalhes)
        fornecedor.setPasswordEncoder(codificador)
        return ProviderManager(fornecedor)
    }

    @Bean
    fun filtrosSeguranca(
        http: HttpSecurity,
        contextos: SecurityContextRepository,
    ): SecurityFilterChain {
        // Sem nome de atributo, o token é gerado em todos os pedidos e o frontend recebe logo o cookie.
        val tokenCsrf = CsrfTokenRequestAttributeHandler()
        tokenCsrf.setCsrfRequestAttributeName(null)

        http
            .authorizeHttpRequests {
                it.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                it.requestMatchers(HttpMethod.GET, "/api/estado").permitAll()
                it.requestMatchers("/api/sessao").permitAll()
                // UC11: a conta cria-se sem sessão; o código de autorização é a proteção (RS13).
                it.requestMatchers(HttpMethod.POST, "/api/contas").permitAll()
                // UC05: o catálogo é público.
                it.requestMatchers(HttpMethod.GET, "/api/catalogo", "/api/catalogo/**").permitAll()
                it.requestMatchers("/api/**").authenticated()
                it.anyRequest().denyAll()
            }.csrf {
                it.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                it.csrfTokenRequestHandler(tokenCsrf)
            }.securityContext { it.securityContextRepository(contextos) }
            .requestCache { it.disable() }
            .logout { it.disable() }
            .exceptionHandling {
                it.authenticationEntryPoint { _, response, _ ->
                    response.escreverErro(401, "SESSAO_NECESSARIA", "É preciso iniciar sessão")
                }
                it.accessDeniedHandler { _, response, _ ->
                    response.escreverErro(403, "ACESSO_NEGADO", "O perfil não permite esta operação")
                }
            }
        return http.build()
    }

    private fun HttpServletResponse.escreverErro(
        estado: Int,
        codigo: String,
        mensagem: String,
    ) {
        status = estado
        contentType = "application/json"
        characterEncoding = "UTF-8"
        writer.write("""{"codigo":"$codigo","mensagem":"$mensagem"}""")
    }
}
