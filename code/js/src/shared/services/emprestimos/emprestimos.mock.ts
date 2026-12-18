import type { ApiResult, ErroApi } from '@/shared/services/http/client';

import {
  emprestimosIniciais,
  exemplaresIniciais,
  historicoInicial,
  limiteEmprestimos,
  prazoEmprestimoDias,
  requisitantesIniciais,
  reservasIniciais,
} from './emprestimos.fixtures';
import { obrasIniciais } from '@/shared/services/catalogo/catalogo.fixtures';
import { contaSimuladaAtual } from '@/shared/services/sessao/sessao.mock';

import type { DTOEmprestimoAtivo, DTOEmprestimoConcluido, ServicoEmprestimos } from './emprestimos.types';

// Simulador da API (Arquitetura, secção 5.5): aplica as mesmas regras do backend sobre dados em memória.
// Os dados voltam ao início sempre que a página é recarregada.
const requisitantes = requisitantesIniciais();
const exemplares = exemplaresIniciais();
const emprestimos = [
  ...emprestimosIniciais().map((e) => ({ ...e, ativo: true })),
  ...historicoInicial().map((e) => ({ ...e, ativo: false })),
];
const reservas = reservasIniciais().map((r) => ({
  ...r,
  estado: r.idExemplar === null ? 'PENDENTE' : 'AGUARDANDO_LEVANTAMENTO',
}));

const erro = <T>(codigo: string, estado: number): ApiResult<T> => ({ success: false, erro: { codigo, estado } });

const dataLocal = (diasDepoisDeHoje: number) => {
  const dia = new Date();
  dia.setDate(dia.getDate() + diasDepoisDeHoje);
  const dois = (n: number) => String(n).padStart(2, '0');
  return `${dia.getFullYear()}-${dois(dia.getMonth() + 1)}-${dois(dia.getDate())}`;
};

/** O estado partilhado com o simulador dos exemplares (UC09), como a base de dados no backend. */
export const estadoSimulado = { exemplares, reservas, requisitantes };

const obras = obrasIniciais();
const obraDe = (nomeObra: string) => obras.find((o) => o.nomeObra === nomeObra);

const dataHoraLocal = (diasDepoisDeHoje: number) => `${dataLocal(diasDepoisDeHoje)}T11:00:00`;

/** UC08: só os requisitantes têm área pessoal; os outros perfis recebem o mesmo 403 do backend. */
const requisitanteAtual = (): { id: number } | { recusa: ErroApi } => {
  const conta = contaSimuladaAtual();
  if (!conta) return { recusa: { codigo: 'SESSAO_NECESSARIA', estado: 401 } };
  if (conta.perfil !== 'REQUISITANTE') return { recusa: { codigo: 'ACESSO_NEGADO', estado: 403 } };
  return { id: conta.idUtilizador };
};

const ativosDe = (idRequisitante: number) =>
  emprestimos.filter((e) => e.ativo && e.idRequisitante === idRequisitante).length;

