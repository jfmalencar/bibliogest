import type { ApiResult } from '@/shared/services/http/client';
import type { EstadoOperacional } from '@/shared/services/emprestimos/emprestimos.types';

export type TipoObra = 'LIVRO' | 'REVISTA';

type DadosBibliograficos = {
  idObra: number;
  tipo: TipoObra;
  /** ISBN ou ISSN, sem hífenes. */
  codigo: string;
  nomeObra: string;
  autor: string;
  editora: string;
  anoPublicacao: number;
  categoria: string;
  capa: string | null;
  edicao: string | null;
  volume: number | null;
  numero: number | null;
};

/** UC05: o catálogo público diz se há exemplares livres, sem os identificar. */
export type DTOObraConsulta = DadosBibliograficos & { existemExemplaresLivres: boolean };

export type DTOExemplar = { idExemplar: number; localizacaoEstante: string; estadoOperacional: EstadoOperacional };

/** UC04: a obra vista pelo Bibliotecário, com os exemplares. */
export type DTOObra = DadosBibliograficos & { exemplares: DTOExemplar[] };

export type DTOVerificacaoCodigo = { tipo: TipoObra; codigo: string; obras: DTOObra[] };

export type DTONovaObra = {
  tipo: TipoObra;
  codigo: string;
  nomeObra: string;
  autor: string;
  editora: string;
  anoPublicacao: number;
  categoria: string;
  capa: string | null;
  edicao: string | null;
  volume: number | null;
  numero: number | null;
  /** Uma localização na estante por exemplar. */
  exemplares: string[];
};

export type DTOPagina<T> = { itens: T[]; pagina: number; tamanho: number; total: number };

export type CriteriosPesquisa = {
  texto: string;
  categoria: string;
  soDisponiveis: boolean;
  /** Começa em 0. */
  pagina: number;
};

export const tamanhoPagina = 20;

/** ClienteApiCatalogo, na Arquitetura (figura 5.1). */
export type ServicoCatalogo = {
  pesquisar: (criterios: CriteriosPesquisa) => Promise<ApiResult<DTOPagina<DTOObraConsulta>>>;
  obterFicha: (idObra: number) => Promise<ApiResult<DTOObraConsulta>>;
  categorias: () => Promise<ApiResult<string[]>>;
  verificarCodigo: (tipo: TipoObra, codigo: string) => Promise<ApiResult<DTOVerificacaoCodigo>>;
  catalogarObra: (dados: DTONovaObra) => Promise<ApiResult<DTOObra>>;
  adicionarExemplares: (idObra: number, localizacoes: string[]) => Promise<ApiResult<DTOObra>>;
};
