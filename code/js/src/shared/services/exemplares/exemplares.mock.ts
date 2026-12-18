import { obrasIniciais } from '@/shared/services/catalogo/catalogo.fixtures';
import { estadoSimulado } from '@/shared/services/emprestimos/emprestimos.mock';
import type { EstadoOperacional } from '@/shared/services/emprestimos/emprestimos.types';
import type { ApiResult, ErroApi } from '@/shared/services/http/client';
import { contaSimuladaAtual } from '@/shared/services/sessao/sessao.mock';

import type { DTOAlteracaoEstado, DTOFichaExemplar, ServicoExemplares } from './exemplares.types';

// Simulador da API (Arquitetura, secção 5.5), com as regras do ServicoGestaoExemplares. Usa os mesmos
// exemplares e reservas do simulador dos empréstimos, como no backend usam a mesma base de dados.
const { exemplares, reservas, requisitantes } = estadoSimulado;
const obras = obrasIniciais();
const historicos = new Map<number, DTOAlteracaoEstado[]>();

const erro = <T>(codigo: string, estado: number, campos?: string[]): ApiResult<T> =>
  ({ success: false, erro: { codigo, estado, campos } });

/** A tabela de transições do Exemplar (Arquitetura, tabela 3.1), na parte que cabe ao UC09. */
const permitidos = (estado: EstadoOperacional): EstadoOperacional[] =>
  estado === 'DISPONIVEL' ? ['EM_MANUTENCAO', 'PERDIDO'] : estado === 'EM_MANUTENCAO' ? ['DISPONIVEL', 'PERDIDO'] : [];

const agora = () => {
  const d = new Date();
  const dois = (n: number) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${dois(d.getMonth() + 1)}-${dois(d.getDate())}T${dois(d.getHours())}:${dois(d.getMinutes())}:00`;
};

const ficha = (idExemplar: number): DTOFichaExemplar | null => {
  const exemplar = exemplares.find((e) => e.id === idExemplar);
  if (!exemplar) return null;
  const obra = obras.find((o) => o.nomeObra === exemplar.obra);
  return {
    idExemplar,
    idObra: obra?.idObra ?? 0,
    nomeObra: exemplar.obra,
    localizacaoEstante: obra?.exemplares.find((e) => e.idExemplar === idExemplar)?.localizacaoEstante ?? '',
    estadoOperacional: exemplar.estado,
    estadoConservacao: exemplar.danificado ? 'DANIFICADO' : 'BOM_ESTADO',
    estadosPermitidos: permitidos(exemplar.estado),
    historico: historicos.get(idExemplar) ?? [],
  };
};

const bibliotecario = (): { nome: string } | { recusa: ErroApi } => {
  const conta = contaSimuladaAtual();
  if (!conta) return { recusa: { codigo: 'SESSAO_NECESSARIA', estado: 401 } };
  if (conta.perfil !== 'BIBLIOTECARIO') return { recusa: { codigo: 'ACESSO_NEGADO', estado: 403 } };
  return { nome: conta.nome };
};

export const exemplaresMock: ServicoExemplares = {
  obterFicha: async (idExemplar) => {
    const quem = bibliotecario();
    if ('recusa' in quem) return { success: false, erro: quem.recusa };
    const dados = ficha(idExemplar);
    return dados ? { success: true, data: dados } : erro('EXEMPLAR_INEXISTENTE', 404);
  },

  alterarEstado: async (idExemplar, novoEstado, justificacao) => {
    const quem = bibliotecario();
    if ('recusa' in quem) return { success: false, erro: quem.recusa };
    const texto = justificacao.trim();
    if (!texto || texto.length > 500) return erro('JUSTIFICACAO_OBRIGATORIA', 422, ['justificacao']);
    const exemplar = exemplares.find((e) => e.id === idExemplar);
    if (!exemplar) return erro('EXEMPLAR_INEXISTENTE', 404);
    if (exemplar.estado === 'EMPRESTADO') return erro('EXEMPLAR_EMPRESTADO', 409);
    if (!permitidos(exemplar.estado).includes(novoEstado)) return erro('TRANSICAO_INVALIDA', 409);

    const anterior = exemplar.estado;
    if (novoEstado === 'DISPONIVEL') {
      // Cenário 5a: reparado, e o UC06 decide se fica disponível ou para a reserva seguinte.
      exemplar.danificado = false;
      const ativas = new Set(requisitantes.filter((r) => !r.suspensa).map((r) => r.id));
      const seguinte = reservas
        .filter((r) => r.obra === exemplar.obra && r.estado === 'PENDENTE' && ativas.has(r.idRequisitante))
        .sort((a, b) => b.diasDesdeReserva - a.diasDesdeReserva || a.id - b.id)[0];
      if (seguinte) Object.assign(seguinte, { estado: 'AGUARDANDO_LEVANTAMENTO', idExemplar });
      exemplar.estado = seguinte ? 'RESERVADO' : 'DISPONIVEL';
    } else {
      exemplar.estado = novoEstado;
    }
    historicos.set(idExemplar, [
      { data: agora(), estadoAnterior: anterior, estadoNovo: exemplar.estado, justificacao: texto, bibliotecario: quem.nome },
      ...(historicos.get(idExemplar) ?? []),
    ]);
    return { success: true, data: ficha(idExemplar)! };
  },
};
