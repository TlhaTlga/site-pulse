# site-pulse

[![tests](https://github.com/TlhaTlga/site-pulse/actions/workflows/tests.yml/badge.svg)](https://github.com/TlhaTlga/site-pulse/actions/workflows/tests.yml)
![Java 21](https://img.shields.io/badge/Java%2021-E76F00)
![Spring Boot 3](https://img.shields.io/badge/Spring%20Boot%203-6DB33F)
![React 19](https://img.shields.io/badge/React%2019-149ECA)
![PostgreSQL 16](https://img.shields.io/badge/PostgreSQL%2016-4169E1)
[![License](https://img.shields.io/badge/license-MIT-lightgrey)](LICENSE)

Checks your websites regularly and shows if they are up, how fast they answer, and their uptime over the last 24 hours.

![Dashboard with four sites up and two down](docs/dashboard.png)

## Run it

With Docker:

```bash
git clone https://github.com/TlhaTlga/site-pulse.git && cd site-pulse
docker compose up --build
```

Open <http://localhost:8080>. If that port is in use, start it with `PORT=8090 docker compose up --build`.

For development, with Java 21, Maven and Node.js 22 (uses an in-memory database):

```bash
cd backend && mvn spring-boot:run
cd frontend && npm install && npm run dev    # in a second terminal
```

## How it works

```mermaid
flowchart LR
    UI[React dashboard] -->|every 5 s| API[REST API]
    API --> DB[(PostgreSQL)]
    S[Scheduler] -->|which sites are due?| DB
    S -->|one virtual thread per site| W[Websites]
    S -->|save result| DB
```

- **Parallel checks:** each site is checked in its own virtual thread, so a slow site does not hold up the others in its round.
- **Schedule in the database:** each monitor stores its next check time, so a restart does not lose it.
- **Statistics in SQL:** uptime and average are computed by the database instead of loading every row.
- **Honest numbers:** failed checks are not part of the average response time, and 99.99% is never shown as 100%.

| Method | Path | |
|---|---|---|
| GET | `/api/monitors` | All sites with status and statistics |
| POST | `/api/monitors` | Add a site: `name`, `url`, `intervalSeconds` (10 to 3600) |
| GET | `/api/monitors/{id}/checks` | The latest 60 checks |
| DELETE | `/api/monitors/{id}` | Remove a site and its history |

## Tests

```bash
cd backend && mvn test
cd frontend && npm test
```

The backend tests start a small local web server with a good, a broken and a slow page, so they need no internet.

## Limits

There is no login, and the server requests any address you enter. Docker Compose therefore opens the app only on your own computer. Do not put it on the internet as it is.

## Ideas for later

- E-mail or Telegram message when a site goes down
- Warning before an SSL certificate expires

## How it was built

Developed with AI assistance (Claude). Commits written with AI are marked with a `Co-Authored-By` line.
