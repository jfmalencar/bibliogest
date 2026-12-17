import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';

import 'bootstrap/dist/css/bootstrap.min.css';
import '@/assets/estilos.css';

import { App } from '@/app/App';

createRoot(document.getElementById('container')!).render(
  <StrictMode>
    <App />
  </StrictMode>,
);
