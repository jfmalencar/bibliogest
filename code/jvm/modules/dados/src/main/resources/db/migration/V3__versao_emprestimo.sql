-- Bloqueio otimista no empréstimo: a verificação de prazos (EM_ATRASO) e uma devolução em simultâneo
-- não podem ambas gravar o mesmo empréstimo (RS09).
alter table emprestimo add column versao bigint not null default 0;

-- Verificação de prazos: reservas à espera de levantamento, pela data limite.
create index ix_reserva_prazo on reserva (data_limite_levantamento) where estado = 'AGUARDANDO_LEVANTAMENTO';
-- e empréstimos ativos, pela data limite de devolução.
create index ix_emprestimo_prazo on emprestimo (data_limite_devolucao) where estado = 'ATIVO';
