import { createBrowserRouter, RouterProvider } from 'react-router';

import { I18nProvider } from '@/app/providers/I18nProvider';
import { SessaoProvider } from '@/app/providers/SessaoProvider';
import { SnackbarProvider } from '@/app/providers/SnackbarProvider';
import { BackofficeLayout } from '@/layouts/BackofficeLayout';
import { PaginaErro } from '@/layouts/PaginaErro';
import { PublicLayout } from '@/layouts/PublicLayout';
import { PaginaGestao } from '@/modules/backoffice/PaginaGestao';
import { PaginaCatalogacao } from '@/modules/catalogo/PaginaCatalogacao';
import { PaginaFichaObra } from '@/modules/catalogo/PaginaFichaObra';
import { PaginaExemplares } from '@/modules/catalogo/PaginaExemplares';
import { PaginaInicial } from '@/modules/catalogo/PaginaInicial';
import { PaginaMeusEmprestimos } from '@/modules/emprestimos/PaginaMeusEmprestimos';
import { PaginaRelatorios } from '@/modules/relatorios/PaginaRelatorios';
import { PaginaReservas } from '@/modules/reservas/PaginaReservas';
import { PaginaCodigos } from '@/modules/contas/PaginaCodigos';
import { PaginaEntrar } from '@/modules/contas/PaginaEntrar';
import { PaginaRegistar } from '@/modules/contas/PaginaRegistar';
import { PaginaDevolucao } from '@/modules/emprestimos/PaginaDevolucao';
import { PaginaEmprestimo } from '@/modules/emprestimos/PaginaEmprestimo';
import { PaginaNaoEncontrada } from '@/shared/components/PaginaNaoEncontrada';
import { RequerPerfil } from '@/shared/components/RequerPerfil';
import { perfisGestao } from '@/shared/utils/perfil';

const router = createBrowserRouter([
  {
    path: '/',
    element: <PublicLayout />,
    errorElement: <PaginaErro />,
    children: [
      { index: true, element: <PaginaInicial /> },
      { path: 'catalogo/:idObra', element: <PaginaFichaObra /> },
      { path: 'entrar', element: <PaginaEntrar /> },
      { path: 'registar', element: <PaginaRegistar /> },
      { path: 'emprestimos', element: <RequerPerfil perfis={['REQUISITANTE']}><PaginaMeusEmprestimos /></RequerPerfil> },
      { path: 'reservas', element: <RequerPerfil perfis={['REQUISITANTE']}><PaginaReservas /></RequerPerfil> },
      { path: '*', element: <PaginaNaoEncontrada /> },
    ],
  },
  {
    path: '/backoffice',
    element: <RequerPerfil perfis={perfisGestao}><BackofficeLayout /></RequerPerfil>,
    errorElement: <PaginaErro />,
    children: [
      { index: true, element: <PaginaGestao /> },
      { path: 'emprestimos', element: <RequerPerfil perfis={['BIBLIOTECARIO']}><PaginaEmprestimo /></RequerPerfil> },
      { path: 'relatorios', element: <RequerPerfil perfis={['GESTOR']}><PaginaRelatorios /></RequerPerfil> },
      { path: 'exemplares', element: <RequerPerfil perfis={['BIBLIOTECARIO']}><PaginaExemplares /></RequerPerfil> },
      { path: 'codigos', element: <RequerPerfil perfis={['BIBLIOTECARIO']}><PaginaCodigos /></RequerPerfil> },
      { path: 'catalogacao', element: <RequerPerfil perfis={['BIBLIOTECARIO']}><PaginaCatalogacao /></RequerPerfil> },
      { path: 'devolucoes', element: <RequerPerfil perfis={['BIBLIOTECARIO']}><PaginaDevolucao /></RequerPerfil> },
      { path: '*', element: <PaginaNaoEncontrada /> },
    ],
  },
]);

export const App = () => (
  <I18nProvider>
    <SnackbarProvider>
      <SessaoProvider>
        <RouterProvider router={router} />
      </SessaoProvider>
    </SnackbarProvider>
  </I18nProvider>
);
