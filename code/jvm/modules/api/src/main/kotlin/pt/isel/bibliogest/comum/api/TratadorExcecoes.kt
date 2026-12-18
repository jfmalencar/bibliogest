package pt.isel.bibliogest.comum.api

import org.slf4j.LoggerFactory
import org.springframework.dao.ConcurrencyFailureException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import pt.isel.bibliogest.comum.dominio.Categoria
import pt.isel.bibliogest.comum.dominio.RegraNegocioException

/** Converte as recusas em respostas com o corpo [DTOErro] (Arquitetura, secção 5.3.3). */
@RestControllerAdvice
class TratadorExcecoes {
    private val registo = LoggerFactory.getLogger(TratadorExcecoes::class.java)

    @ExceptionHandler
    fun tratarRegraNegocio(e: RegraNegocioException): ResponseEntity<DTOErro> {
        val estado =
            when (e.categoria) {
                Categoria.INEXISTENTE -> HttpStatus.NOT_FOUND
                Categoria.CONFLITO -> HttpStatus.CONFLICT
                Categoria.REGRA_NAO_CUMPRIDA -> HttpStatus.UNPROCESSABLE_ENTITY
            }
        return ResponseEntity.status(estado).body(DTOErro(e.codigo, e.message ?: e.codigo, e.campos))
    }

    /**
     * Outra operação alterou os mesmos dados ao mesmo tempo: o bloqueio otimista falhou ou um índice único
     * recusou o registo (RS09). Nada foi guardado e o utilizador pode repetir.
     */
    @ExceptionHandler(ConcurrencyFailureException::class, DataIntegrityViolationException::class)
    fun tratarConflito(e: Exception): ResponseEntity<DTOErro> {
        registo.info("Conflito entre operações simultâneas: {}", e.message)
        return ResponseEntity
            .status(HttpStatus.CONFLICT)
            .body(DTOErro("CONFLITO", "Os dados foram alterados por outra operação. Tente novamente."))
    }

    @ExceptionHandler(
        HttpMessageNotReadableException::class,
        MethodArgumentTypeMismatchException::class,
        MissingServletRequestParameterException::class,
    )
    fun tratarDadosInvalidos(e: Exception) =
        ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(DTOErro("DADOS_INVALIDOS", "O pedido não tem os dados esperados"))
}
