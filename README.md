# VOLTZ — gestão de criptoativos (Java + Oracle)

Sistema de console para administrar uma operação de criptoativos: usuários, empresas, carteiras, ativos, preços de mercado e transações. Desenvolvido como entrega de **Domain Driven Design** na FIAP, com persistência em **Oracle** via JDBC e um menu interativo de CRUD para cada entidade.

**Stack:** Java 21 · Maven · JDBC (ojdbc11) · Oracle Database · dotenv-java · JUnit 5

---

## Modelo de domínio

| Entidade | Papel |
|---|---|
| `User` | titular da conta |
| `Company` | pessoa jurídica que opera na plataforma |
| `CryptoAsset` | ativo negociado (BTC, ETH, …) |
| `Wallet` | carteira do usuário |
| `Market` | preço de mercado do ativo |
| `Transaction` | compra, venda ou transferência |
| `UserCompanyRelation` | vínculo entre usuário e empresa |
| `CompanyCryptoAsset` | alocação de ativos por empresa |
| `WalletCryptoAsset` | saldo de ativo em cada carteira |

O código segue a separação `model → dao → db`, com uma classe `Entity` base, DAOs por agregado e uma camada de `report` para saída formatada.

## Como rodar

### Pré-requisitos

- Java 21 e Maven
- Docker e Docker Compose **ou** um Oracle XE/Enterprise local

### 1. Banco com Docker (recomendado)

```bash
cp .env.example .env   # preencha DB_PASS com uma senha local (só local)
docker compose up -d
docker compose logs -f oracle   # aguarde "DATABASE IS READY TO USE!" (1–2 min na 1ª vez)
```

Com o Oracle pronto, copie os scripts para dentro do container e execute-os conectado como `SYSTEM` (o `sqlplus` pedirá a senha — use o mesmo `DB_PASS` do `.env`):

```bash
docker cp DDL.sql voltz-oracle:/tmp/DDL.sql
docker cp DML.sql voltz-oracle:/tmp/DML.sql
docker exec -it voltz-oracle sqlplus system@//localhost:1521/XE @/tmp/DDL.sql
docker exec -it voltz-oracle sqlplus system@//localhost:1521/XE @/tmp/DML.sql
```

Para parar o banco sem apagar os dados: `docker compose stop`. Para apagar tudo e recomeçar do zero: `docker compose down -v`.

### 1b. Banco sem Docker

Com um Oracle local instalado, execute conectado como o usuário do schema (ex.: `SYSTEM`):

```bash
sqlplus system@//localhost:1521/XE @DDL.sql
sqlplus system@//localhost:1521/XE @DML.sql
```

Não há `CREATE DATABASE` nem `USE` no Oracle: o schema é o usuário da conexão. Os scripts `DDL.sql`/`DML.sql` já estão em sintaxe Oracle (ver "O que mudou" abaixo) e o `DDL.sql` é reexecutável.

### 2. Credenciais da aplicação

O `.env` na raiz (não versionado) alimenta a conexão JDBC:

```dotenv
DB_URL=jdbc:oracle:thin:@localhost:1521/XE
DB_USER=system
DB_PASS=<a mesma senha local do passo 1>
```

### 3. Compilar e executar

```bash
mvn clean compile
mvn exec:java -Dexec.mainClass="app.SystemApp"
```

## Menu do sistema

```
MENU PRINCIPAL
1. Executar testes automáticos (com saída visual)
2. Executar testes automáticos (sem saída visual)
3. CRUD interativo - gerenciar dados
0. Sair
```

O CRUD cobre as nove entidades do domínio, além de recarregar o cache local e gerar relatórios.

## Senhas do seed

