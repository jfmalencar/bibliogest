import type { CampoConta, DTONovaConta } from '@/shared/services/contas/contas.types';

// As mesmas regras do ServicoRegisto, no backend (UC11, cenário 4b).

export const palavraPasseMinimo = 8;
export const palavraPasseMaximo = 64;
const nomeUtilizador = /^[A-Za-z0-9._-]{3,50}$/;
const email = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

/** Sem 0, O, 1, I e L, como no backend. */
export const alfabetoCodigo = 'ABCDEFGHJKMNPQRSTUVWXYZ23456789';

export const normalizarCodigoAutorizacao = (texto: string) => texto.replace(/[\s-]/g, '').toUpperCase();

/** Os campos a corrigir, pela ordem do formulário. */
export const camposInvalidos = (dados: DTONovaConta): CampoConta[] => {
  const invalidos: CampoConta[] = [];
  if (!dados.nome.trim() || dados.nome.trim().length > 200) invalidos.push('nome');
  if (!nomeUtilizador.test(dados.nomeUtilizador.trim())) invalidos.push('nomeUtilizador');
  if (dados.email.trim().length > 254 || !email.test(dados.email.trim())) invalidos.push('email');
  if (dados.palavraPasse.length < palavraPasseMinimo || dados.palavraPasse.length > palavraPasseMaximo) {
    invalidos.push('palavraPasse');
  }
  if (dados.confirmacaoPalavraPasse !== dados.palavraPasse) invalidos.push('confirmacaoPalavraPasse');
  if (!normalizarCodigoAutorizacao(dados.codigoAutorizacao)) invalidos.push('codigoAutorizacao');
  return invalidos;
};
