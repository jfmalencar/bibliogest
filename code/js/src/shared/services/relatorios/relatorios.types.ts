import type { ApiResult } from '@/shared/services/http/client';

/** O nome de cada relatório no endereço da API (UC10, passo 2). */
export type TipoRelatorio = 'rotacao' | 'obras-mais-requisitadas' | 'reservas-nao-satisfeitas' | 'atrasos';

export const tiposRelatorio: TipoRelatorio[] = ['rotacao', 'obras-mais-requisitadas', 'reservas-nao-satisfeitas', 'atrasos'];

export type Formato = 'INTEIRO' | 'DECIMAL' | 'PERCENTAGEM' | 'DIAS';

export type DTOIndicador = { chave: string; valor: number | null; formato: Formato };

/** As colunas são chaves que a página traduz; [grafico] diz que colunas dão o rótulo e o valor das barras. */
export type DTORelatorio = {
  tipo: string;
  /** AAAA-MM-DD. */
  inicio: string;
  fim: string;
  indicadores: DTOIndicador[];
  colunas: string[];
  formatos: Record<string, Formato>;
  linhas: Record<string, string | number | null>[];
  grafico: { rotulo: string; valor: string } | null;
  semDados: boolean;
};

export type FicheiroCsv = { nome: string; conteudo: Blob };

/** ClienteApiRelatorios, na Arquitetura (figura 5.1). */
export type ServicoRelatorios = {
  gerar: (tipo: TipoRelatorio, inicio: string, fim: string) => Promise<ApiResult<DTORelatorio>>;
  exportarCsv: (tipo: TipoRelatorio, inicio: string, fim: string, idioma: string) => Promise<ApiResult<FicheiroCsv>>;
};
