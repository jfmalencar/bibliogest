# BiblioGest

Sistema web de gestão de biblioteca: catálogo público, empréstimos, devoluções, reservas com fila de espera e relatórios de utilização.

Projeto individual da unidade curricular de Engenharia de Software do Mestrado em Engenharia Informática e de Computadores (ISEL, 2026/27).

## Estado

Os 13 casos de utilização (UC01 a UC13) estão implementados e testados. A visão, os requisitos, a arquitetura e a implementação estão documentados; o documento de Implementação detalha o UC01, o UC02 e o UC06. O protótipo corre no ambiente de desenvolvimento e não está implantado em produção.

## Documentação

| Documento | Versão mais recente | Fonte |
| --- | --- | --- |
| Visão | [PDF](<docs/entregas/parte4/ES_MEIC_2026_27_-_Visão.pdf>) | [`docs/latex/visão`](<docs/latex/visão>) |
| Requisitos | [PDF](<docs/entregas/parte4/ES_MEIC_2026_27_-_Requisitos.pdf>) | [`docs/latex/requisitos`](docs/latex/requisitos) |
| Arquitetura | [PDF](<docs/entregas/parte4/ES_MEIC_2026_27_-_Arquitetura.pdf>) | [`docs/latex/arquitetura`](docs/latex/arquitetura) |
| Implementação | A entregar na parte 5 | [`docs/latex/implementacao`](docs/latex/implementacao) |

As versões entregues em cada iteração estão em [`docs/entregas`](docs/entregas). As fontes LaTeX dos quatro documentos incluem, antes da Introdução, uma nota sobre a utilização de ferramentas de IA generativa.

## Casos de utilização principais

| ID | Caso de utilização | Ator |
| --- | --- | --- |
| UC01 | Emprestar Exemplar | Bibliotecário |
| UC02 | Devolver Exemplar | Bibliotecário |
| UC03 | Reservar Obra Bibliográfica | Requisitante |
| UC04 | Catalogar Obra Bibliográfica | Bibliotecário |
| UC05 | Consultar Catálogo Público | Utilizador |

O UC06 (Atribuir Exemplar a Reserva) é incluído pelo UC02, que entrega o exemplar devolvido à reserva mais antiga da fila. A lista completa, do UC01 ao UC13, está no documento de Requisitos.

## Arquitetura

A solução tem três camadas (apresentação, domínio e acesso a dados) e seis subsistemas: Catálogo, Empréstimos, Reservas, Contas, Relatórios e Prazos.

- **Backend:** Kotlin e Spring Boot, com Spring Data JPA e Spring Security
- **Frontend:** TypeScript e React
- **Base de dados:** PostgreSQL
- **Implantação:** Docker Compose, com nginx, backend e base de dados

## Organização do repositório

```text
code/jvm/         backend, com um módulo Gradle por camada
code/js/          frontend
code/deploy/      implantação com Docker Compose
docs/entregas/    PDF entregues em cada iteração
docs/latex/       fontes LaTeX dos documentos (comum/: preâmbulo e capa partilhados)
docs/uml/         diagramas em PlantUML
```

## Executar

São precisos o Docker, o JDK 21 e o Node 22. Em Windows, use `gradlew.bat` em vez de `./gradlew`.

### Desenvolvimento

Backend, em `http://localhost:8181`:

```bash
cd code/jvm
docker compose up -d bd
./gradlew :host:bootRun
```

Frontend, em `http://localhost:5173`:

```bash
cd code/js
npm ci
npm run dev
```

Em desenvolvimento existem estas contas, todas com a palavra-passe `biblioteca`:

| Nome de utilizador | Perfil |
| --- | --- |
| `requisitante` | Requisitante |
| `suspenso` | Requisitante com a conta suspensa |
| `bibliotecario` | Bibliotecário |
| `gestor` | Gestor |
| `limite` | Requisitante que já tem 5 empréstimos (o limite) |

