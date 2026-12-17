import { useEffect, useState } from 'react';

import { servicoEstado } from '@/shared/services/estado';

export type Disponibilidade = 'a_verificar' | 'disponivel' | 'indisponivel';

export const useEstadoServico = (): Disponibilidade => {
  const [estado, setEstado] = useState<Disponibilidade>('a_verificar');

  useEffect(() => {
    let ativo = true;
    servicoEstado.obter()
      .then(() => ativo && setEstado('disponivel'))
      .catch(() => ativo && setEstado('indisponivel'));
    return () => { ativo = false; };
  }, []);

  return estado;
};
