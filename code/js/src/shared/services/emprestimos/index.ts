import { usarApiSimulada } from '@/config/env';

import { emprestimosApi } from './emprestimos.api';
import { emprestimosMock } from './emprestimos.mock';
import type { ServicoEmprestimos } from './emprestimos.types';

export const servicoEmprestimos: ServicoEmprestimos = usarApiSimulada ? emprestimosMock : emprestimosApi;
