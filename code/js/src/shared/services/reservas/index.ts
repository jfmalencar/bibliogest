import { usarApiSimulada } from '@/config/env';

import { reservasApi } from './reservas.api';
import { reservasMock } from './reservas.mock';
import type { ServicoReservas } from './reservas.types';

export const servicoReservas: ServicoReservas = usarApiSimulada ? reservasMock : reservasApi;
