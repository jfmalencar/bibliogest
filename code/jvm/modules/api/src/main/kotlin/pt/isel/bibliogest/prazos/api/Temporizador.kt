package pt.isel.bibliogest.prazos.api

import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import pt.isel.bibliogest.prazos.dominio.ServicoPrazos
import java.time.Clock
import java.time.LocalDateTime

/**
 * Temporizador do mecanismo de Verificação de Prazos (Arquitetura, figura 4.4). Por omissão corre de hora a
 * hora, aos 5 minutos; a expressão está em bibliogest.prazos.cron e "-" desliga-o (como nos testes).
 */
@Component
class Temporizador(
    private val servico: ServicoPrazos,
    private val relogio: Clock,
) {
    private val registo = LoggerFactory.getLogger(Temporizador::class.java)

    @Scheduled(cron = "\${bibliogest.prazos.cron}", zone = "Europe/Lisbon")
    fun verificarPrazos() {
        val agora = LocalDateTime.now(relogio)
        val atrasos = servico.verificarAtrasos(agora)
        val expiradas = servico.verificarReservasExpiradas(agora)
        if (atrasos + expiradas > 0) {
            registo.info("Verificação de prazos: {} empréstimos em atraso, {} reservas expiradas", atrasos, expiradas)
        }
    }
}
