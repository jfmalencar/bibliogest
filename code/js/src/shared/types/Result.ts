// Resultado devolvido pelas ações dos hooks. O erro é a mensagem a mostrar ao utilizador.
export type Result<T = void> =
    | { ok: true; data?: T }
    | { ok: false; error: string };
