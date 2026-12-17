package pt.isel.bibliogest.contas.dados

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import pt.isel.bibliogest.contas.dominio.IRepositorioUtilizador
import pt.isel.bibliogest.contas.dominio.Utilizador

internal interface UtilizadorJpa : JpaRepository<Utilizador, Long> {
    // lower() e não upper(), para usar o índice ux_utilizador_nome_utilizador.
    @Query("select u from Utilizador u where lower(u.nomeUtilizador) = lower(?1)")
    fun procurarPorNomeUtilizador(nomeUtilizador: String): Utilizador?
}

@Repository
internal class RepositorioUtilizadorDAO(
    private val jpa: UtilizadorJpa,
) : IRepositorioUtilizador {
    override fun obterPorNomeUtilizador(nomeUtilizador: String) = jpa.procurarPorNomeUtilizador(nomeUtilizador)
}
