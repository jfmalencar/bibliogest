package pt.isel.bibliogest.catalogo.dominio

/**
 * Validação dos códigos das obras. Aceita os hífenes e espaços com que os códigos costumam vir impressos
 * e guarda-os sem eles. Os dígitos de controlo apanham a maior parte dos erros de digitação.
 */
object CodigoObra {
    fun normalizar(
        tipo: TipoObra,
        texto: String,
    ): String {
        val codigo = limpar(texto)
        val valido =
            when (tipo) {
                TipoObra.LIVRO -> isbn10Valido(codigo) || isbn13Valido(codigo)
                TipoObra.REVISTA -> issnValido(codigo)
            }
        if (!valido) throw CodigoInvalidoException(tipo)
        return codigo
    }

    /** O texto, se puder ser um ISBN ou um ISSN; serve para a pesquisa por código no UC05. */
    fun candidato(texto: String): String? = limpar(texto).takeIf { Regex("[0-9]{7,12}[0-9X]").matches(it) }

    private fun limpar(texto: String) = texto.replace(Regex("[\\s-]"), "").uppercase()

    private fun digito(c: Char) = if (c == 'X') 10 else c.digitToInt()

    private fun isbn10Valido(c: String) =
        Regex("[0-9]{9}[0-9X]").matches(c) &&
            c.withIndex().sumOf { (i, ch) -> (10 - i) * digito(ch) } % 11 == 0

    private fun isbn13Valido(c: String) =
        Regex("97[89][0-9]{10}").matches(c) &&
            c.withIndex().sumOf { (i, ch) -> (if (i % 2 == 0) 1 else 3) * ch.digitToInt() } % 10 == 0

    private fun issnValido(c: String) =
        Regex("[0-9]{7}[0-9X]").matches(c) &&
            c.withIndex().sumOf { (i, ch) -> (8 - i) * digito(ch) } % 11 == 0
}
