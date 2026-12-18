package pt.isel.bibliogest.relatorios.dominio

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.RoundingMode
import java.time.Clock
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * UC10 -- Consultar Relatórios de Utilização. Só lê (pós-condição do UC10) e não identifica leitores:
 * os relatórios trabalham com obras, categorias e totais (RS12).
 */
@Service
@Transactional(readOnly = true)
class ServicoRelatorios(
    private val repositorio: IRepositorioRelatorios,
    private val relogio: Clock,
) {
    fun gerar(
        tipo: TipoRelatorio,
        inicio: LocalDate,
        fim: LocalDate,
    ): DTORelatorio {
        if (fim.isBefore(inicio) ||
            ChronoUnit.DAYS.between(inicio, fim) > PERIODO_MAXIMO_DIAS
        ) {
            throw PeriodoInvalidoException()
        }
        return when (tipo) {
            TipoRelatorio.ROTACAO -> rotacao(inicio, fim)
            TipoRelatorio.OBRAS_MAIS_REQUISITADAS -> obrasMaisRequisitadas(inicio, fim)
            TipoRelatorio.RESERVAS_NAO_SATISFEITAS -> reservas(inicio, fim)
            TipoRelatorio.ATRASOS -> atrasos(inicio, fim)
        }
    }

    /** Taxa de rotação: empréstimos do período ÷ exemplares do acervo (glossário), global e por categoria. */
    private fun rotacao(
        inicio: LocalDate,
        fim: LocalDate,
    ): DTORelatorio {
        val linhas = repositorio.rotacao(inicio, fim)
        val emprestimos = linhas.sumOf { it.emprestimos }
        val exemplares = linhas.sumOf { it.exemplares }
        return DTORelatorio(
            tipo = TipoRelatorio.ROTACAO,
            inicio = inicio,
            fim = fim,
            indicadores =
                listOf(
                    DTOIndicador("emprestimos", emprestimos.toDouble(), Formato.INTEIRO),
                    DTOIndicador("exemplares", exemplares.toDouble(), Formato.INTEIRO),
                    DTOIndicador("taxa", razao(emprestimos, exemplares), Formato.DECIMAL),
                ),
            colunas = listOf("categoria", "exemplares", "emprestimos", "taxa"),
            formatos =
                mapOf(
                    "exemplares" to Formato.INTEIRO,
                    "emprestimos" to Formato.INTEIRO,
                    "taxa" to Formato.DECIMAL,
                ),
            linhas =
                linhas
                    .map {
                        mapOf(
                            "categoria" to it.categoria,
                            "exemplares" to it.exemplares,
                            "emprestimos" to it.emprestimos,
                            "taxa" to razao(it.emprestimos, it.exemplares),
                        )
                    }.sortedWith(
                        compareByDescending<Map<String, Any?>> { it["taxa"] as Double? ?: -1.0 }.thenBy {
                            it["categoria"] as String
                        },
                    ),
            grafico = DTOGrafico("categoria", "taxa"),
            semDados = emprestimos == 0L,
        )
    }

    private fun obrasMaisRequisitadas(
        inicio: LocalDate,
        fim: LocalDate,
    ): DTORelatorio {
        val linhas = repositorio.obrasMaisRequisitadas(inicio, fim, TOP)
        return DTORelatorio(
            tipo = TipoRelatorio.OBRAS_MAIS_REQUISITADAS,
            inicio = inicio,
            fim = fim,
            indicadores = listOf(DTOIndicador("obras", linhas.size.toDouble(), Formato.INTEIRO)),
            colunas = listOf("posicao", "obra", "autor", "categoria", "emprestimos"),
            formatos = mapOf("posicao" to Formato.INTEIRO, "emprestimos" to Formato.INTEIRO),
            linhas =
                linhas.mapIndexed { i, it ->
                    val obra =
                        if (it.volume !=
                            null
                        ) {
                            "${it.nomeObra} (vol. ${it.volume}, n.º ${it.numero})"
                        } else {
                            it.nomeObra
                        }
                    mapOf(
                        "posicao" to i + 1,
                        "obra" to obra,
                        "autor" to it.autor,
                        "categoria" to it.categoria,
                        "emprestimos" to it.emprestimos,
                        "idObra" to it.idObra,
                    )
                },
            grafico = DTOGrafico("obra", "emprestimos"),
            semDados = linhas.isEmpty(),
        )
    }

    /**
     * Uma reserva não satisfeita é a que terminou sem levantamento: expirada ou cancelada. As que ainda
     * esperam não contam como não satisfeitas, mas aparecem na tabela.
     */
    private fun reservas(
        inicio: LocalDate,
        fim: LocalDate,
    ): DTORelatorio {
        val linhas = repositorio.reservas(inicio, fim)
        val total = linhas.sumOf { it.total }
        val naoSatisfeitas = linhas.sumOf { it.expiradas + it.canceladas }
        val terminadas = linhas.sumOf { it.satisfeitas } + naoSatisfeitas
        return DTORelatorio(
            tipo = TipoRelatorio.RESERVAS_NAO_SATISFEITAS,
            inicio = inicio,
            fim = fim,
            indicadores =
                listOf(
                    DTOIndicador("reservas", total.toDouble(), Formato.INTEIRO),
                    DTOIndicador("nao_satisfeitas", naoSatisfeitas.toDouble(), Formato.INTEIRO),
                    DTOIndicador("satisfacao", razao(linhas.sumOf { it.satisfeitas }, terminadas), Formato.PERCENTAGEM),
                ),
            colunas =
                listOf(
                    "categoria",
                    "reservas",
                    "satisfeitas",
                    "expiradas",
                    "canceladas",
                    "em_espera",
                    "nao_satisfeitas",
                ),
            formatos =
                listOf("reservas", "satisfeitas", "expiradas", "canceladas", "em_espera", "nao_satisfeitas")
                    .associateWith { Formato.INTEIRO },
            linhas =
                linhas
                    .map {
                        mapOf(
                            "categoria" to it.categoria,
                            "reservas" to it.total,
                            "satisfeitas" to it.satisfeitas,
                            "expiradas" to it.expiradas,
                            "canceladas" to it.canceladas,
                            "em_espera" to it.emEspera,
                            "nao_satisfeitas" to it.expiradas + it.canceladas,
                        )
                    }.sortedWith(
                        compareByDescending<Map<String, Any?>> { it["nao_satisfeitas"] as Long }.thenBy {
                            it["categoria"] as String
                        },
                    ),
            grafico = DTOGrafico("categoria", "nao_satisfeitas"),
            semDados = total == 0L,
        )
    }

    private fun atrasos(
        inicio: LocalDate,
        fim: LocalDate,
    ): DTORelatorio {
        val linhas = repositorio.atrasos(inicio, fim, LocalDate.now(relogio))
        val comPrazo = linhas.sumOf { it.comPrazo }
        val atrasados = linhas.sumOf { it.atrasados }
        val diasTotais = linhas.sumOf { (it.diasMedios ?: 0.0) * it.atrasados }
        return DTORelatorio(
            tipo = TipoRelatorio.ATRASOS,
            inicio = inicio,
            fim = fim,
            indicadores =
                listOf(
                    DTOIndicador("com_prazo", comPrazo.toDouble(), Formato.INTEIRO),
                    DTOIndicador("atrasados", atrasados.toDouble(), Formato.INTEIRO),
                    DTOIndicador("percentagem_atrasos", razao(atrasados, comPrazo), Formato.PERCENTAGEM),
                    DTOIndicador(
                        "dias_medios",
                        if (atrasados == 0L) null else arredondar(diasTotais / atrasados),
                        Formato.DIAS,
                    ),
                ),
            colunas = listOf("mes", "com_prazo", "atrasados", "percentagem_atrasos", "dias_medios"),
            formatos =
                mapOf(
                    "com_prazo" to Formato.INTEIRO,
                    "atrasados" to Formato.INTEIRO,
                    "percentagem_atrasos" to Formato.PERCENTAGEM,
                    "dias_medios" to Formato.DIAS,
                ),
            linhas =
                linhas.map {
                    mapOf(
                        "mes" to it.mes.toString().take(7),
                        "com_prazo" to it.comPrazo,
                        "atrasados" to it.atrasados,
                        "percentagem_atrasos" to razao(it.atrasados, it.comPrazo),
                        "dias_medios" to it.diasMedios?.let(::arredondar),
                    )
                },
            grafico = DTOGrafico("mes", "atrasados"),
            semDados = comPrazo == 0L,
        )
    }

    private fun razao(
        a: Long,
        b: Long,
    ) = if (b == 0L) null else arredondar(a.toDouble() / b, 4)

    private fun arredondar(
        valor: Double,
        casas: Int = 1,
    ) = valor.toBigDecimal().setScale(casas, RoundingMode.HALF_UP).toDouble()

    companion object {
        const val TOP = 10
        const val PERIODO_MAXIMO_DIAS = 3660L
    }
}
