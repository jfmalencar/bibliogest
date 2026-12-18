import { usarApiSimulada } from '@/config/env';

import { contasApi } from './contas.api';
import { contasMock } from './contas.mock';
import type { ServicoContas } from './contas.types';

export const servicoContas: ServicoContas = usarApiSimulada ? contasMock : contasApi;
