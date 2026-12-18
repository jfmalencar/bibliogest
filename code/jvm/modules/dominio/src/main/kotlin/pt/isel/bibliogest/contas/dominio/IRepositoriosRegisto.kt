package pt.isel.bibliogest.contas.dominio

interface IRepositorioCodigoAutorizacao {
    fun existeCodigo(codigo: String): Boolean

    /**
     * O código, bloqueado até ao fim da transação: dois registos com o mesmo código em simultâneo são
     * atendidos um de cada vez, e o segundo já o encontra UTILIZADO (RS09, RS13).
     */
    fun obterParaUtilizar(codigo: String): CodigoAutorizacao?

    fun guardar(codigo: CodigoAutorizacao): CodigoAutorizacao
}

/** Operações do UC11 e do UC13 sobre as contas. */
interface IRepositorioContas {
    fun obterBibliotecario(idUtilizador: Long): Bibliotecario?

    /** Sem distinguir maiúsculas de minúsculas, como os índices únicos da base de dados. */
    fun existeNomeUtilizador(nomeUtilizador: String): Boolean

    fun existeEmail(email: String): Boolean

    /** O próximo valor da sequência de números de leitor. */
    fun proximoNumeroLeitor(): Long

    fun guardar(requisitante: Requisitante): Requisitante
}

/** Codifica as palavras-passe (RS10). A implementação usa BCrypt e fica fora do domínio. */
fun interface ICodificadorPalavraPasse {
    fun codificar(palavraPasse: String): String
}
