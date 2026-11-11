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
| Patel, Ayush | Backend, Persistence | 7h | 7h | - | - | - | - |
| Rehman, Hamza | Use-case documentation and wiki | 6h | 6h | - | - | - | - |

## Testing

### Required local configuration

The persistence tests use the PostgreSQL database configured in
`src/main/resources/application.properties`.

- Java 27
- PostgreSQL running locally
- Database named `hardware_store_manager`
- PostgreSQL username: `postgres`
- PostgreSQL password: `123456`

The configured datasource URL is:

```text
jdbc:postgresql://localhost:5432/hardware_store_manager
```

### Testing summary

The repository test suite covers all project repositories. Each test verifies
that the persistence layer can save and retrieve an object, its attributes,
and its applicable entity references.

Each repository test clears the database before and after execution so that
test data does not affect other tests.


## Account and workshop APIs

See the [existing wiki endpoint reference](https://github.com/McGill-ECSE321-F26/ecse321-project-07/wiki/RESTful-service-endpoints) for account routes, password/session rules, workshop registration, and demo-payment limitations.
