import type { Perfil } from '@/shared/services/sessao/sessao.types';

export const perfisGestao: Perfil[] = ['BIBLIOTECARIO', 'GESTOR'];

/** Página que cada perfil vê depois de iniciar sessão (UC12, passo 6). */
export const paginaInicialDe = (perfil: Perfil) => (perfisGestao.includes(perfil) ? '/backoffice' : '/');
