import { api } from '@/shared/services/http/client';
import { rotas } from '@/shared/services/http/rotas';

import type { ServicoEmprestimos } from './emprestimos.types';

export const emprestimosApi: ServicoEmprestimos = {
  validarRequisitante: (numeroLeitor) => api.get(rotas.elegibilidade(numeroLeitor)),
  registarEmprestimo: (idRequisitante, idExemplar) => api.post(rotas.emprestimos, { idRequisitante, idExemplar }),
  registarDevolucao: (idExemplar, danificado) => api.post(rotas.devolucoes, { idExemplar, danificado }),
  listarMeusEmprestimos: () => api.get(rotas.emprestimosAtivos),
  consultarHistorico: (pagina) => api.get(`${rotas.historicoEmprestimos}?page=${pagina}&size=10`),
};
