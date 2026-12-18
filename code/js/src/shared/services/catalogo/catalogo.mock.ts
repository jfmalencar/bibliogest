import type { ApiResult } from '@/shared/services/http/client';
import { candidatoCodigo, normalizarCodigo, normalizarTexto } from '@/shared/utils/codigos';

import { obrasIniciais } from './catalogo.fixtures';
import { tamanhoPagina, type DTOObra, type DTOObraConsulta, type ServicoCatalogo } from './catalogo.types';

// Simulador da API (Arquitetura, secção 5.5), com as mesmas regras do backend sobre dados em memória.
// Os dados voltam ao início sempre que a página é recarregada.
const obras = obrasIniciais();
let proximoExemplar = Math.max(...obras.flatMap((o) => o.exemplares.map((e) => e.idExemplar))) + 1;

const erro = <T>(codigo: string, estado: number): ApiResult<T> => ({ success: false, erro: { codigo, estado } });
const ok = <T>(data: T): ApiResult<T> => ({ success: true, data });

const paraConsulta = ({ exemplares, ...dados }: DTOObra): DTOObraConsulta => ({
  ...dados,
  existemExemplaresLivres: exemplares.some((e) => e.estadoOperacional === 'DISPONIVEL'),
});

const copia = (obra: DTOObra): DTOObra => ({ ...obra, exemplares: obra.exemplares.map((e) => ({ ...e })) });

const textoValido = (valor: string, maximo: number) => valor.trim().length > 0 && valor.trim().length <= maximo;

const novosExemplares = (localizacoes: string[]) =>
  localizacoes.map((l) => ({ idExemplar: proximoExemplar++, localizacaoEstante: l.trim(), estadoOperacional: 'DISPONIVEL' as const }));

const localizacoesValidas = (localizacoes: string[]) =>
  localizacoes.length > 0 && localizacoes.length <= 50 && localizacoes.every((l) => textoValido(l, 100));

export const catalogoMock: ServicoCatalogo = {
  pesquisar: async ({ texto, categoria, soDisponiveis, pagina }) => {
    const palavras = normalizarTexto(texto).split(/\s+/).filter(Boolean).slice(0, 10);
    const codigo = candidatoCodigo(texto);
    const encontradas = obras
      .filter((o) => {
        const alvo = normalizarTexto(`${o.nomeObra} ${o.autor} ${o.editora} ${o.categoria}`);
        const porTexto = palavras.length > 0 && palavras.every((p) => alvo.includes(p));
        return (palavras.length === 0 && !codigo) || porTexto || o.codigo === codigo;
      })
      .filter((o) => !categoria || o.categoria === categoria)
      .map(paraConsulta)
      .filter((o) => !soDisponiveis || o.existemExemplaresLivres)
      .sort((a, b) => a.nomeObra.localeCompare(b.nomeObra) || (a.volume ?? 0) - (b.volume ?? 0) ||
        (a.numero ?? 0) - (b.numero ?? 0) || a.idObra - b.idObra);
    return ok({
      itens: encontradas.slice(pagina * tamanhoPagina, (pagina + 1) * tamanhoPagina),
      pagina,
      tamanho: tamanhoPagina,
      total: encontradas.length,
    });
  },

  obterFicha: async (idObra) => {
    const obra = obras.find((o) => o.idObra === idObra);
    return obra ? ok(paraConsulta(obra)) : erro('OBRA_INEXISTENTE', 404);
  },

  categorias: async () => ok([...new Set(obras.map((o) => o.categoria))].sort()),

  verificarCodigo: async (tipo, texto) => {
    const codigo = normalizarCodigo(tipo, texto);
    if (!codigo) return erro('CODIGO_INVALIDO', 422);
    const registadas = obras
      .filter((o) => o.tipo === tipo && o.codigo === codigo)
      .sort((a, b) => (a.volume ?? 0) - (b.volume ?? 0) || (a.numero ?? 0) - (b.numero ?? 0));
    return ok({ tipo, codigo, obras: registadas.map(copia) });
  },

  catalogarObra: async (dados) => {
    const codigo = normalizarCodigo(dados.tipo, dados.codigo);
    if (!codigo) return erro('CODIGO_INVALIDO', 422);
    const anoMaximo = new Date().getFullYear() + 1;
    const valido =
      localizacoesValidas(dados.exemplares) && textoValido(dados.nomeObra, 500) && textoValido(dados.autor, 300) &&
      textoValido(dados.editora, 200) && textoValido(dados.categoria, 100) &&
      dados.anoPublicacao >= 1450 && dados.anoPublicacao <= anoMaximo &&
      (dados.tipo === 'LIVRO' || (Number(dados.volume) > 0 && Number(dados.numero) > 0)) &&
      (!dados.capa?.trim() || /^https?:\/\/[^\s/]+/.test(dados.capa.trim()));
    if (!valido) return erro('DADOS_OBRA_INVALIDOS', 422);

    const repetida = obras.some((o) => o.tipo === dados.tipo && o.codigo === codigo &&
      (dados.tipo === 'LIVRO' || (o.volume === dados.volume && o.numero === dados.numero)));
    if (repetida) return erro('OBRA_JA_REGISTADA', 409);

    const obra: DTOObra = {
      idObra: Math.max(...obras.map((o) => o.idObra)) + 1,
      tipo: dados.tipo,
      codigo,
      nomeObra: dados.nomeObra.trim(),
      autor: dados.autor.trim(),
      editora: dados.editora.trim(),
      anoPublicacao: dados.anoPublicacao,
      categoria: dados.categoria.trim(),
      capa: dados.capa?.trim() || null,
      edicao: dados.tipo === 'LIVRO' ? dados.edicao?.trim() || null : null,
      volume: dados.tipo === 'REVISTA' ? dados.volume : null,
      numero: dados.tipo === 'REVISTA' ? dados.numero : null,
      exemplares: novosExemplares(dados.exemplares),
    };
    obras.push(obra);
    return ok(copia(obra));
  },

  adicionarExemplares: async (idObra, localizacoes) => {
    if (!localizacoesValidas(localizacoes)) return erro('DADOS_OBRA_INVALIDOS', 422);
    const obra = obras.find((o) => o.idObra === idObra);
    if (!obra) return erro('OBRA_INEXISTENTE', 404);
    obra.exemplares.push(...novosExemplares(localizacoes));
    return ok(copia(obra));
  },
};
