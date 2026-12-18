import { contasSimuladas, palavraPasseDe } from './sessao.fixtures';
import type { ServicoSessao } from './sessao.types';

// Guardada no separador, para a sessão simulada resistir a um recarregamento da página.
const CHAVE = 'bibliogest.sessao-simulada';

const procurar = (nomeUtilizador: string | null) =>
  contasSimuladas.find((conta) => conta.nomeUtilizador.toLowerCase() === nomeUtilizador?.toLowerCase());

/** A conta com sessão iniciada no simulador; os outros simuladores usam-na como o backend usa a sessão. */
export const contaSimuladaAtual = () => procurar(sessionStorage.getItem(CHAVE));

export const sessaoMock: ServicoSessao = {
  obter: async () => ({ success: true, data: procurar(sessionStorage.getItem(CHAVE)) }),
  iniciar: async (nomeUtilizador, palavraPasse) => {
    const conta = procurar(nomeUtilizador);
    if (!conta || palavraPasse !== palavraPasseDe(conta.nomeUtilizador)) {
      return { success: false, erro: { codigo: 'CREDENCIAIS_INVALIDAS', estado: 401 } };
    }
    sessionStorage.setItem(CHAVE, conta.nomeUtilizador);
    return { success: true, data: conta };
  },
  terminar: async () => {
    sessionStorage.removeItem(CHAVE);
    return { success: true, data: undefined };
  },
};
