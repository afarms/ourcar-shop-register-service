# ourcar-shop-register-service

Serviço Java 21 e Spring Boot 3.5.16 para cadastro, autenticação e perfil de compradores. Usa PostgreSQL e Liquibase.

## Desenvolvimento local

O perfil padrão é `local`. Use `make up` para subir a API e o banco ou `docker compose up -d --wait postgres` para iniciar apenas o PostgreSQL. A API usa a porta 8081. Banco local configurável via `DB_URL`, `DB_USERNAME` e `DB_PASSWORD`. Para rodar os testes, use `mvn test`.

O perfil local usa Argon2id e emite tokens HS256 com `AUTH_LOCAL_JWT_SECRET` e um valor padrão exclusivo para desenvolvimento. Reiniciar invalida os tokens locais. O comprador pode entrar assim que o cadastro é concluído. `ADMIN_EMAIL`, `ADMIN_PASSWORD` e `ADMIN_DOCUMENT_NUMBER` controlam o administrador inicial local. Consulte a API em `/swagger-ui.html`.

## Cobertura e SonarQube Cloud

Com Java 21, Maven e Docker em execução, rode `mvn -B -Pintegration clean verify`. O JaCoCo combina os testes unitários com o `RegisterIT`. Abra `target/site/jacoco/index.html` para consultar a cobertura. O scanner importa `target/site/jacoco/jacoco.xml`.

O teste de integração usa a configuração de segurança de produção com PostgreSQL descartável, chave RSA temporária e envio de e-mail simulado. Valida cadastro, recuperação de senha, login, acesso ao perfil e publicação das chaves públicas. Dispensa credenciais AWS e SMTP.

