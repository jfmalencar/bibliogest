package pt.isel.bibliogest.relatorios.api

import pt.isel.bibliogest.relatorios.dominio.DTORelatorio
import pt.isel.bibliogest.relatorios.dominio.Formato
import java.math.BigDecimal

/**
 * CSV de um relatório (UC10). Em português usa ponto e vírgula e vírgula decimal, como o Excel e o
 * LibreOffice esperam com as definições regionais portuguesas; em inglês, vírgula e ponto. Começa com a
 * marca de ordem dos bytes do UTF-8, para os acentos aparecerem bem no Excel.
 */
object ExportadorCsv {
    enum class Idioma(
        val separador: Char,
        val decimal: Char,
    ) {
        PT(';', ','),
        EN(',', '.'),
    }

    fun exportar(
        relatorio: DTORelatorio,
        idioma: Idioma,
    ): ByteArray {
        val texto = StringBuilder()

        fun linha(valores: List<String>) =
            texto
                .append(valores.joinToString(idioma.separador.toString()) { celula(it, idioma.separador) })
                .append("\r\n")

        linha(listOf(titulo(relatorio, idioma)))
        linha(listOf(periodo(idioma), "${relatorio.inicio}", "${relatorio.fim}"))
        relatorio.indicadores.forEach { linha(listOf(rotulo(it.chave, idioma), numero(it.valor, it.formato, idioma))) }
        linha(emptyList())
        linha(relatorio.colunas.map { rotulo(it, idioma) })
        relatorio.linhas.forEach { valores ->
            linha(
                relatorio.colunas.map { coluna ->
                    when (val valor = valores[coluna]) {
                        is Number -> numero(valor.toDouble(), relatorio.formatos[coluna] ?: Formato.DECIMAL, idioma)
                        null -> ""
                        else -> valor.toString()
                    }
                },
            )
        }
        return byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + texto.toString().toByteArray(Charsets.UTF_8)
    }

    /** Aspas só quando o valor tem o separador em uso, aspas ou mudanças de linha (RFC 4180). */
    private fun celula(
        valor: String,
        separador: Char,
    ): String {
        // Uma célula começada por =, +, - ou @ seria uma fórmula numa folha de cálculo.
        val formula = valor.isNotEmpty() && valor[0] in "=+-@" && valor.toDoubleOrNull() == null
        val seguro = if (formula) "'$valor" else valor
        return if (seguro.any { it == separador || it in "\"\r\n" }) "\"${seguro.replace("\"", "\"\"")}\"" else seguro
    }

    private fun numero(
        valor: Double?,
        formato: Formato,
        idioma: Idioma,
    ): String {
        if (valor == null) return ""
        val texto =
            when (formato) {
                Formato.INTEIRO -> {
                    valor.toLong().toString()
                }

                Formato.PERCENTAGEM -> {
                    BigDecimal(valor * 100)
                        .setScale(1, java.math.RoundingMode.HALF_UP)
                        .toPlainString()
                }

                Formato.DECIMAL -> {
                    BigDecimal(valor).setScale(2, java.math.RoundingMode.HALF_UP).toPlainString()
                }

                Formato.DIAS -> {
                    BigDecimal(valor).setScale(1, java.math.RoundingMode.HALF_UP).toPlainString()
                }
            }
        return texto.replace('.', idioma.decimal)
    }

    private fun periodo(idioma: Idioma) = if (idioma == Idioma.PT) "Período" else "Period"

    private fun titulo(
        relatorio: DTORelatorio,
        idioma: Idioma,
    ) = rotulo("relatorio.${relatorio.tipo.caminho}", idioma)

    private fun rotulo(
        chave: String,
        idioma: Idioma,
    ) = ROTULOS[chave]?.let { if (idioma == Idioma.PT) it.first else it.second } ?: chave

    /** Os mesmos textos de translations.json, no frontend. */
    private val ROTULOS =
        mapOf(
            "relatorio.rotacao" to ("Taxa de rotação do acervo" to "Collection turnover rate"),
            "relatorio.obras-mais-requisitadas" to ("Obras mais requisitadas" to "Most borrowed works"),
            "relatorio.reservas-nao-satisfeitas" to
                ("Reservas não satisfeitas por categoria" to "Unfulfilled reservations by category"),
            "relatorio.atrasos" to ("Histórico de atrasos" to "Late returns history"),
            "emprestimos" to ("Empréstimos" to "Loans"),
            "exemplares" to ("Exemplares" to "Copies"),
            "taxa" to ("Taxa de rotação" to "Turnover rate"),
            "categoria" to ("Categoria" to "Category"),
            "obras" to ("Obras" to "Works"),
            "posicao" to ("Posição" to "Rank"),
            "obra" to ("Obra" to "Work"),
            "autor" to ("Autor" to "Author"),
            "reservas" to ("Reservas" to "Reservations"),
            "satisfeitas" to ("Satisfeitas" to "Fulfilled"),
            "expiradas" to ("Expiradas" to "Expired"),
            "canceladas" to ("Canceladas" to "Cancelled"),
            "em_espera" to ("Em espera" to "Waiting"),
            "nao_satisfeitas" to ("Não satisfeitas" to "Unfulfilled"),
            "satisfacao" to ("Taxa de satisfação (%)" to "Fulfilment rate (%)"),
            "mes" to ("Mês" to "Month"),
            "com_prazo" to ("Com o prazo terminado" to "Past due date"),
            "atrasados" to ("Devolvidos com atraso ou por devolver" to "Returned late or not returned"),
            "percentagem_atrasos" to ("Atrasos (%)" to "Late (%)"),
            "dias_medios" to ("Dias de atraso (média)" to "Days late (average)"),
        )
}
