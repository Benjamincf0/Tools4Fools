# ECSE 321 Project - Team 7

Our project is a hardware-store management system for tool rentals and training workshops. Customers and employees can browse and rent tools, register for workshops, and receive applicable bundle discounts and loyalty incentives. Employees record tool returns and inspections, while the manager maintains inventory and schedules workshops. Deliverable 1 covers the requirements, use cases, domain model, PostgreSQL persistence, persistence tests, and build system.

Our [project wiki](https://github.com/McGill-ECSE321-F26/ecse321-project-07/wiki) provides important information about our system, including 
- Use-case diagrams
- A UML class diagram
- [Project Reports: meeting notes and key design decisions](https://github.com/McGill-ECSE321-F26/ecse321-project-07/wiki/Project-Report)
- [Software Quality Plan and Report](https://github.com/McGill-ECSE321-F26/ecse321-project-07/wiki/Software-Quality-Plan-and-Report)

The above list will be updated in the (likely) scenario our wiki gets updated with more information.

## Overview

**Team Organization**
| Name | Role | Total Time Spent | D1 | D2 | D3 | Presentation |
| --- | --- | --- | --- | --- | --- | --- |
| Cloutier, Dominic | Fullstack dev, QA | 30h | 7h | 12h | 10h | 1h |
| Curis-Friedman, Benjamin | Fullstack dev, QA | 28h | 6h | 12h | 9h | 1h |
| Jradi, Justin | Fullstack Dev | 32h | 10h | 14h | 7h | 1h |
| Marinenko, Yaroslav | QA, Frontend | 25h | 5h | 10h | 9h | 1h |
| Patel, Ayush | Backend, Persistence | 25h | 7h | 8h | 9h | 1h |
| Rehman, Hamza | Use-case documentation and wiki | 26h | 6h | 10h | 9h | 1h |

## Running the demo

With Java 27, Node.js and local PostgreSQL installed and PostgreSQL running, start a fresh local demo from the repository root:

```sh
node demo/start.mjs
```

The command prints the localhost address and demo accounts. See [demo setup](demo/README.md) for prerequisites and [the presentation walkthrough](demo/PRESENTATION.md) for the manager, customer and employee flows.

## Running the backend

The backend requires Java 27 and PostgreSQL. Create a local database named
`hardware_store_manager` and configure its connection in
`src/main/resources/application.properties`. From the project root, run:

```sh
./gradlew bootRun
```

The local API is available at `http://localhost:8080`.

## Deployment

The frontend is deployed at https://ecse321-project-07-frontend.onrender.com.
It serves the Vue application and forwards `/api` requests to the backend.
The Render service uses the `docker.io/domclout/ecse321-frontend:d3` image;
frontend updates require a new image push and a manual Render deploy.

The backend is deployed at https://ecse321-project-07-api.onrender.com.
For example, `GET /workshops` lists upcoming workshops. The base URL has
no public home page, so opening it without logging in returns 401.

## Testing

### Required local configuration

Tests use the same configuration and database as the application:
`src/main/resources/application.properties` and the PostgreSQL database
`hardware_store_manager`. Running the tests clears the tables in that
database, so any local data in it is removed.

- Java 27
- PostgreSQL running locally, with a database named `hardware_store_manager`

The default PostgreSQL username and password are `postgres` / `123456`. If
your local password is different, set it in
`src/main/resources/application.properties` and don't commit that change.

Run all tests with:

```sh
./gradlew test
```

A JaCoCo coverage report is generated after every test run at
`build/reports/jacoco/test/html/index.html`.

The GitHub Actions workflow runs the same tests against its own temporary
PostgreSQL 17 database.

### Testing summary

The repository test suite covers all project repositories. Each test verifies
that the persistence layer can save and retrieve an object, its attributes,
and its applicable entity references.

Each repository test clears its tables in the database before and after
execution so that test data does not affect other tests.

The most recent testing results (including branch coverage) are available [here](https://github.com/McGill-ECSE321-F26/ecse321-project-07/wiki/Software-Quality-Plan-and-Report).


## Account and workshop APIs

See the [existing wiki endpoint reference](https://github.com/McGill-ECSE321-F26/ecse321-project-07/wiki/RESTful-service-endpoints) for account routes, password/session rules, workshop registration, and demo-payment limitations.
