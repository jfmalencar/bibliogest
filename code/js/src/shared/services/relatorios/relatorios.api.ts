import { api } from '@/shared/services/http/client';
import { rotas } from '@/shared/services/http/rotas';

import type { ServicoRelatorios } from './relatorios.types';

const parametros = (inicio: string, fim: string) => new URLSearchParams({ inicio, fim });

export const relatoriosApi: ServicoRelatorios = {
  gerar: (tipo, inicio, fim) => api.get(`${rotas.relatorio(tipo)}?${parametros(inicio, fim)}`),

  /** UC10, passo 6. Qualquer falha é o cenário 6a: o relatório continua no ecrã. */
  exportarCsv: async (tipo, inicio, fim, idioma) => {
    try {
      const query = parametros(inicio, fim);
      query.set('idioma', idioma);
      const resposta = await fetch(`${rotas.relatorioCsv(tipo)}?${query}`, { credentials: 'same-origin' });
      if (!resposta.ok) return { success: false, erro: { codigo: 'EXPORTACAO_FALHOU', estado: resposta.status } };
      const nome = /filename="?([^";]+)"?/.exec(resposta.headers.get('Content-Disposition') ?? '')?.[1]
        ?? `bibliogest-${tipo}.csv`;
      return { success: true, data: { nome, conteudo: await resposta.blob() } };
    } catch {
      return { success: false, erro: { codigo: 'EXPORTACAO_FALHOU', estado: 0 } };
    }
  },
};
