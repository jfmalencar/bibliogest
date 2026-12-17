import { createBrowserRouter, RouterProvider } from 'react-router';

import { I18nProvider } from '@/app/providers/I18nProvider';
import { SessaoProvider } from '@/app/providers/SessaoProvider';
import { SnackbarProvider } from '@/app/providers/SnackbarProvider';
import { BackofficeLayout } from '@/layouts/BackofficeLayout';
import { PaginaErro } from '@/layouts/PaginaErro';
import { PublicLayout } from '@/layouts/PublicLayout';
import { PaginaGestao } from '@/modules/backoffice/PaginaGestao';
import { PaginaInicial } from '@/modules/catalogo/PaginaInicial';
import { PaginaEntrar } from '@/modules/contas/PaginaEntrar';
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
      { path: 'entrar', element: <PaginaEntrar /> },
      { path: '*', element: <PaginaNaoEncontrada /> },
    ],
  },
  {
    path: '/backoffice',
    element: <RequerPerfil perfis={perfisGestao}><BackofficeLayout /></RequerPerfil>,
    errorElement: <PaginaErro />,
    children: [
      { index: true, element: <PaginaGestao /> },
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
