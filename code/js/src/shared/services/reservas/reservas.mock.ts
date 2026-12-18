import { obrasIniciais } from '@/shared/services/catalogo/catalogo.fixtures';
import type { ApiResult, ErroApi } from '@/shared/services/http/client';
import { contaSimuladaAtual } from '@/shared/services/sessao/sessao.mock';

import { requisitantesSuspensos, reservasIniciais, type ReservaSimulada } from './reservas.fixtures';
import type { DTOReserva, ServicoReservas } from './reservas.types';

// Simulador da API (Arquitetura, secção 5.5), com as regras do ServicoReserva sobre dados em memória.
// Os dados voltam ao início sempre que a página é recarregada.
const reservas = reservasIniciais();
const obras = obrasIniciais();
let relogio = 0;

const erro = <T>(codigo: string, estado: number): ApiResult<T> => ({ success: false, erro: { codigo, estado } });

const ativa = (r: ReservaSimulada) => r.estado === 'PENDENTE' || r.estado === 'AGUARDANDO_LEVANTAMENTO';

/** Data e hora locais, no formato do backend, a partir de um número de dias (negativo: no passado). */
const dataHora = (dias: number) => {
  const d = new Date(Date.now() + dias * 86_400_000);
  const dois = (n: number) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${dois(d.getMonth() + 1)}-${dois(d.getDate())}T${dois(d.getHours())}:${dois(d.getMinutes())}:00`;
};

/** A fila: reservas pendentes da obra, de contas ativas, das mais antigas para as mais recentes. */
const fila = (idObra: number) =>
  reservas
    .filter((r) => r.idObra === idObra && r.estado === 'PENDENTE' && !requisitantesSuspensos.includes(r.idRequisitante))
    .sort((a, b) => b.diasDesdeReserva - a.diasDesdeReserva || a.idReserva - b.idReserva);

const posicao = (r: ReservaSimulada) => fila(r.idObra).indexOf(r) + 1;

const paraDTO = (r: ReservaSimulada): DTOReserva => ({
  idReserva: r.idReserva,
  idObra: r.idObra,
  nomeObra: obras.find((o) => o.idObra === r.idObra)?.nomeObra ?? '',
  estado: r.estado,
  dataReserva: dataHora(-r.diasDesdeReserva),
  posicaoFila: r.estado === 'PENDENTE' ? posicao(r) : null,
  dataLimiteLevantamento: r.diasAteLimite === null ? null : dataHora(r.diasAteLimite),
});

/** Só os requisitantes reservam; os outros perfis recebem o mesmo 403 do backend. */
const requisitante = (): { id: number } | { recusa: ErroApi } => {
  const conta = contaSimuladaAtual();
  if (!conta) return { recusa: { codigo: 'SESSAO_NECESSARIA', estado: 401 } };
  if (conta.perfil !== 'REQUISITANTE') return { recusa: { codigo: 'ACESSO_NEGADO', estado: 403 } };
  return { id: conta.idUtilizador };
};

export const reservasMock: ServicoReservas = {
  reservarObra: async (idObra) => {
    const quem = requisitante();
    if ('recusa' in quem) return { success: false, erro: quem.recusa };
    const obra = obras.find((o) => o.idObra === idObra);
    if (!obra) return erro('OBRA_INEXISTENTE', 404);
    if (obra.exemplares.some((e) => e.estadoOperacional === 'DISPONIVEL')) return erro('OBRA_DISPONIVEL', 409);
    if (requisitantesSuspensos.includes(quem.id)) return erro('CONTA_INATIVA', 422);
    if (reservas.some((r) => r.idRequisitante === quem.id && r.idObra === idObra && ativa(r))) {
      return erro('RESERVA_DUPLICADA', 409);
    }
    // As novas ficam no fim da fila: cada uma um pouco mais recente do que a anterior.
    relogio += 1;
    const reserva: ReservaSimulada = {
      idReserva: Math.max(...reservas.map((r) => r.idReserva)) + 1, idObra, idRequisitante: quem.id,
      estado: 'PENDENTE', diasDesdeReserva: -relogio / 1_000_000, idExemplar: null, diasAteLimite: null,
    };
    reservas.push(reserva);
    return { success: true, data: { idReserva: reserva.idReserva, idObra, nomeObra: obra.nomeObra, posicaoFila: posicao(reserva) } };
  },

  listarReservas: async () => {
    const quem = requisitante();
    if ('recusa' in quem) return { success: false, erro: quem.recusa };
    const minhas = reservas
      .filter((r) => r.idRequisitante === quem.id && ativa(r))
      .sort((a, b) => b.diasDesdeReserva - a.diasDesdeReserva);
    return { success: true, data: minhas.map(paraDTO) };
  },

  cancelarReserva: async (idReserva) => {
    const quem = requisitante();
    if ('recusa' in quem) return { success: false, erro: quem.recusa };
    const reserva = reservas.find((r) => r.idReserva === idReserva && r.idRequisitante === quem.id);
    if (!reserva) return erro('RESERVA_INEXISTENTE', 404);
    if (!ativa(reserva)) return erro('TRANSICAO_INVALIDA', 409);
    const exemplar = reserva.estado === 'AGUARDANDO_LEVANTAMENTO' ? reserva.idExemplar : null;
    reserva.estado = 'CANCELADA';
    // Cenário 5a: o exemplar passa à reserva seguinte (UC06).
    const seguinte = exemplar === null ? undefined : fila(reserva.idObra)[0];
    if (seguinte) Object.assign(seguinte, { estado: 'AGUARDANDO_LEVANTAMENTO', idExemplar: exemplar, diasAteLimite: 3 });
    return { success: true, data: undefined };
  },
};
