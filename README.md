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

**1. Banco** — crie o schema e carregue os dados de exemplo:

```bash
sqlplus usuario/senha@//localhost:1521/XE @DDL.sql
sqlplus usuario/senha@//localhost:1521/XE @DML.sql
```

**2. Credenciais** — crie um `.env` na raiz (não versionado):

```dotenv
DB_URL=jdbc:oracle:thin:@localhost:1521:XE
DB_USER=seu_usuario
DB_PASS=sua_senha
```

**3. Compilar e executar:**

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

## Estrutura

```
src/main/java/
├── app/       # SystemApp: menu, fluxo de testes e CRUD interativo
├── dao/       # um DAO por agregado
├── db/        # OracleConnection (configuração via .env)
├── model/     # entidades do domínio
└── report/    # formatação de relatórios

DDL.sql / DML.sql   # schema e massa de dados
lib/                # ojdbc11 e dotenv-java (cópias locais)
```

## Observações

- Os dados de exemplo usam personagens fictícios (DuckTales) — nenhum dado real.
- `data.txt` e `data_test.txt` são exportações de referência do estado do banco após o `DML.sql`.
- As credenciais do Oracle vêm do `.env`; nenhuma senha fica no repositório.

## Equipe

Arthur Corrêa · Yasmin Kimura · André Luiz Flores · Kevin Benevides

Projeto acadêmico da FIAP — Domain Driven Design, 2025.
