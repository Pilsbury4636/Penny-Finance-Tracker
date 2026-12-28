# Penny

[![Tests](https://github.com/Pilsbury4636/Penny-Finance-Tracker/actions/workflows/tests.yml/badge.svg?branch=main)](https://github.com/Pilsbury4636/Penny-Finance-Tracker/actions/workflows/tests.yml)

A personal finance app that shows what you have, what you owe and where your money goes.

**[Open Penny at trackpenny.app](https://trackpenny.app)** and choose **Try the demo**. You get your own sample
accounts to change as you like, with no sign-up.

![The accounts screen: the total balance, split by account](docs/accounts.png)

| One account | Spending by month | On a phone |
|---|---|---|
| ![An account's balance and its transactions](docs/transactions.png) | ![Spending for a month, by category](docs/spending.png) | <img src="docs/phone.png" alt="The accounts screen on a phone" width="200"> |

## What it does

- Tracks checking, savings, credit card, cash and investment accounts
- Records income, expenses and transfers between accounts
- Shows each month's spending by categories you create yourself
- Imports transactions from a bank's CSV file, and skips the ones it already has
- Sets a monthly budget for a category and shows how much is left

## Built with

- **API:** Java 25, Spring Boot 4, Spring Security, PostgreSQL 16, Flyway
- **Website:** React 19, TypeScript, Vite
- **Tests:** JUnit and Testcontainers for the API, Vitest and Testing Library for the website, all run by GitHub Actions
- **Hosting:** AWS (EC2, RDS, Parameter Store, IAM) with Caddy

## How it runs on AWS

```mermaid
flowchart LR
    browser[Browser] -->|HTTPS| caddy
    subgraph aws[AWS]
        subgraph ec2[EC2 server]
            caddy[Caddy: HTTPS and website files] -->|/api| api[Spring Boot API]
        end
        api -->|private network| rds[(RDS PostgreSQL)]
        api -->|reads secrets at start| ssm[Parameter Store]
    end
```

The database has no public address and accepts connections only from the server. The server's IAM role can read
Penny's secrets and no others. Every push to `main` that passes the tests is published by GitHub Actions, which gets
short-lived access to AWS instead of a stored key. The steps are in [deploy/README.md](deploy/README.md).

## Known limits

- Login limits are counted in memory, so they reset on a restart and suit a single server.
- Publishing a new version takes the site down for about 20 seconds.

## Run it yourself

You need Java 25, Docker Desktop and Node.js. The commands are for Windows PowerShell.

1. Copy `.env.example` to `.env`, which Git ignores, and fill it in:
   - `DB_PASSWORD`: any long password. The database keeps the one it was first started with.
   - `JWT_SECRET`: 32 random bytes in Base64, which sign the login tokens. This makes one:

     ```powershell
     $b = New-Object byte[] 32; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)
     ```

2. Start the database and the API:

   ```powershell
   docker compose up -d
   .\gradlew.bat bootRun
   ```

3. In a second terminal, start the website, then open http://localhost:5173:

   ```powershell
   cd web
   npm.cmd install
   npm.cmd run dev
   ```

`docker compose down -v` deletes all your data.

## Test it

The API tests need Docker and use their own temporary database.

```powershell
.\gradlew.bat test
```

For the website, in `web`:

```powershell
npm.cmd test
npm.cmd run lint
npm.cmd run build
```

## Change the database

Add a new file in `src/main/resources/db/migration`, such as `V7__add_notes.sql`. The API runs it at the next
start. Never edit a file that has already run.
