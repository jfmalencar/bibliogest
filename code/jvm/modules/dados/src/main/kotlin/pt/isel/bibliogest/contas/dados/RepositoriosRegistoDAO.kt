package pt.isel.bibliogest.contas.dados

import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import pt.isel.bibliogest.contas.dominio.Bibliotecario
import pt.isel.bibliogest.contas.dominio.CodigoAutorizacao
import pt.isel.bibliogest.contas.dominio.IRepositorioCodigoAutorizacao
import pt.isel.bibliogest.contas.dominio.IRepositorioContas
import pt.isel.bibliogest.contas.dominio.Requisitante

internal interface CodigoAutorizacaoJpa : JpaRepository<CodigoAutorizacao, Long> {
    fun existsByCodigo(codigo: String): Boolean

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CodigoAutorizacao c where c.codigo = ?1")
    fun obterBloqueado(codigo: String): CodigoAutorizacao?
}

internal interface BibliotecarioJpa : JpaRepository<Bibliotecario, Long>

internal interface ContasJpa : JpaRepository<Requisitante, Long> {
    // lower() e não upper(), para usar os índices únicos ux_utilizador_nome_utilizador e ux_utilizador_email.
    @Query("select count(u) > 0 from Utilizador u where lower(u.nomeUtilizador) = lower(?1)")
    fun existeNomeUtilizador(nomeUtilizador: String): Boolean

    @Query("select count(u) > 0 from Utilizador u where lower(u.email) = lower(?1)")
    fun existeEmail(email: String): Boolean

    @Query("select nextval('numero_leitor_seq')", nativeQuery = true)
    fun proximoNumeroLeitor(): Long
}

@Repository
internal class RepositorioCodigoAutorizacaoDAO(
    private val jpa: CodigoAutorizacaoJpa,
) : IRepositorioCodigoAutorizacao {
    override fun existeCodigo(codigo: String) = jpa.existsByCodigo(codigo)

    override fun obterParaUtilizar(codigo: String) = jpa.obterBloqueado(codigo)

    override fun guardar(codigo: CodigoAutorizacao): CodigoAutorizacao = jpa.save(codigo)
}

@Repository
internal class RepositorioContasDAO(
    private val jpa: ContasJpa,
    private val bibliotecarios: BibliotecarioJpa,
) : IRepositorioContas {
    override fun obterBibliotecario(idUtilizador: Long): Bibliotecario? =
        bibliotecarios.findById(idUtilizador).orElse(null)

    override fun existeNomeUtilizador(nomeUtilizador: String) = jpa.existeNomeUtilizador(nomeUtilizador)

    override fun existeEmail(email: String) = jpa.existeEmail(email)

    override fun proximoNumeroLeitor() = jpa.proximoNumeroLeitor()

    override fun guardar(requisitante: Requisitante): Requisitante = jpa.save(requisitante)
}
