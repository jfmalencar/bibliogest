// Caminhos da API REST (Arquitetura, capítulo 5).
export const rotas = {
  estado: '/api/estado',
  sessao: '/api/sessao',
  elegibilidade: (numeroLeitor: string) => `/api/requisitantes/${encodeURIComponent(numeroLeitor)}/elegibilidade`,
  emprestimos: '/api/emprestimos',
  devolucoes: '/api/devolucoes',
} as const;
