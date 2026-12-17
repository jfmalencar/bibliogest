package pt.isel.bibliogest

import java.net.CookieManager
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpRequest.BodyPublishers
import java.net.http.HttpResponse
import java.net.http.HttpResponse.BodyHandlers

/** Faz pedidos como um navegador: guarda os cookies e devolve o token CSRF no cabeçalho. */
class ClienteHttp(
    private val porta: Int,
) {
    private val cookies = CookieManager()
    private val http = HttpClient.newBuilder().cookieHandler(cookies).build()

    fun cookie(nome: String): String? =
        cookies.cookieStore.cookies
            .firstOrNull { it.name == nome }
            ?.value

    fun get(caminho: String) = enviar("GET", caminho)

    fun post(
        caminho: String,
        json: String,
    ) = enviar("POST", caminho, json)

    fun delete(caminho: String) = enviar("DELETE", caminho)

    fun enviar(
        metodo: String,
        caminho: String,
        json: String? = null,
        comCsrf: Boolean = true,
    ): HttpResponse<String> {
        val corpo = if (json == null) BodyPublishers.noBody() else BodyPublishers.ofString(json)
        val pedido =
            HttpRequest
                .newBuilder(URI("http://localhost:$porta$caminho"))
                .method(metodo, corpo)
                .header("Content-Type", "application/json")
        cookie("XSRF-TOKEN")?.takeIf { comCsrf }?.let { pedido.header("X-XSRF-TOKEN", it) }
        return http.send(pedido.build(), BodyHandlers.ofString())
    }

    /** Tal como o frontend, pergunta primeiro pela sessão e assim recebe o token CSRF. */
    fun entrar(
        nomeUtilizador: String,
        palavraPasse: String = "biblioteca",
    ): HttpResponse<String> {
        get("/api/sessao")
        return post("/api/sessao", """{"nomeUtilizador":"$nomeUtilizador","palavraPasse":"$palavraPasse"}""")
    }
}
