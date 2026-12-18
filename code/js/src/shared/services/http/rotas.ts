// Caminhos da API REST (Arquitetura, capítulo 5).
export const rotas = {
  estado: '/api/estado',
  sessao: '/api/sessao',
  elegibilidade: (numeroLeitor: string) => `/api/requisitantes/${encodeURIComponent(numeroLeitor)}/elegibilidade`,
  emprestimos: '/api/emprestimos',
  devolucoes: '/api/devolucoes',
  catalogo: '/api/catalogo',
  categorias: '/api/catalogo/categorias',
  ficha: (idObra: number) => `/api/catalogo/${idObra}`,
  verificacao: '/api/obras/verificacao',
  obras: '/api/obras',
  exemplaresObra: (idObra: number) => `/api/obras/${idObra}/exemplares`,
  reservasObra: (idObra: number) => `/api/obras/${idObra}/reservas`,
  reservas: '/api/reservas',
  codigosAutorizacao: '/api/codigos-autorizacao',
  contas: '/api/contas',
  reserva: (idReserva: number) => `/api/reservas/${idReserva}`,
} as const;
