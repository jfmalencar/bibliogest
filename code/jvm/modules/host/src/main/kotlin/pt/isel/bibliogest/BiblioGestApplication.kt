package pt.isel.bibliogest

import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.context.annotation.Bean
import org.springframework.scheduling.annotation.EnableScheduling
import pt.isel.bibliogest.comum.dominio.RegrasBiblioteca
import java.time.Clock
import java.time.ZoneId

/** O agendamento liga o Temporizador da verificação de prazos. */
@SpringBootApplication
@EnableScheduling
class BiblioGestApplication {
    /** Os serviços usam este relógio, para os testes poderem fixar a data. */
    @Bean
    fun relogio(): Clock = Clock.system(ZoneId.of("Europe/Lisbon"))

    @Bean
    fun regrasBiblioteca(
        @Value("\${bibliogest.prazo-emprestimo-dias}") prazoEmprestimoDias: Int,
        @Value("\${bibliogest.limite-emprestimos}") limiteEmprestimos: Int,
        @Value("\${bibliogest.prazo-levantamento-dias}") prazoLevantamentoDias: Int,
    ) = RegrasBiblioteca(prazoEmprestimoDias, limiteEmprestimos, prazoLevantamentoDias)
}

fun main(args: Array<String>) {
    runApplication<BiblioGestApplication>(*args)
}
