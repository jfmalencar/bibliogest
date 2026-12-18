import type { ApiResult } from '@/shared/services/http/client';

/** UC13: o código, já com o hífen, e a validade (AAAA-MM-DDTHH:MM:SS, hora de Lisboa). */
export type DTOCodigoAutorizacao = { codigo: string; dataEmissao: string; dataValidade: string };

export type DTONovaConta = {
  nome: string;
  nomeUtilizador: string;
  email: string;
  palavraPasse: string;
  confirmacaoPalavraPasse: string;
  codigoAutorizacao: string;
};

export type CampoConta = keyof DTONovaConta;

export type DTOContaCriada = { idUtilizador: number; nome: string; nomeUtilizador: string; numeroLeitor: string };

/** ClienteApiContas, na Arquitetura (figura 5.1). */
export type ServicoContas = {
  emitirCodigo: () => Promise<ApiResult<DTOCodigoAutorizacao>>;
  registarConta: (dados: DTONovaConta) => Promise<ApiResult<DTOContaCriada>>;
};
