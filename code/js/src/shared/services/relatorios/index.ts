import { usarApiSimulada } from '@/config/env';

import { relatoriosApi } from './relatorios.api';
import { relatoriosMock } from './relatorios.mock';
import type { ServicoRelatorios } from './relatorios.types';

export const servicoRelatorios: ServicoRelatorios = usarApiSimulada ? relatoriosMock : relatoriosApi;