1. No [Register do SonarQube Cloud](https://sonarcloud.io/dashboard?id=afarms_ourcar-shop-register-service), abra **Administration → Analysis Method** e desative **Automatic Analysis**.
2. Em **Access Tokens → Personal Tokens**, use um token válido com permissão de análise no projeto. Salve-o como `SONAR_TOKEN` nos [segredos do repositório](https://github.com/afarms/ourcar-shop-register-service/settings/secrets/actions). O CI roda fora do ambiente `prod`.
3. Abra um PR interno para `main`. Confira o artefato `jacoco-register`, a importação do XML e o Quality Gate no [CI](.github/workflows/ci.yml). PRs de forks e do Dependabot executam apenas testes e cobertura.
4. Após o merge, consulte **Measures → Coverage** na `main`. Confira **Overall Code** e **New Code**. A referência da branch pode incluir mudanças anteriores ao PR.

## Publicação

Um push na `main` inicia o [CI/CD](.github/workflows/cd.yml). O job `verify` chama o CI para o commit integrado. Testes com falha, ausência de token, reprovação do Quality Gate ou espera superior a 300 segundos pelo Sonar bloqueiam `publish`.

O estágio Docker `verified` usa o JAR validado na mesma execução. Se a tag imutável do commit já existir no ECR, o CD reutiliza a imagem. O comando local `docker build .` continua compilando a aplicação a partir do código-fonte.

Para analisar a `main` sem publicar, execute `ci.yml` manualmente. A execução manual de `cd.yml` sempre valida antes da publicação no ECR. Desmarque `deploy_to_eks` para pular a atualização do EKS.

## API

| Operação | Endpoint | Autorização |
| --- | --- | --- |
| Cadastrar | `POST /api/v1/buyers` | Público. Retorna 201 com `id`, `name` e `email` |
| Entrar | `POST /api/v1/auth/login` | Público. Envie `email` e `password`. Retorna `accessToken`, `expiresIn` e `tokenType`. |
| Recuperar acesso | `POST /api/v1/auth/password-reset/request` e `POST /api/v1/auth/password-reset/confirm` | Em prod, o comprador solicita o código com `email` e envia `email`, `code` e a nova `password`. |
| Consultar | `GET /api/v1/buyers/{id}` | Bearer access token. CUSTOMER dono do recurso ou ADMIN |
| Atualizar | `PUT /api/v1/buyers/{id}` | Mesma regra da consulta. Envie `name`, `phone`, `billingAddress` e `pickupDocument` |

Exemplo de corpo de cadastro

```json
{
  "name": "Ana Silva",
  "email": "ana@example.com",
  "password": "Exemplo#123",
  "document": {"type": "CPF", "number": "529.982.247-25"},
  "phone": "+5511999999999",
  "billingAddress": {
    "street": "Rua Exemplo",
    "number": "10",
    "complement": "Apto 101",
    "district": "Centro",
    "city": "São Paulo",
    "state": "SP",
    "postalCode": "01310-100"
  },
  "pickupDocument": {"type": "CNH", "number": "123456789"}
}
```

O endereço de faturamento é brasileiro. O complemento é opcional. O documento de retirada aceita `RG`, `CNH` e `CIN`. O CPF e o e-mail são imutáveis pelo PUT. O comprador pode entrar após o cadastro. O Register emite um access token RS256 válido por 15 minutos.

## AWS

| Variável | Valor |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `AWS_REGION` | Região do User Pool |
| `AUTH_ISSUER` | URL da HTTP API seguida de `/api/v1/auth` |
| `AUTH_JWT_PRIVATE_KEY` | Chave RSA privada PKCS#8 em Base64, lida do segredo `ourcar-shop/prod/register-db` pelo deploy Kubernetes |
| `SMTP_SECRET_ID` | Nome do segredo SMTP, padrão `ourcar-shop/prod/notification-smtp` |
| `DB_HOST` | DNS do RDS |
| `DB_PORT` | Opcional. Padrão 5432 |
| `DB_USERNAME` | Opcional. Padrão `register_user` |
| `DB_PASSWORD` | Senha do usuário dedicado |
| `DB_SSL_ROOT_CERT` | Caminho para o bundle CA do RDS montado no contêiner |

O perfil prod conecta ao `ourcar_shop_register_db` com `sslmode=verify-full`. A recuperação de senha usa Gmail SMTP com STARTTLS obrigatório em `smtp.gmail.com:587`, com credenciais do AWS Secrets Manager em `ourcar-shop/prod/notification-smtp`. A IRSA permite `secretsmanager:GetSecretValue`. O Register lê a configuração a cada envio. O JSON aceita `smtp_host` e `smtp_port` opcionais, `smtp_user` (alternativas `username` e `user`) e `smtp_password` (alternativa `password`). Use a Senha de App do Gmail. A conta autenticada é o remetente `From`. O perfil `local` dispensa o segredo. O API Gateway recebe os endpoints de metadados e JWKS em `/api/v1/auth/.well-known/`.

A autenticação guarda somente hashes Argon2id em `account.password_hash`. Compradores cadastrados são autorizados como `CUSTOMER`; administradores são provisionados fora da API pública.

## Primeiro administrador em um banco novo

Execute `make auth-tools` com Java 21 e Maven no repositório do Register. Execute `make jwt-key` em um terminal privado e guarde a saída como `AUTH_JWT_PRIVATE_KEY` no JSON de `ourcar-shop/prod/register-db`, junto da chave `password` já usada pelo RDS. O Register assina os JWTs com essa chave. O JWKS publica apenas a chave pública.

Execute `make password-hash` em um terminal interativo. Informe a senha do administrador duas vezes. O comando usa o mesmo Argon2id do Register e imprime somente o hash. Use o hash inteiro no SQL depois de Liquibase criar a tabela.

```sql
INSERT INTO account (id, name, email, document_type, document_number, role, password_hash)
VALUES (gen_random_uuid(), '<nome>', '<email em minúsculas>', 'CPF', '<cpf sem máscara>', 'ADMIN', '<hash Argon2id>');
```

O login pode usar o ID da conta como `sub` do administrador. Evite atribuir `ADMIN` por cadastro público. Para redefinir a senha administrativa, gere outro hash e atualize a conta correta por ID com uma sessão de banco autorizada. A recuperação por e-mail atende compradores. Depois do login, use `accessToken` no Swagger.

A geração das chaves e da senha é separada. Em caso de troca imediata da chave JWT, as sessões antigas precisam autenticar novamente. Considere a janela de cache de JWKS do API Gateway ao planejar a rotação.
