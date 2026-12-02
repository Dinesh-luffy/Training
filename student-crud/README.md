# Student CRUD with Spring Security

A Spring Boot web application for creating, viewing, editing, and deleting student records. It uses Thymeleaf, Spring Data JPA, an in-memory H2 database, and Spring Security form login.

## Requirements

- Java 17 or newer
- Maven 3.6.3 or newer

## Run

From this directory, run:

```shell
mvn spring-boot:run
```

Open [http://localhost:8080](http://localhost:8080). Sign in with one of the demo accounts:

| Username | Password | Access |
| --- | --- | --- |
| `admin` | `admin123` | View and manage student records |
| `user` | `user123` | View student records only |

The demo accounts are configured in `SecurityConfig`. Change them before using this application outside a local demo.

## Student fields

- Name (required, up to 100 characters)
- Email (required, valid and unique)
- Course (required, up to 100 characters)
- Age (1–120)

The H2 database is in memory, so student records reset when the application stops. The H2 console is available at `/h2-console` to signed-in administrators; connect with JDBC URL `jdbc:h2:mem:studentdb`, username `sa`, and an empty password.
