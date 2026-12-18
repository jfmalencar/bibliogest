import { api } from '@/shared/services/http/client';
import { rotas } from '@/shared/services/http/rotas';

import { tamanhoPagina, type ServicoCatalogo } from './catalogo.types';

export const catalogoApi: ServicoCatalogo = {
  pesquisar: ({ texto, categoria, soDisponiveis, pagina }) => {
    const parametros = new URLSearchParams({ page: String(pagina), size: String(tamanhoPagina) });
    if (texto.trim()) parametros.set('q', texto.trim());
    if (categoria) parametros.set('categoria', categoria);
    if (soDisponiveis) parametros.set('disponivel', 'true');
    return api.get(`${rotas.catalogo}?${parametros}`);
  },
  obterFicha: (idObra) => api.get(rotas.ficha(idObra)),
  categorias: () => api.get(rotas.categorias),
  verificarCodigo: (tipo, codigo) =>
    api.get(`${rotas.verificacao}?${new URLSearchParams({ tipo, codigo })}`),
  catalogarObra: (dados) => api.post(rotas.obras, dados),
  adicionarExemplares: (idObra, localizacoes) => api.post(rotas.exemplaresObra(idObra), { localizacoes }),
};
