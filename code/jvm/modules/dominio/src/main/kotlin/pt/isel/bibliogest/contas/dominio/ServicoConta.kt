package pt.isel.bibliogest.contas.dominio

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

class Credenciais(
    val sessao: DTOSessao,
    val palavraPasseHash: String,
)

@Service
class ServicoConta(
    private val repositorio: IRepositorioUtilizador,
) {
    @Transactional(readOnly = true)
    fun obterCredenciais(nomeUtilizador: String): Credenciais? =
        repositorio.obterPorNomeUtilizador(nomeUtilizador)?.let {
            Credenciais(
                sessao = DTOSessao(it.id, it.nome, it.nomeUtilizador, it.perfil),
                palavraPasseHash = it.palavraPasseHash,
            )
        }
}
