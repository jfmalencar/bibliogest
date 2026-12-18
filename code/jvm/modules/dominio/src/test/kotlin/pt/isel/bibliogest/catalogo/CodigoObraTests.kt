package pt.isel.bibliogest.catalogo

import pt.isel.bibliogest.catalogo.dominio.CodigoInvalidoException
import pt.isel.bibliogest.catalogo.dominio.CodigoObra
import pt.isel.bibliogest.catalogo.dominio.TipoObra.LIVRO
import pt.isel.bibliogest.catalogo.dominio.TipoObra.REVISTA
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class CodigoObraTests {
    @Test
    fun `aceita ISBN-13 e ISBN-10 com hifenes e espacos e guarda-os sem eles`() {
        assertEquals("9789720049575", CodigoObra.normalizar(LIVRO, "978-972-0-04957-5"))
        assertEquals("972004957X", CodigoObra.normalizar(LIVRO, " 972 004 957 x "))
    }

    @Test
    fun `aceita ISSN com o digito de controlo X`() {
        assertEquals("1000002X", CodigoObra.normalizar(REVISTA, "1000-002x"))
        assertEquals("08721955", CodigoObra.normalizar(REVISTA, "0872-1955"))
    }

    @Test
    fun `recusa codigos com o digito de controlo errado ou o comprimento errado`() {
        for (codigo in listOf("9789720049576", "9729720049", "12345", "", "abc")) {
            assertFailsWith<CodigoInvalidoException>(codigo) { CodigoObra.normalizar(LIVRO, codigo) }
        }
        for (codigo in listOf("0872-1956", "0872195", "087219555")) {
            assertFailsWith<CodigoInvalidoException>(codigo) { CodigoObra.normalizar(REVISTA, codigo) }
        }
    }

    @Test
    fun `um ISSN nao e aceite como ISBN nem o contrario`() {
        assertFailsWith<CodigoInvalidoException> { CodigoObra.normalizar(LIVRO, "08721955") }
        assertFailsWith<CodigoInvalidoException> { CodigoObra.normalizar(REVISTA, "9789720049575") }
    }

    @Test
    fun `so texto com forma de codigo e candidato a pesquisa por codigo`() {
        assertEquals("9789720049575", CodigoObra.candidato("978-972-0-04957-5"))
        assertEquals("1000002X", CodigoObra.candidato("1000-002x"))
        assertNull(CodigoObra.candidato("Os Maias"))
        assertNull(CodigoObra.candidato("1984"))
    }
}
