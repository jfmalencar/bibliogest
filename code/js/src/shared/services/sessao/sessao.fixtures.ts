import type { Sessao } from './sessao.types';

// As mesmas contas de R__contas.sql, no backend.
export const palavraPasseSimulada = 'biblioteca';

/** As contas criadas no simulador (UC11) têm a palavra-passe escolhida; as outras, a de exemplo. */
const palavrasPasse = new Map<string, string>();

export const palavraPasseDe = (nomeUtilizador: string) => palavrasPasse.get(nomeUtilizador) ?? palavraPasseSimulada;

export const acrescentarContaSimulada = (conta: Sessao, palavraPasse: string) => {
  contasSimuladas.push(conta);
  palavrasPasse.set(conta.nomeUtilizador, palavraPasse);
};

export const contasSimuladas: Sessao[] = [
  { idUtilizador: 1, nome: 'Rita Requisitante', nomeUtilizador: 'requisitante', perfil: 'REQUISITANTE' },
  { idUtilizador: 2, nome: 'Simão Suspenso', nomeUtilizador: 'suspenso', perfil: 'REQUISITANTE' },
  { idUtilizador: 3, nome: 'Bento Bibliotecário', nomeUtilizador: 'bibliotecario', perfil: 'BIBLIOTECARIO' },
  { idUtilizador: 4, nome: 'Glória Gestora', nomeUtilizador: 'gestor', perfil: 'GESTOR' },
  { idUtilizador: 5, nome: 'Lia Limite', nomeUtilizador: 'limite', perfil: 'REQUISITANTE' },
];