Os perfis `dev` e `test` criam também dez exemplares (identificadores 1 a 10) para experimentar os empréstimos e as devoluções: 1, 2 e 10 estão disponíveis, 3 está emprestado com atraso e a sua obra tem uma reserva, 4 está reservado para `requisitante` e 5 a 9 estão emprestados a `limite`. Há ainda outras obras para a pesquisa no catálogo, como `Mensagem` (poesia), `Ensaio sobre a Cegueira` (sem exemplares livres) e dois números da revista `Ciência & Futuro` (ISSN 2182-1356). Para experimentar a catalogação de um livro que já existe, use o ISBN 978-972-0-04957-5 (Os Maias).

Para as reservas, entre como `requisitante`: pode reservar `Memorial do Convento` (fica em segundo lugar na fila, depois de `limite`) ou `Ensaio sobre a Cegueira`, e em «As minhas reservas» pode cancelar `A Cidade e as Serras`, cujo exemplar está à sua espera. Para criar uma conta de leitor nova, entre como `bibliotecario`, emita um código em «Códigos de leitor» e use-o em «Entrar», «Criar conta com o código da biblioteca». Em «Os meus empréstimos», `requisitante` vê o empréstimo em atraso e dois empréstimos no histórico. Como `bibliotecario`, em «Exemplares», pode mudar o estado de um exemplar (por exemplo, o 1 para manutenção e de volta a disponível) e ver o histórico das alterações. Como `gestor`, em «Relatórios», pode ver os quatro relatórios de utilização num período e exportá-los em CSV ou em PDF (pela impressão do navegador). De hora a hora, o backend marca os empréstimos em atraso e dá como expiradas as reservas que não foram levantadas a tempo; a expressão está em `bibliogest.prazos.cron`, no `application.yml`.

Para trabalhar só no frontend, com respostas simuladas, copie `.env.example` para `.env` antes de `npm run dev`.

### Testes

```bash
cd code/jvm && ./gradlew check      # precisa do Docker a correr
cd code/js && npx playwright install chromium firefox && npm test
```

### Implantação

Em `code/deploy`, copie `.env.example` para `.env`, defina a palavra-passe da base de dados e execute:

```bash
docker compose up -d --build
```

A aplicação fica em `https://localhost`. Na primeira vez é criado um certificado autoassinado, por isso o navegador mostra um aviso.

Para experimentar a implantação no próprio computador com as contas e as obras de exemplo, junte o ficheiro `docker-compose.dev.yml`, que liga o perfil `dev` no backend:

```bash
docker compose -f docker-compose.yml -f docker-compose.dev.yml up -d --build
```

Não o use numa implantação real: as contas de exemplo têm a palavra-passe `biblioteca`. Os dados ficam no volume da base de dados, por isso, antes de uma implantação a sério, apague-o com `docker compose -f docker-compose.yml -f docker-compose.dev.yml down -v`.

A instalação começa sem contas. Os leitores criam a sua em «Criar conta», com o código de autorização que um bibliotecário emite em «Códigos de leitor» (válido durante 7 dias e para uma só conta). Para criar a de um bibliotecário ou de um gestor:

```bash
docker compose cp criar-conta.sql postgres:/tmp/criar-conta.sql
docker compose exec postgres psql -U bibliogest -f /tmp/criar-conta.sql
```

## Compilar os documentos

É preciso uma distribuição de LaTeX com `latexmk`. Por exemplo, para a Arquitetura:

```bash
cd docs/latex/arquitetura
latexmk -pdf main.tex
```

O documento de Implementação inclui as listagens diretamente de `code/`, por isso compila-se a partir de `docs/latex/implementacao`, sem mudar a pasta de sítio:

```bash
cd docs/latex/implementacao
latexmk -pdf main.tex
```

As imagens dos diagramas já estão em `figures/diagrams`. Se alterar um ficheiro `.puml`, gere a imagem com o [PlantUML](https://plantuml.com/download) e substitua a que está nessa pasta.

## Autor

Jessé Alencar

## Licença

[MIT](LICENSE). Parte do frontend vem do projeto DiárioLX: ver [código reutilizado](code/LICENCAS-TERCEIROS.md).
