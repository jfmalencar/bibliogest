export type EstadoServico = { estado: 'DISPONIVEL' };

export type ServicoEstado = {
  obter: () => Promise<EstadoServico>;
};
