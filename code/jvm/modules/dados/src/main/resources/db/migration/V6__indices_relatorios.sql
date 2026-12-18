-- UC10: os relatórios filtram por período nestas datas.
create index ix_emprestimo_data on emprestimo (data_emprestimo);
create index ix_emprestimo_limite on emprestimo (data_limite_devolucao);
create index ix_reserva_data on reserva (data_reserva);