- O `DML.sql` traz **hashes BCrypt reais** para os 4 usuários do seed (`$2a$10$...`, custo 10). Nenhuma senha em texto claro está no repositório.
- A senha demo correspondente é definida pela equipe e **não é versionada** — está no gerenciador de senhas do grupo. Trocar a senha demo = gerar 4 hashes novos e substituir as 4 linhas `INSERT INTO users` do `DML.sql`.
- A aplicação trata senha sempre por hash: `util/PasswordUtil` (`hash`, `verify`, `isHash`) é usado em `User.insert()` e `User.update()`, então o que vai para a coluna `password` é o hash, nunca o texto digitado. `User.verifyPassword(String)` confere a senha contra o hash gravado e **falha fechada**: hash inválido, legado ou texto claro no banco → `false`.
- Para gerar hashes novos sem sair do projeto (o `jbcrypt 0.4` já é dependência do `pom.xml`):

  ```bash
  mvn -q -DskipTests package
  jshell --class-path target/voltz-crypto-system-1.0.0.jar - <<'EOF'
  import util.PasswordUtil;
  System.out.println(PasswordUtil.hash("senha-nova"));
  EOF
  ```

  Ou com ferramenta externa: `htpasswd -Bnb usuario senha` (use só o `$2y$...`).

## Estrutura

```
src/main/java/
├── app/       # SystemApp: menu, fluxo de testes e CRUD interativo
├── dao/       # um DAO por agregado
├── db/        # OracleConnection (configuração via .env)
├── model/     # entidades do domínio
└── report/    # formatação de relatórios

DDL.sql / DML.sql   # schema e massa de dados
docker-compose.yml  # Oracle XE local
.env.example        # formato das variáveis (sem valores)
lib/                # ojdbc11 e dotenv-java (cópias locais)
```

## O que mudou nesta branch (fix/hermes-linkedin = testabilidade #37 + segurança #36)

- `DML.sql`: os 9 blocos de INSERT multi-linha `VALUES (...),(...),(...)` (MySQL, que o Oracle rejeita com ORA-00933) viraram **34 INSERTs de uma linha**, com os mesmos dados do seed original. O `DML.sql` da #37 ainda tinha a sintaxe MySQL — o teste do Hermes provou que a conversão roda limpo no Oracle XE 21c.
- `DML.sql`: senhas do seed agora são hashes BCrypt reais (`$2a$10$`, custo 10) — o placeholder `HASH_PLACEHOLDER_GERAR_POR_AMBIENTE` do PR #36 saiu.
- `pom.xml`: adicionado `org.mindrot:jbcrypt:0.4`.
- `util/PasswordUtil` (novo): hash/verify de senha com BCrypt; `User.insert()`/`User.update()` gravam o hash e `User.verifyPassword()` confere — o seed passa a ser utilizável, e senha nunca é comparada em texto claro.
- `model/Company`: adicionado `setIdentifier(String)` — o `SystemApp:357` chamava esse método e o projeto **não compilava** (`cannot find symbol`) antes desta correção.
- `DML.sql`: removido `USE Voltz;`, `CURDATE()` → `SYSDATE`, datas literais → `DATE 'AAAA-MM-DD'` (da #37).
- `DDL.sql`: reescrito de sintaxe MySQL para Oracle — sem `CREATE DATABASE`/`USE`, `DROP TABLE IF EXISTS` → blocos PL/SQL reexecutáveis, `int auto_increment` → `NUMBER GENERATED BY DEFAULT ON NULL AS IDENTITY`, `double` → `NUMBER`, `datetime` → `TIMESTAMP`, `VARCHAR` → `VARCHAR2`, `unique key` → `CONSTRAINT ... UNIQUE` com nomes únicos por tabela, comentários `#` → `--`.
- `docker-compose.yml` e `.env.example` (novo): Oracle XE local e formato das variáveis, sem valores reais.
- `.gitignore` (do #36): amplia com `.env.*`, `*.pem`, `*.key`, `*.pfx`, `*.p12` e `*.backup`; `.env.example` segue versionado (exceção `!.env.example`).
- `src/main/java/app/SystemApp.java.backup` apagado (do #36).
- `README.md`: passo a passo local completo e seção sobre as senhas do seed.

## Observações

- Os dados de exemplo usam personagens fictícios (DuckTales) — nenhum dado real.
- `data.txt` e `data_test.txt` são exportações de referência do estado do banco após o `DML.sql`.
- As credenciais do Oracle vêm do `.env`; nenhuma senha fica no repositório.
- O merge de `fix/seguranca-linkedin` nesta branch resolveu o conflito no `DML.sql` mantendo o cabeçalho Oracle da testabilidade e os hashes placeholder da segurança.

## Equipe

Arthur Corrêa · Yasmin Kimura · André Luiz Flores · Kevin Benevides

Projeto acadêmico da FIAP — Domain Driven Design, 2025.
