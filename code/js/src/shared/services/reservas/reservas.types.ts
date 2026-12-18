import type { ApiResult } from '@/shared/services/http/client';

export type EstadoReserva = 'PENDENTE' | 'AGUARDANDO_LEVANTAMENTO' | 'CONCLUIDA' | 'CANCELADA' | 'EXPIRADA';

/** UC03, passo 5. */
export type DTOConfirmacaoReserva = { idReserva: number; idObra: number; nomeObra: string; posicaoFila: number };

/** Uma reserva ativa vista pelo titular. */
export type DTOReserva = {
  idReserva: number;
  idObra: number;
  nomeObra: string;
  estado: EstadoReserva;
  /** AAAA-MM-DDTHH:MM:SS, hora de Lisboa. */
  dataReserva: string;
  posicaoFila: number | null;
  dataLimiteLevantamento: string | null;
};

/** ClienteApiReservas, na Arquitetura (figura 5.1). O requisitante é sempre o da sessão. */
export type ServicoReservas = {
  reservarObra: (idObra: number) => Promise<ApiResult<DTOConfirmacaoReserva>>;
  listarReservas: () => Promise<ApiResult<DTOReserva[]>>;
  cancelarReserva: (idReserva: number) => Promise<ApiResult<void>>;
};
