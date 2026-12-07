# ourcar-shop-register-service

Serviço Java 21 e Spring Boot para cadastro público de compradores. Usa PostgreSQL
próprio, migrations Liquibase e arquitetura em camadas baseada no
`vehicle-inventory-service`. A API usa a porta 8081 e o banco publica a porta 5433.

## Executar

| Comando | O que faz |
| --- | --- |
| `make build` | Compila, testa e gera o JAR em `target/`. |
| `make run` | Executa com Maven e JDK 21. Requer um PostgreSQL em execução. |
| `make up` | Constrói a imagem e sobe a API e o PostgreSQL 17 Alpine com Docker Compose. |

Para subir somente o banco, execute `docker compose up -d --wait postgres`.
Para Maven, exporte `DB_URL`, `DB_USERNAME` e `DB_PASSWORD` se usar outro banco.
O arquivo `.env.example` lista as configurações do Compose.

## Cadastro público

`POST /api/v1/buyers`

```json
{
  "name": "Ana Silva",
  "email": "Ana@example.com",
  "password": "senha123",
  "document": {
    "type": "CPF",
    "number": "529.982.247-25"
  }
}
```

- `201 Created` retorna `id`, `name` e `email`.
- `400 Bad Request` indica campos inválidos.
- `409 Conflict` indica e-mail ou documento já cadastrado.

O e-mail é normalizado para minúsculas. O CPF pode vir com ou sem máscara e
é armazenado com 11 dígitos. Novos tipos de documento podem implementar
`DocumentValidator` e ser registrados na configuração. A senha tem de 6 a
20 caracteres e é armazenada em formato Argon2id com salt individual e
parâmetros explícitos de 19 MiB, 2 iterações e paralelismo 1.

Swagger UI disponível em http://localhost:8081/swagger-ui.html.

## Administrador inicial

Na primeira inicialização, o serviço cria uma conta com papel `ADMIN`.
Os padrões de desenvolvimento são `admin@ourcar.local`, `admin12345` e
`01234567890`. Configure `ADMIN_EMAIL`, `ADMIN_PASSWORD` e
`ADMIN_DOCUMENT_NUMBER` para substituí-los. Se o e-mail já for de um
administrador, o bootstrap preserva a conta e sua senha. Se os dados
conflitarem com outra conta, o startup falha sem alterar a conta existente.

Login, emissão de JWT e integração com o API Gateway ficam para uma etapa futura.
