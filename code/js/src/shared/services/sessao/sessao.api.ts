import { api } from '@/shared/services/http/client';
import { rotas } from '@/shared/services/http/rotas';

import type { ServicoSessao } from './sessao.types';

export const sessaoApi: ServicoSessao = {
  obter: () => api.get(rotas.sessao),
  iniciar: (nomeUtilizador, palavraPasse) => api.post(rotas.sessao, { nomeUtilizador, palavraPasse }),
  terminar: () => api.remove(rotas.sessao),
};
