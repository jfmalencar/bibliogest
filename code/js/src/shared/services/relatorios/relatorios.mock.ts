import type { ApiResult } from '@/shared/services/http/client';
import { contaSimuladaAtual } from '@/shared/services/sessao/sessao.mock';

import { inicioDosDados, relatoriosExemplo } from './relatorios.fixtures';
import type { DTORelatorio, ServicoRelatorios, TipoRelatorio } from './relatorios.types';

// Simulador da API (Arquitetura, secção 5.5). Os números são fixos; o que o simulador reproduz são as regras
// do ServicoRelatorios: só o Gestor, período válido, ausência de dados (4a) e o formato do CSV.

const recusa = <T>(codigo: string, estado: number, campos?: string[]): ApiResult<T> =>
  ({ success: false, erro: { codigo, estado, campos } });

const verificar = (inicio: string, fim: string): ApiResult<never> | null => {
  const conta = contaSimuladaAtual();
  if (!conta) return recusa('SESSAO_NECESSARIA', 401);
  if (conta.perfil !== 'GESTOR') return recusa('ACESSO_NEGADO', 403);
  if (!/^\d{4}-\d{2}-\d{2}$/.test(inicio) || !/^\d{4}-\d{2}-\d{2}$/.test(fim)) return recusa('DADOS_INVALIDOS', 400);
  if (fim < inicio) return recusa('PERIODO_INVALIDO', 422, ['inicio', 'fim']);
  return null;
};

const gerar = (tipo: TipoRelatorio, inicio: string, fim: string): DTORelatorio => {
  const exemplo = relatoriosExemplo[tipo];
  const semDados = fim < inicioDosDados;
  return {
    ...exemplo,
    indicadores: semDados ? exemplo.indicadores.map((i) => ({ ...i, valor: i.formato === 'INTEIRO' ? 0 : null })) : exemplo.indicadores,
    linhas: semDados ? [] : exemplo.linhas,
    tipo, inicio, fim, semDados,
  };
};

/** O mesmo formato do ExportadorCsv do backend, com cabeçalhos pelas chaves. */
const csv = (relatorio: DTORelatorio, idioma: string) => {
  const [separador, decimal] = idioma === 'en' ? [',', '.'] : [';', ','];
  const celula = (valor: unknown) => {
    const texto = typeof valor === 'number' ? String(valor).replace('.', decimal) : String(valor ?? '');
    return texto.includes(separador) || /["\r\n]/.test(texto) ? `"${texto.replaceAll('"', '""')}"` : texto;
  };
  const linhas = [relatorio.colunas, ...relatorio.linhas.map((l) => relatorio.colunas.map((c) => l[c]))];
  return `\uFEFF${linhas.map((l) => l.map(celula).join(separador)).join('\r\n')}\r\n`;
};

export const relatoriosMock: ServicoRelatorios = {
  gerar: async (tipo, inicio, fim) => verificar(inicio, fim) ?? { success: true, data: gerar(tipo, inicio, fim) },

  exportarCsv: async (tipo, inicio, fim, idioma) => {
    const recusado = verificar(inicio, fim);
    if (recusado) return recusa('EXPORTACAO_FALHOU', recusado.success ? 0 : recusado.erro.estado);
    const conteudo = new Blob([csv(gerar(tipo, inicio, fim), idioma)], { type: 'text/csv;charset=utf-8' });
    return { success: true, data: { nome: `bibliogest-${tipo}-${inicio}-a-${fim}.csv`, conteudo } };
  },
};
