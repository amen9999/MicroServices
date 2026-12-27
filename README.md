# Library Microservices

[![CI](https://github.com/amen9999/MicroServices/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/amen9999/MicroServices/actions/workflows/ci.yml)

A small library application built with microservices: members borrow books through a secured API gateway. The services find each other with Eureka, and the application keeps working when one of them is down.

This was a college team project for a software architecture and microservices course.

![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.2-6DB33F?logo=springboot&logoColor=white)
![Spring Cloud](https://img.shields.io/badge/Spring_Cloud-2026.0-6DB33F?logo=spring&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-18-4169E1?logo=postgresql&logoColor=white)
![Docker Compose](https://img.shields.io/badge/Docker_Compose-2496ED?logo=docker&logoColor=white)
![Prometheus](https://img.shields.io/badge/Prometheus-3.17-E6522C?logo=prometheus&logoColor=white)
![Grafana](https://img.shields.io/badge/Grafana-13.4-F46800?logo=grafana&logoColor=white)

## Architecture

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/architecture-dark.svg">
  <img alt="The client calls the API gateway, which checks the token, finds the services in Eureka and routes to member-service or book-service. The two services call each other over REST, and each has its own PostgreSQL database. Prometheus and Grafana monitor the services." src="docs/images/architecture-light.svg">
</picture>

| Service | Role | Port |
|---|---|---|
| **gateway-service** | The only entry point: login, token check and routing | 8888 |
| **member-service** | Members and their loans | internal |
| **book-service** | Books | internal |
| **discovery-server** | Eureka registry, where the services register | 8761 |

- **Independent services:** each one has its own Dockerfile and Maven project, and each business service has its own PostgreSQL database. Flyway creates the tables.
- **Security:** the gateway gives a JWT after login and refuses requests without a valid one. The two business services are not reachable from outside Docker.
- **Resilience:** to lend a book, member-service calls book-service with a 2-second timeout and up to 3 tries. If the calls keep failing, a circuit breaker stops them for 10 seconds, so users get an answer at once.
- **Consistent data:** a book that is on loan can't be deleted. book-service asks member-service first, and keeps the book if it gets no answer.
- **Clear errors:** a missing book is a `404`, borrowing or deleting a book that is on loan is a `409`, and a service that is down is a `503`.

## Run it

You need Docker, with about 3 GB of free memory.

```bash
git clone https://github.com/amen9999/MicroServices.git
cd MicroServices
cp .env.example .env
```

Open `.env` and fill in the three empty values. Then start everything:

```bash
docker compose up -d --build --wait
```

The services need about 10 more seconds to find each other. Then open:

| Page | Address |
|---|---|
| API (Swagger UI) | <http://localhost:8888/swagger-ui.html> |
| Eureka | <http://localhost:8761> |
| Grafana (same account as the API) | <http://localhost:3000> |
| Prometheus | <http://localhost:9090> |

To stop: `docker compose down`. The data is kept for the next start. To delete it too, add `-v`.

## Try the API

In Swagger UI:

1. Select **gateway-service** at the top right, and run `POST /auth/login` with the username and password from your `.env`.
2. Copy the `accessToken` from the answer.
3. Select **member-service**, click **Authorize** and paste the token.
4. Run `POST /members/1/loans` with `{"bookId": 1}`: Amen borrows *Le Petit Prince*.

![Swagger UI with the endpoints for members and loans](docs/images/swagger.png)

| Method | Path | Action |
|---|---|---|
| POST | `/auth/login` | Get a token, valid for 1 hour |
| GET, POST | `/books` | List or add books |
| GET, DELETE | `/books/{id}` | Read a book, or delete it if it is not on loan |
| GET, POST | `/members` | List or add members |
| GET | `/members/{id}` | Read a member |
| GET, POST | `/members/{memberId}/loans` | List the loans of a member, or borrow a book |
| DELETE | `/members/{memberId}/loans/{loanId}` | Return a book |

## What happens when a service is down

Stop book-service, then try to borrow a few books:

```bash
docker compose stop book-service
```

Borrowing answers `503` with a clear message, while members and their current loans still work. Grafana shows the outage and the open circuit breaker:

![Grafana during an outage: book-service is down, the circuit breaker is open and the errors go up](docs/images/grafana-outage.png)

Start it again with `docker compose start book-service`, and borrowing works again after a few seconds.

## Tests

```bash
./mvnw verify              # Windows: .\mvnw.cmd verify
./scripts/smoke-test.sh    # on the running stack, needs Bash and jq
```

- The first command needs Java 21 and Docker, which starts a real PostgreSQL for the tests. It tests each service alone, including retries, slow answers and the circuit breaker.
- The second one uses the whole application through the gateway, and stops book-service to test an outage.

GitHub Actions runs both on each push.

## Project structure

```text
discovery-server/     Eureka registry
gateway-service/      login, security and routes
book-service/         books
member-service/       members and loans
monitoring/           Prometheus settings and the Grafana dashboard
scripts/              test of the whole application
docker-compose.yml    starts everything
.github/workflows/    automatic checks
```

## Limitations

- There is one account, set in `.env`, without user registration or roles.
- Inside Docker, the business services trust the gateway and don't check the token again.
- If a book is borrowed and deleted at the very same moment, the loan can be saved after the check. Preventing this would need a reservation step in book-service.
- The setup uses HTTP and is meant for a local computer.

## License

[MIT](LICENSE)
