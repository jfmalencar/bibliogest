import type { Sessao } from './sessao.types';

// As mesmas contas de R__contas.sql, no backend.
export const palavraPasseSimulada = 'biblioteca';

export const contasSimuladas: Sessao[] = [
  { idUtilizador: 1, nome: 'Rita Requisitante', nomeUtilizador: 'requisitante', perfil: 'REQUISITANTE' },
  { idUtilizador: 2, nome: 'Simão Suspenso', nomeUtilizador: 'suspenso', perfil: 'REQUISITANTE' },
  { idUtilizador: 3, nome: 'Bento Bibliotecário', nomeUtilizador: 'bibliotecario', perfil: 'BIBLIOTECARIO' },
  { idUtilizador: 4, nome: 'Glória Gestora', nomeUtilizador: 'gestor', perfil: 'GESTOR' },
  { idUtilizador: 5, nome: 'Lia Limite', nomeUtilizador: 'limite', perfil: 'REQUISITANTE' },
];
