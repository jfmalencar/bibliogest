import { api } from '@/shared/services/http/client';
import { rotas } from '@/shared/services/http/rotas';

import type { ServicoContas } from './contas.types';

export const contasApi: ServicoContas = {
  emitirCodigo: () => api.post(rotas.codigosAutorizacao),
  registarConta: (dados) => api.post(rotas.contas, dados),
};
