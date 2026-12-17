import { usarApiSimulada } from '@/config/env';

import { sessaoApi } from './sessao.api';
import { sessaoMock } from './sessao.mock';
import type { ServicoSessao } from './sessao.types';

export const servicoSessao: ServicoSessao = usarApiSimulada ? sessaoMock : sessaoApi;
