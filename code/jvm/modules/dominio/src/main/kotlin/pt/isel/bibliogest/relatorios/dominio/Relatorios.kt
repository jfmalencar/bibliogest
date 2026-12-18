package pt.isel.bibliogest.relatorios.dominio

import pt.isel.bibliogest.comum.dominio.Categoria
import pt.isel.bibliogest.comum.dominio.RegraNegocioException
import java.time.LocalDate

/** Os quatro relatórios do UC10, passo 2. [caminho] é o nome usado no endereço da API. */
enum class TipoRelatorio(
    val caminho: String,
) {
    ROTACAO("rotacao"),
    OBRAS_MAIS_REQUISITADAS("obras-mais-requisitadas"),
    RESERVAS_NAO_SATISFEITAS("reservas-nao-satisfeitas"),
    ATRASOS("atrasos"),
    ;

    companion object {
        fun doCaminho(caminho: String) =
            entries.firstOrNull { it.caminho == caminho } ?: throw RelatorioInexistenteException()
    }
}

/** Como o valor de um indicador deve ser apresentado. */
enum class Formato { INTEIRO, DECIMAL, PERCENTAGEM, DIAS }

data class DTOIndicador(
    val chave: String,
    val valor: Double?,
    val formato: Formato,
)

/**
 * Um relatório pronto a mostrar e a exportar: os indicadores, as colunas da tabela (chaves que o frontend
 * e o CSV traduzem) e as linhas. [grafico] diz que coluna dá o rótulo e que coluna dá o valor das barras.
 */
data class DTORelatorio(
    val tipo: TipoRelatorio,
    val inicio: LocalDate,
    val fim: LocalDate,
    val indicadores: List<DTOIndicador>,
    val colunas: List<String>,
    val formatos: Map<String, Formato>,
    val linhas: List<Map<String, Any?>>,
    val grafico: DTOGrafico?,
    /** UC10, cenário 4a. */
    val semDados: Boolean,
)

data class DTOGrafico(
    val rotulo: String,
    val valor: String,
)

class RelatorioInexistenteException :
    RegraNegocioException("RELATORIO_INEXISTENTE", Categoria.INEXISTENTE, "O relatório não existe")

class PeriodoInvalidoException :
    RegraNegocioException(
        "PERIODO_INVALIDO",
        Categoria.REGRA_NAO_CUMPRIDA,
        "O período tem de começar antes de acabar e não pode passar de 10 anos",
        listOf("inicio", "fim"),
    )

// ------------------------------------------------------------------ Dados agregados, vindos da base de dados

data class LinhaRotacao(
    val categoria: String,
    val exemplares: Long,
    val emprestimos: Long,
)

data class LinhaObraRequisitada(
    val idObra: Long,
    val nomeObra: String,
    val volume: Int?,
    val numero: Int?,
    val autor: String,
    val categoria: String,
    val emprestimos: Long,
)

data class LinhaReservas(
    val categoria: String,
    val total: Long,
    val satisfeitas: Long,
    val expiradas: Long,
    val canceladas: Long,
    val emEspera: Long,
)

data class LinhaAtrasos(
    /** O primeiro dia do mês. */
    val mes: LocalDate,
    val comPrazo: Long,
    val atrasados: Long,
    /** Só sobre os atrasados; null se não houve nenhum. */
    val diasMedios: Double?,
)

/**
 * Consultas de agregação do UC10. Cada uma é uma instrução SQL só, com os totais calculados pela base de
 * dados, para o tempo de resposta não crescer com o número de registos lidos pela aplicação.
 */
interface IRepositorioRelatorios {
    /** Empréstimos feitos no período e exemplares atuais do acervo (sem os perdidos), por categoria. */
    fun rotacao(
        inicio: LocalDate,
        fim: LocalDate,
    ): List<LinhaRotacao>

    fun obrasMaisRequisitadas(
        inicio: LocalDate,
        fim: LocalDate,
        limite: Int,
    ): List<LinhaObraRequisitada>

    /** Reservas criadas no período, por categoria e pelo estado em que estão agora. */
    fun reservas(
        inicio: LocalDate,
        fim: LocalDate,
    ): List<LinhaReservas>

    /**
     * Empréstimos cuja data limite caiu no período e já passou em [hoje], por mês. Um empréstimo está
     * atrasado se foi devolvido depois da data limite ou se continua por devolver.
     */
    fun atrasos(
        inicio: LocalDate,
        fim: LocalDate,
        hoje: LocalDate,
    ): List<LinhaAtrasos>
}
