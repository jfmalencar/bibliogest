export type ErroApi = { codigo: string; estado: number };

export type ApiResult<T> =
  | { success: true; data: T }
  | { success: false; erro: ErroApi };

const lerCodigo = async (resposta: Response): Promise<string> => {
  try {
    const corpo: unknown = await resposta.json();
    if (corpo && typeof corpo === 'object' && 'codigo' in corpo && typeof corpo.codigo === 'string') {
      return corpo.codigo;
    }
  } catch {
    // A resposta não é JSON, por exemplo um erro do proxy.
  }
  return 'ERRO_DESCONHECIDO';
};

// O servidor envia o token num cookie e espera recebê-lo de volta num cabeçalho.
const tokenCsrf = (): string | undefined =>
  document.cookie.split('; ').find((c) => c.startsWith('XSRF-TOKEN='))?.slice('XSRF-TOKEN='.length);

async function pedido<T>(metodo: string, url: string, corpo?: unknown): Promise<ApiResult<T>> {
  try {
    const cabecalhos = new Headers();
    if (corpo !== undefined) cabecalhos.set('Content-Type', 'application/json');
    const token = tokenCsrf();
    if (metodo !== 'GET' && token) cabecalhos.set('X-XSRF-TOKEN', token);

    const resposta = await fetch(url, {
      method: metodo,
      credentials: 'same-origin',
      headers: cabecalhos,
      body: corpo === undefined ? undefined : JSON.stringify(corpo),
    });
    if (!resposta.ok) {
      return { success: false, erro: { codigo: await lerCodigo(resposta), estado: resposta.status } };
    }
    const texto = await resposta.text();
    return { success: true, data: (texto ? JSON.parse(texto) : undefined) as T };
  } catch {
    return { success: false, erro: { codigo: 'SEM_LIGACAO', estado: 0 } };
  }
}

export const api = {
  get: <T>(url: string) => pedido<T>('GET', url),
  post: <T>(url: string, corpo?: unknown) => pedido<T>('POST', url, corpo),
  put: <T>(url: string, corpo?: unknown) => pedido<T>('PUT', url, corpo),
  remove: <T>(url: string) => pedido<T>('DELETE', url),
};
