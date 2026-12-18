import { usarApiSimulada } from '@/config/env';

import { exemplaresApi } from './exemplares.api';
import { exemplaresMock } from './exemplares.mock';
import type { ServicoExemplares } from './exemplares.types';

export const servicoExemplares: ServicoExemplares = usarApiSimulada ? exemplaresMock : exemplaresApi;
