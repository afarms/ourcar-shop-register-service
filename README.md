# ourcar-shop-register-service

Serviço Java 21 e Spring Boot 3.5.16 para cadastro, autenticação e perfil de compradores. Usa PostgreSQL e Liquibase.

## Desenvolvimento local

O perfil padrão é `local`. Use `make up` para subir a API e o banco ou `docker compose up -d --wait postgres` para iniciar apenas o PostgreSQL. A API usa a porta 8081. Banco local configurável via `DB_URL`, `DB_USERNAME` e `DB_PASSWORD`. Para rodar os testes, use `mvn test`.

O perfil local usa Argon2id e emite tokens de acesso para desenvolvimento com uma chave efêmera. Reiniciar invalida os tokens locais. O cadastro local confirma a conta imediatamente. `ADMIN_EMAIL`, `ADMIN_PASSWORD` e `ADMIN_DOCUMENT_NUMBER` controlam o administrador inicial local. Consulte a API em `/swagger-ui.html`.

## API

| Operação | Endpoint | Autorização |
| --- | --- | --- |
| Cadastrar | `POST /api/v1/buyers` | Público. Retorna 201 com `id`, `name` e `email` |
| Confirmar | `POST /api/v1/auth/confirm` | Público. Envie `email` e `code`. Retorna 204 |
| Entrar | `POST /api/v1/auth/login` | Público. Envie `email` e `password`. Retorna `accessToken`, `idToken`, `refreshToken`, `expiresIn` e `tokenType`. Em local, somente o access token é emitido |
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

O endereço de faturamento é brasileiro. O complemento é opcional. O documento de retirada aceita `RG`, `CNH` e `CIN`. O CPF e o e-mail são imutáveis pelo PUT. No perfil prod, o comprador confirma o código recebido por e-mail antes de entrar. A confirmação atribui exclusivamente o grupo CUSTOMER ao `sub` já vinculado. O token de acesso autentica as rotas protegidas. O ID token é retornado ao cliente para uso de claims de identidade.

## AWS

| Variável | Valor |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `AWS_REGION` | Região do User Pool |
| `COGNITO_USER_POOL_ID` | Output `cognito_user_pool_id` da stack 04 |
| `COGNITO_APP_CLIENT_ID` | Output `cognito_app_client_id` da stack 04 |
| `DB_HOST` | DNS do RDS |
| `DB_PORT` | Opcional. Padrão 5432 |
| `DB_USERNAME` | Opcional. Padrão `register_user` |
| `DB_PASSWORD` | Senha do usuário dedicado |
| `DB_SSL_ROOT_CERT` | Caminho para o bundle CA do RDS montado no contêiner |

O perfil prod conecta ao `ourcar_shop_register_db` com `sslmode=verify-full` e usa a cadeia de credenciais AWS do SDK. No EKS, associe a role IRSA do Register à ServiceAccount. As operações administrativas de confirmação usam `AdminGetUser` e `AdminAddUserToGroup`. O grupo ADMIN deve ser atribuído administrativamente no Cognito. A stack de borda existente publica apenas o POST de cadastro para o Register. Para expor confirmação, login, consulta e alteração externamente, publique as novas rotas na borda e no ingress durante a implantação.

A migration preserva os dados das contas existentes. Contas locais antigas continuam utilizáveis em local. Compradores legados precisam de vinculação administrativa verificada antes de acessar pelo Cognito. O serviço nunca vincula uma conta por coincidência de e-mail. A reserva do registro e o vínculo com o sub usam uma transação PostgreSQL única. Em caso de resposta ambígua ou falha de commit após Cognito aceitar o cadastro, um operador autorizado deve reconciliar a identidade órfã no pool antes de repetir o cadastro.
