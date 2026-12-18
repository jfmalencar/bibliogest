import { usarApiSimulada } from '@/config/env';

import { catalogoApi } from './catalogo.api';
import { catalogoMock } from './catalogo.mock';
import type { ServicoCatalogo } from './catalogo.types';

export const servicoCatalogo: ServicoCatalogo = usarApiSimulada ? catalogoMock : catalogoApi;
