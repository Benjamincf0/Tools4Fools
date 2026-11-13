# ECSE 321 Project - Team 7

Our project is a hardware-store management system for tool rentals and training workshops. Customers and employees can browse and rent tools, register for workshops, and receive applicable bundle discounts and loyalty incentives. Employees record tool returns and inspections, while the manager maintains inventory and schedules workshops. Deliverable 1 covers the requirements, use cases, domain model, PostgreSQL persistence, persistence tests, and build system.

Our [project wiki](https://github.com/McGill-ECSE321-F26/ecse321-project-07/wiki) provides important information about our system, including 
- use-case diagrams
- a UML class diagram
- [D1 project report: meeting notes and key design decisions](https://github.com/McGill-ECSE321-F26/ecse321-project-07/wiki/Project-Report)

The above list will be updated in the (likely) scenario our wiki gets updated with more information.

## Overview

**Team Organization**
| Name | Role | Total Time Spent | D1 | D2 | D3 | D4 | Presentation |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Cloutier, Dominic | Persistence Layer QA | 19h | 7h | 12h | - | - |
| Curis-Friedman, Benjamin | Fullstack dev, QA | 18h | 6h | 12h | - | - | - |
| Jradi, Justin | Persistence Layer QA | 10h | 10h | - | - | - | - |
| Marinenko, Yaroslav | QA, Frontend | 5h | 5h | - | - | - | - |
| Patel, Ayush | Backend, Persistence | 15h | 7h | 8h | - | - | - |
| Rehman, Hamza | Use-case documentation and wiki | 6h | 6h | - | - | - | - |

## Testing

### Required local configuration

During tests, `src/test/resources/application.properties` replaces
`src/main/resources/application.properties`. It points every test at a
separate PostgreSQL database, `hardware_store_manager_test`, so the
application's own database, `hardware_store_manager`, is never used by the
tests.

- Java 27
- PostgreSQL running locally
- One-time setup: create the test database with
  `createdb -U postgres hardware_store_manager_test`

The test file has its own PostgreSQL username and password (default
`postgres` / `123456`). If your local password is different, set it in both
`src/main/resources/application.properties` and
`src/test/resources/application.properties`, and don't commit either change.
The test tables are created from the code at the start of each test run and
dropped at the end.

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

Each repository test clears its tables in the test database before and after
execution so that test data does not affect other tests.


## Account and workshop APIs

See the [existing wiki endpoint reference](https://github.com/McGill-ECSE321-F26/ecse321-project-07/wiki/RESTful-service-endpoints) for account routes, password/session rules, workshop registration, and demo-payment limitations.
