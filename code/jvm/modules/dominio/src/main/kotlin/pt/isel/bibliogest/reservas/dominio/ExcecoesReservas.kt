package pt.isel.bibliogest.reservas.dominio

import pt.isel.bibliogest.comum.dominio.Categoria
import pt.isel.bibliogest.comum.dominio.RegraNegocioException

/** UC03, cenário 2a: só se reserva uma obra sem exemplares disponíveis. */
class ObraDisponivelException :
    RegraNegocioException(
        "OBRA_DISPONIVEL",
        Categoria.CONFLITO,
        "A obra tem exemplares disponíveis para empréstimo, por isso não pode ser reservada",
    )

/** UC03, cenário 3a. */
class ReservaDuplicadaException :
    RegraNegocioException("RESERVA_DUPLICADA", Categoria.CONFLITO, "Já existe uma reserva ativa desta obra")

/** Também quando a reserva é de outro requisitante: não se revela que existe. */
class ReservaInexistenteException :
    RegraNegocioException("RESERVA_INEXISTENTE", Categoria.INEXISTENTE, "A reserva não existe")
