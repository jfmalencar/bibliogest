import type { ApiResult } from '@/shared/services/http/client';
import { acrescentarContaSimulada, contasSimuladas } from '@/shared/services/sessao/sessao.fixtures';
import { contaSimuladaAtual } from '@/shared/services/sessao/sessao.mock';
import { alfabetoCodigo, camposInvalidos, normalizarCodigoAutorizacao } from '@/shared/utils/conta';

import { codigosIniciais, primeiroNumeroLeitor, type CodigoSimulado } from './contas.fixtures';
import type { ServicoContas } from './contas.types';

// Simulador da API (Arquitetura, secção 5.5), com as regras do ServicoRegisto sobre dados em memória.
// Os dados voltam ao início sempre que a página é recarregada.
const codigos: CodigoSimulado[] = codigosIniciais();
let proximoNumero = primeiroNumeroLeitor;

const recusa = <T>(codigo: string, estado: number, campos?: string[]): ApiResult<T> =>
  ({ success: false, erro: { codigo, estado, campos } });

const dataHora = (d: Date) => {
  const dois = (n: number) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${dois(d.getMonth() + 1)}-${dois(d.getDate())}T${dois(d.getHours())}:${dois(d.getMinutes())}:00`;
};

/** Gerador criptográfico, como o SecureRandom do backend. */
const novoCodigo = () => {
  const aleatorios = crypto.getRandomValues(new Uint32Array(8));
  return [...aleatorios].map((n) => alfabetoCodigo[n % alfabetoCodigo.length]).join('');
};

const igual = (a: string, b: string) => a.toLowerCase() === b.trim().toLowerCase();

export const contasMock: ServicoContas = {
  emitirCodigo: async () => {
    const conta = contaSimuladaAtual();
    if (!conta) return recusa('SESSAO_NECESSARIA', 401);
    if (conta.perfil !== 'BIBLIOTECARIO') return recusa('ACESSO_NEGADO', 403);
    const emissao = new Date();
    const validade = new Date(emissao.getTime() + 7 * 86_400_000);
    const codigo: CodigoSimulado = { codigo: novoCodigo(), validade: validade.getTime(), utilizado: false };
    codigos.push(codigo);
    return {
      success: true,
      data: { codigo: `${codigo.codigo.slice(0, 4)}-${codigo.codigo.slice(4)}`, dataEmissao: dataHora(emissao), dataValidade: dataHora(validade) },
    };
  },

  registarConta: async (dados) => {
    // A mesma ordem do backend: dados (4b), código (4c) e só depois credenciais em uso (4a).
    const invalidos = camposInvalidos(dados);
    if (invalidos.length > 0) return recusa('DADOS_CONTA_INVALIDOS', 422, invalidos);

    const codigo = codigos.find((c) => c.codigo === normalizarCodigoAutorizacao(dados.codigoAutorizacao));
    if (!codigo || codigo.utilizado || Date.now() > codigo.validade) {
      return recusa('CODIGO_NAO_ACEITE', 422, ['codigoAutorizacao']);
    }

    const emUso = [
      ...(contasSimuladas.some((c) => igual(c.nomeUtilizador, dados.nomeUtilizador)) ? ['nomeUtilizador'] : []),
      ...(contasSimuladas.some((c) => igual(`${c.nomeUtilizador}@exemplo.pt`, dados.email)) ? ['email'] : []),
    ];
    if (emUso.length > 0) return recusa('CREDENCIAIS_EM_USO', 409, emUso);

    codigo.utilizado = true;
    const idUtilizador = Math.max(...contasSimuladas.map((c) => c.idUtilizador)) + 1;
    const nomeUtilizador = dados.nomeUtilizador.trim();
    acrescentarContaSimulada({ idUtilizador, nome: dados.nome.trim(), nomeUtilizador, perfil: 'REQUISITANTE' }, dados.palavraPasse);
    const numeroLeitor = `L${String(proximoNumero++).padStart(6, '0')}`;
    return { success: true, data: { idUtilizador, nome: dados.nome.trim(), nomeUtilizador, numeroLeitor } };
  },
};
