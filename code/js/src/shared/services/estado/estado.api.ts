import { api } from '@/shared/services/http/client';
import { rotas } from '@/shared/services/http/rotas';

import type { EstadoServico, ServicoEstado } from './estado.types';

export const estadoApi: ServicoEstado = {
  async obter() {
    const resultado = await api.get<EstadoServico>(rotas.estado);
    if (!resultado.success) throw new Error(resultado.erro.codigo);
    return resultado.data;
  },
};
