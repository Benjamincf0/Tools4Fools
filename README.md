# ECSE 321 Project - Team 7

Our project is a hardware-store management system for tool rentals and training workshops. Customers and employees can browse and rent tools, register for workshops, and receive applicable bundle discounts and loyalty incentives. Employees record tool returns and inspections, while the manager maintains inventory and schedules workshops. Deliverable 1 covers the requirements, use cases, domain model, PostgreSQL persistence, persistence tests, and build system.

Our [project wiki](https://github.com/McGill-ECSE321-F26/ecse321-project-07/wiki) provides important information about our system, including 
- use-case diagrams
- a UML class diagram
- [D1 project report: meeting notes and key design decisions](https://github.com/McGill-ECSE321-F26/ecse321-project-07/wiki/Project-Report)

The above list will be updated in the (likely) scenario our wiki gets updated with more information.

## Overview

**Team Organization**
| Name | Role | Total Time Spend | D1 | D2 | D3 | D4 | Presentation |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Cloutier, Dominic | Persistence Layer QA | 7h | 7h | - | - | - |
| Curis-Friedman, Benjamin | Fullstack dev, QA | 6h | 6h | - | - | - | - |
| Jradi, Justin | Persistence Layer QA | 10h | 10h | - | - | - | - |
| Marinenko, Yaroslav | QA, Frontend | 5h | 5h | - | - | - | - |
| Patel, Ayush | Backend, Persistence | 7h | 7h | - | - | - | - |
| Rehman, Hamza | Use-case documentation and wiki | 6h | 6h | - | - | - | - |

## Testing

### Required local configuration

Tests that use a database run with the `test` profile
(`src/test/resources/application-test.properties`), which uses an in-memory H2
database. Running the tests locally only needs Java 27; it never touches the
PostgreSQL database configured in `src/main/resources/application.properties`.
The GitHub Actions workflow overrides the datasource to run the same tests
against PostgreSQL.

### Testing summary

The repository test suite covers all project repositories. Each test verifies
that the persistence layer can save and retrieve an object, its attributes,
and its applicable entity references.

Each repository test clears the database before and after execution so that
test data does not affect other tests.


## Account and workshop APIs

See the [existing wiki endpoint reference](https://github.com/McGill-ECSE321-F26/ecse321-project-07/wiki/RESTful-service-endpoints) for account routes, password/session rules, workshop registration, and demo-payment limitations.
