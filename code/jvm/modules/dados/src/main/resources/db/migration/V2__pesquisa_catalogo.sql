-- UC05 e RS05: pesquisa no catálogo sem distinguir acentos nem maiúsculas.
-- As duas extensões vêm com o PostgreSQL e o dono da base de dados pode criá-las.
create extension if not exists unaccent;
create extension if not exists pg_trgm;

-- unaccent não é declarada imutável, por isso não pode ser usada numa coluna gerada nem num índice.
-- Com o dicionário indicado explicitamente o resultado não muda, e esta função pode sê-lo.
create function normalizar_pesquisa(texto text) returns text
    language sql immutable parallel safe
    return lower(public.unaccent('public.unaccent'::regdictionary, texto));

-- Texto onde se procuram as palavras da pesquisa: título, autor, editora e categoria.
alter table obra_bibliografica
    add column texto_pesquisa text generated always as (
        normalizar_pesquisa(nome_obra || ' ' || autor || ' ' || editora || ' ' || categoria)
    ) stored;

-- Índice de trigramas: serve as pesquisas por parte de uma palavra (like '%termo%') em qualquer posição.
create index ix_obra_texto_pesquisa on obra_bibliografica using gin (texto_pesquisa gin_trgm_ops);
create index ix_obra_categoria on obra_bibliografica (categoria);
-- Ordem dos resultados, para a paginação não ter de ordenar o catálogo inteiro.
create index ix_obra_nome on obra_bibliografica (nome_obra, id);
-- O ISBN já tem índice (unique); o ISSN é a primeira coluna do unique (issn, volume, numero).
