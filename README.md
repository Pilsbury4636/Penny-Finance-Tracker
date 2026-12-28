# Penny

[![Tests](https://github.com/Pilsbury4636/finance/actions/workflows/tests.yml/badge.svg?branch=main)](https://github.com/Pilsbury4636/finance/actions/workflows/tests.yml)

A personal finance app: accounts, categories, transactions and transfers. The API is Java with Spring Boot and
PostgreSQL. The website, in `web/`, is React with TypeScript.

**Try the demo** on the login page gives each visitor their own user with sample data. It lasts as long as a login,
and the next demo that starts deletes the ones that have ended.

## First time

You need Java 25, Docker Desktop and Node.js.

1. Copy `.env.example` to `.env` and fill it in. Git ignores `.env`, so the secrets stay on your computer.
   - `DB_PASSWORD`: any long password. The database keeps the one it was first started with.
   - `JWT_SECRET`: 32 random bytes in Base64, which sign the login tokens.
2. Run `npm.cmd install` in `web`.

## Start it

Open Docker Desktop, then in the main folder:

```powershell
docker compose up -d
.\gradlew.bat bootRun
```

In a second terminal:

```powershell
cd web
npm.cmd run dev
```

The website is at http://localhost:5173. It passes `/api` requests on to the API at http://localhost:8080.

Never run `docker compose down -v`: it deletes all your data.

## Test it

```powershell
.\gradlew.bat test
```

These need Docker, and use their own temporary database. For the website, in `web`:

```powershell
npm.cmd test
npm.cmd run lint
npm.cmd run build
```

GitHub runs all of these on every push. See `.github/workflows/tests.yml`.

## Change the database

Add a new file in `src/main/resources/db/migration`, such as `V4__add_budgets.sql`. The API runs it at the
next start. Never edit a file that has already run.

## Before going online

- Use HTTPS. The login cookie needs it.
- Set a new `DB_PASSWORD` and `JWT_SECRET` on the server.
- Set `spring.jpa.show-sql=false`.
- Send `index.html` for every address that isn't a file or under `/api`. Otherwise refreshing `/spending` fails.
- Let visitors reach the API only through your proxy, and check that it sends `X-Forwarded-For`. If the proxy
  has a public address, list it in `server.tomcat.remoteip.internal-proxies`. Otherwise the login and sign-up
  limits count all visitors as one.
