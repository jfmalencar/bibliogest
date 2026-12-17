package pt.isel.bibliogest.contas.api

import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.User
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.stereotype.Component
import pt.isel.bibliogest.contas.dominio.Credenciais
import pt.isel.bibliogest.contas.dominio.ServicoConta

/** Utilizador guardado na sessão. O perfil é a única autoridade: nenhum perfil herda permissões de outro. */
class UtilizadorAutenticado(
    credenciais: Credenciais,
) : User(
        credenciais.sessao.nomeUtilizador,
        credenciais.palavraPasseHash,
        listOf(SimpleGrantedAuthority("ROLE_${credenciais.sessao.perfil}")),
    ) {
    val sessao = credenciais.sessao
}

@Component
class DetalhesUtilizador(
    private val servicoConta: ServicoConta,
) : UserDetailsService {
    override fun loadUserByUsername(username: String): UtilizadorAutenticado {
        val credenciais =
            servicoConta.obterCredenciais(username) ?: throw UsernameNotFoundException("Utilizador inexistente")
        return UtilizadorAutenticado(credenciais)
    }
}
