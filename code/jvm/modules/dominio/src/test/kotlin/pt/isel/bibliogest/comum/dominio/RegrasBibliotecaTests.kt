package pt.isel.bibliogest.comum.dominio

import kotlin.test.Test
import kotlin.test.assertFailsWith

class RegrasBibliotecaTests {
    private val regras =
        RegrasBiblioteca(prazoEmprestimoDias = 15, limiteEmprestimos = 5, prazoLevantamentoDias = 3)

    @Test
    fun `recusa prazos e limites que nao sejam positivos`() {
        assertFailsWith<IllegalArgumentException> { regras.copy(prazoEmprestimoDias = 0) }
        assertFailsWith<IllegalArgumentException> { regras.copy(limiteEmprestimos = 0) }
        assertFailsWith<IllegalArgumentException> { regras.copy(prazoLevantamentoDias = -1) }
    }
}
