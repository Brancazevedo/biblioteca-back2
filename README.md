# Biblioteca — gestão de acervo

Sistema web para cadastrar e consultar **autores** e **livros** de uma biblioteca.
Projeto individual — Branca Azevedo.

- **Back-end:** Java 17+, Spring Boot 3, Spring Web, Spring Data JPA (Hibernate), Bean Validation
- **Banco:** H2 (relacional, em arquivo)
- **Front-end:** HTML, CSS e JavaScript puro (`fetch`), servido pelo próprio Spring Boot
- **Build:** Maven

## Funcionalidades

- CRUD de autores e de livros
- Vínculo de cada livro a um autor (relacionamento 1:N)
- Busca de livros por título
- Contagem de livros por autor
- Exportação da lista de livros em **JSON** (`livros.json`) pelo botão "Exportar JSON"

### Regras de negócio

| Regra | Resposta da API |
|---|---|
| ISBN único (hífens são ignorados na comparação) | `409 Conflict` |
| Ano de publicação não pode ser posterior ao ano atual | `400 Bad Request` |
| Autor com livros cadastrados não pode ser excluído | `409 Conflict` |
| Campos obrigatórios, tamanhos máximos e formato do ISBN (10 ou 13 dígitos) | `400 Bad Request` com erro por campo |
| Recurso inexistente (autor ou livro) | `404 Not Found` |

## Como executar

### Pré-requisitos

- JDK 17 ou superior (`java -version`)
- Maven 3.9+ (`mvn -v`) — ou uma IDE com Maven (IntelliJ, Eclipse, VS Code)
- Internet na primeira execução (para baixar as dependências)

### Rodando

```bash
mvn spring-boot:run
```

Abra **http://localhost:8080**.

Alternativa, gerando o JAR:

```bash
mvn clean package
java -jar target/biblioteca-1.0.0.jar
```

Para usar outra porta: `mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=9090`.

### Testes automatizados

```bash
mvn test
```

Os testes (`BibliotecaApiTest`) usam um H2 em memória e cobrem CRUD, busca, regras de negócio, validações, códigos HTTP e exportação.

## Banco de dados

Configuração em `src/main/resources/application.properties`:

| Item | Valor |
|---|---|
| SGBD | H2 (modo arquivo) |
| JDBC URL | `jdbc:h2:file:./data/biblioteca` |
| Usuário / senha | `sa` / *(vazia)* |
| Arquivo gerado | `data/biblioteca.mv.db` (criado ao iniciar, relativo à pasta de execução) |
| Esquema | criado/atualizado automaticamente (`ddl-auto=update`) |

- **Console do H2:** http://localhost:8080/h2-console (use a JDBC URL acima).
- **Dados de exemplo:** se o banco estiver vazio, a aplicação cria 3 autores e 4 livros para a demonstração. Para desativar: `biblioteca.seed=false`.
- **Zerar o banco:** pare a aplicação e apague a pasta `data/`.

### Modelo

```
autores (id, nome, nacionalidade)
   1 ───────────< N
livros  (id, titulo, isbn UNIQUE, ano_publicacao, autor_id FK -> autores.id)
```

Em JPA: `@OneToMany(mappedBy = "autor")` em `Autor` e `@ManyToOne` em `Livro`.

## API REST

Base: `/api`

### Autores

| Método | Rota | Descrição | Sucesso |
|---|---|---|---|
| GET | `/autores` | Lista autores (com `totalLivros`) | 200 |
| GET | `/autores/{id}` | Busca um autor | 200 |
| POST | `/autores` | Cria autor | 201 + `Location` |
| PUT | `/autores/{id}` | Atualiza autor | 200 |
| DELETE | `/autores/{id}` | Exclui autor (sem livros) | 204 |

### Livros

| Método | Rota | Descrição | Sucesso |
|---|---|---|---|
| GET | `/livros` | Lista livros | 200 |
| GET | `/livros?titulo=abc` | Busca por título (contém, ignora maiúsculas) | 200 |
| GET | `/livros/{id}` | Busca um livro | 200 |
| POST | `/livros` | Cria livro | 201 + `Location` |
| PUT | `/livros/{id}` | Atualiza livro | 200 |
| DELETE | `/livros/{id}` | Exclui livro | 204 |
| GET | `/livros/exportar` | Baixa `livros.json` | 200 (anexo) |

### Exemplos

Criar autor:

```bash
curl -X POST http://localhost:8080/api/autores \
  -H "Content-Type: application/json" \
  -d '{"nome":"Clarice Lispector","nacionalidade":"Brasileira"}'
```

Criar livro:

```bash
curl -X POST http://localhost:8080/api/livros \
  -H "Content-Type: application/json" \
  -d '{"titulo":"A Hora da Estrela","isbn":"978-85-00000-04-2","anoPublicacao":1977,"autorId":3}'
```

Exemplo de erro (`400`):

```json
{
  "timestamp": "2026-11-30T19:30:00",
  "status": 400,
  "erro": "Bad Request",
  "mensagem": "Dados inválidos. Verifique os campos informados.",
  "caminho": "/api/livros",
  "campos": { "isbn": "ISBN inválido: informe 10 ou 13 dígitos (hífens opcionais)" }
}
```

### Arquivo exportado (`livros.json`)

```json
[
  {
    "titulo": "1984",
    "isbn": "9780451524935",
    "anoPublicacao": 1949,
    "autor": "George Orwell"
  }
]
```

## Estrutura do projeto

```
src/main/java/com/biblioteca/
├── BibliotecaApplication.java
├── controller/   AutorController, LivroController
├── service/      AutorService, LivroService  (regras de negócio)
├── repository/   AutorRepository, LivroRepository  (Spring Data JPA)
├── model/        Autor, Livro  (entidades JPA)
├── dto/          requests, responses e DTO de exportação
├── exception/    exceções de negócio + GlobalExceptionHandler
└── config/       DadosIniciais (dados de exemplo)
src/main/resources/
├── application.properties
└── static/       index.html, css/style.css, js/app.js
src/test/java/com/biblioteca/BibliotecaApiTest.java
```

## Roteiro de demonstração

1. Abrir a aplicação e mostrar a lista de livros (dados de exemplo).
2. Aba **Autores**: criar um autor; editar; ver a contagem de livros.
3. Aba **Livros**: criar um livro escolhendo o autor; editar; excluir.
4. Buscar por parte do título (ex.: `casm`).
5. Regras: tentar repetir um ISBN, informar ano futuro e excluir um autor que tem livros.
6. Clicar em **Exportar JSON** e abrir o `livros.json` baixado.
7. (Opcional) Mostrar os dados no console do H2 e rodar `mvn test`.