export const emprestimosMock: ServicoEmprestimos = {
  validarRequisitante: async (numeroLeitor) => {
    const r = requisitantes.find((x) => x.numeroLeitor === numeroLeitor.trim());
    if (!r) return erro('REQUISITANTE_INEXISTENTE', 404);
    if (r.suspensa) return erro('CONTA_INATIVA', 422);
    return {
      success: true,
      data: {
        idRequisitante: r.id,
        nome: r.nome,
        numeroLeitor: r.numeroLeitor,
        emprestimosAtivos: ativosDe(r.id),
        limiteEmprestimos,
      },
    };
  },

  registarEmprestimo: async (idRequisitante, idExemplar) => {
    const r = requisitantes.find((x) => x.id === idRequisitante);
    if (!r) return erro('REQUISITANTE_INEXISTENTE', 404);
    if (r.suspensa) return erro('CONTA_INATIVA', 422);
    const exemplar = exemplares.find((x) => x.id === idExemplar);
    if (!exemplar) return erro('EXEMPLAR_INEXISTENTE', 404);

    const reserva = reservas.find((x) => x.estado === 'AGUARDANDO_LEVANTAMENTO' && x.idExemplar === idExemplar);
    if (exemplar.estado === 'RESERVADO' && reserva?.idRequisitante !== idRequisitante) {
      return erro('EXEMPLAR_RESERVADO', 409);
    }
    if (exemplar.estado !== 'DISPONIVEL' && exemplar.estado !== 'RESERVADO') return erro('EXEMPLAR_INDISPONIVEL', 409);
    if (ativosDe(idRequisitante) >= limiteEmprestimos) return erro('LIMITE_EMPRESTIMOS', 422);

    exemplar.estado = 'EMPRESTADO';
    if (reserva) reserva.estado = 'CONCLUIDA';
    const emprestimo = { id: emprestimos.length + 1, idExemplar, idRequisitante, diasAteLimite: prazoEmprestimoDias, ativo: true };
    emprestimos.push(emprestimo);
    return {
      success: true,
      data: {
        idEmprestimo: emprestimo.id,
        idExemplar,
        nomeObra: exemplar.obra,
        nomeRequisitante: r.nome,
        dataLimiteDevolucao: dataLocal(prazoEmprestimoDias),
      },
    };
  },

  registarDevolucao: async (idExemplar, danificado) => {
    const exemplar = exemplares.find((x) => x.id === idExemplar);
    if (!exemplar) return erro('EXEMPLAR_INEXISTENTE', 404);
    const emprestimo = emprestimos.find((e) => e.ativo && e.idExemplar === idExemplar);
    if (!emprestimo) return erro('SEM_EMPRESTIMO_ATIVO', 409);

    emprestimo.ativo = false;
    emprestimo.diasDesdeDevolucao = 0;
    const diasAtraso = Math.max(0, -emprestimo.diasAteLimite);
    const ativas = new Set(requisitantes.filter((r) => !r.suspensa).map((r) => r.id));
    const fila = reservas
      .filter((r) => r.obra === exemplar.obra && r.estado === 'PENDENTE' && ativas.has(r.idRequisitante))
      .sort((a, b) => b.diasDesdeReserva - a.diasDesdeReserva || a.id - b.id);

    if (danificado) {
      exemplar.estado = 'EM_MANUTENCAO';
      exemplar.danificado = true;
    } else if (fila.length > 0) {
      Object.assign(fila[0], { estado: 'AGUARDANDO_LEVANTAMENTO', idExemplar });
      exemplar.estado = 'RESERVADO';
    } else {
      exemplar.estado = 'DISPONIVEL';
    }

    return {
      success: true,
      data: {
        idEmprestimo: emprestimo.id,
        idExemplar,
        nomeObra: exemplar.obra,
        atraso: diasAtraso > 0,
        diasAtraso,
        destinoExemplar: exemplar.estado,
      },
    };
  },

  listarMeusEmprestimos: async () => {
    const quem = requisitanteAtual();
    if ('recusa' in quem) return { success: false, erro: quem.recusa };
    const ativos = emprestimos
      .filter((e) => e.ativo && e.idRequisitante === quem.id)
      .sort((a, b) => a.diasAteLimite - b.diasAteLimite || a.id - b.id);
    return {
      success: true,
      data: ativos.map((e): DTOEmprestimoAtivo => {
        const nome = exemplares.find((x) => x.id === e.idExemplar)?.obra ?? '';
        const obra = obraDe(nome);
        return {
          idEmprestimo: e.id, idObra: obra?.idObra ?? 0, nomeObra: nome, tipoObra: obra?.tipo ?? 'LIVRO', capa: obra?.capa ?? null,
          dataEmprestimo: dataLocal(e.diasAteLimite - prazoEmprestimoDias), dataLimiteDevolucao: dataLocal(e.diasAteLimite),
          atrasado: e.diasAteLimite < 0, diasAtraso: Math.max(0, -e.diasAteLimite),
        };
      }),
    };
  },

  consultarHistorico: async (pagina) => {
    const quem = requisitanteAtual();
    if ('recusa' in quem) return { success: false, erro: quem.recusa };
    const concluidos = emprestimos
      .filter((e) => !e.ativo && e.idRequisitante === quem.id)
      .sort((a, b) => (a.diasDesdeDevolucao ?? 0) - (b.diasDesdeDevolucao ?? 0) || b.id - a.id);
    const tamanho = 10;
    return {
      success: true,
      data: {
        itens: concluidos.slice(pagina * tamanho, (pagina + 1) * tamanho).map((e): DTOEmprestimoConcluido => {
          const nome = exemplares.find((x) => x.id === e.idExemplar)?.obra ?? '';
          const obra = obraDe(nome);
          const devolvido = -(e.diasDesdeDevolucao ?? 0);
          return {
            idEmprestimo: e.id, idObra: obra?.idObra ?? 0, nomeObra: nome, tipoObra: obra?.tipo ?? 'LIVRO', capa: obra?.capa ?? null,
            dataEmprestimo: dataLocal(e.diasAteLimite - prazoEmprestimoDias), dataLimiteDevolucao: dataLocal(e.diasAteLimite),
            dataDevolucao: dataHoraLocal(devolvido), devolvidoComAtraso: devolvido > e.diasAteLimite,
          };
        }),
        pagina,
        tamanho,
        total: concluidos.length,
      },
    };
  },
};
