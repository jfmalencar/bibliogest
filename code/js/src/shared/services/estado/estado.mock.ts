import type { ServicoEstado } from './estado.types';

export const estadoMock: ServicoEstado = {
  obter: async () => ({ estado: 'DISPONIVEL' }),
};
