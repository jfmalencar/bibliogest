// Códigos de autorização para experimentar o UC11 no simulador. Os códigos novos vêm do UC13.

export type CodigoSimulado = { codigo: string; validade: number; utilizado: boolean };

const dia = 86_400_000;

export const codigosIniciais = (): CodigoSimulado[] => [
  { codigo: 'K7QM3XRP', validade: Date.now() + 5 * dia, utilizado: false },
  { codigo: 'USAD7Q2W', validade: Date.now() + 5 * dia, utilizado: true },
  { codigo: 'EXPR4D9Z', validade: Date.now() - dia, utilizado: false },
];

/** As contas de exemplo vão até ao L000003. */
export const primeiroNumeroLeitor = 4;
