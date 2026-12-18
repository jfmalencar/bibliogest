import { useState } from 'react';
import { BookOpen, Newspaper } from 'lucide-react';

import type { TipoObra } from '@/shared/services/catalogo/catalogo.types';

type Props = { capa: string | null; tipo: TipoObra; largura: number };

/**
 * A capa da obra. Sem endereço, ou se a imagem não carregar, mostra a imagem por omissão: um ícone do tipo
 * de obra sobre o fundo da marca. A capa é decorativa, porque o título vem sempre ao lado.
 */
export const CapaObra = ({ capa, tipo, largura }: Props) => {
  const [falhou, setFalhou] = useState(false);
  const estilo = { width: largura, height: Math.round(largura * 1.5) };

  if (capa && !falhou) {
    return (
      <img src={capa} alt='' style={estilo} className='rounded object-fit-cover flex-shrink-0 bg-papel'
        loading='lazy' onError={() => setFalhou(true)} />
    );
  }
  const Icone = tipo === 'LIVRO' ? BookOpen : Newspaper;
  return (
    <div style={estilo} aria-hidden='true' data-testid='capa-omissao'
      className='rounded bg-marca text-white d-flex align-items-center justify-content-center flex-shrink-0'>
      <Icone size={Math.round(largura / 2.5)} />
    </div>
  );
};
