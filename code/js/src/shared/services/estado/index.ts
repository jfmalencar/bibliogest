import { usarApiSimulada } from '@/config/env';

import { estadoApi } from './estado.api';
import { estadoMock } from './estado.mock';
import type { ServicoEstado } from './estado.types';

export const servicoEstado: ServicoEstado = usarApiSimulada ? estadoMock : estadoApi;
