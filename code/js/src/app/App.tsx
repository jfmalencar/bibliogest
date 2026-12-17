import { createBrowserRouter, RouterProvider } from 'react-router';

import { I18nProvider } from '@/app/providers/I18nProvider';
import { SnackbarProvider } from '@/app/providers/SnackbarProvider';
import { BackofficeLayout } from '@/layouts/BackofficeLayout';
import { PaginaErro } from '@/layouts/PaginaErro';
import { PublicLayout } from '@/layouts/PublicLayout';
import { PaginaGestao } from '@/modules/backoffice/PaginaGestao';
import { PaginaInicial } from '@/modules/catalogo/PaginaInicial';
import { PaginaNaoEncontrada } from '@/shared/components/PaginaNaoEncontrada';

const router = createBrowserRouter([
  {
    path: '/',
    element: <PublicLayout />,
    errorElement: <PaginaErro />,
    children: [
      { index: true, element: <PaginaInicial /> },
      { path: '*', element: <PaginaNaoEncontrada /> },
    ],
  },
  {
    path: '/backoffice',
    element: <BackofficeLayout />,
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
      <RouterProvider router={router} />
    </SnackbarProvider>
  </I18nProvider>
);
