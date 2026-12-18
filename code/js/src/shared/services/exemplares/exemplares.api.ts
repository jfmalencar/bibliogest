import { api } from '@/shared/services/http/client';
import { rotas } from '@/shared/services/http/rotas';

import type { ServicoExemplares } from './exemplares.types';

export const exemplaresApi: ServicoExemplares = {
  obterFicha: (idExemplar) => api.get(rotas.exemplar(idExemplar)),
  alterarEstado: (idExemplar, novoEstado, justificacao) =>
    api.post(rotas.estadoExemplar(idExemplar), { novoEstado, justificacao }),
};
