import { api } from '@/shared/services/http/client';
import { rotas } from '@/shared/services/http/rotas';

import type { ServicoReservas } from './reservas.types';

export const reservasApi: ServicoReservas = {
  reservarObra: (idObra) => api.post(rotas.reservasObra(idObra)),
  listarReservas: () => api.get(rotas.reservas),
  cancelarReserva: (idReserva) => api.remove(rotas.reserva(idReserva)),
};
