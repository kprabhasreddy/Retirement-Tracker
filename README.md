# Employee Retirement Contribution Tracker

A full-stack 401(k)-style retirement contribution tracking application demonstrating proficiency in Java Core, Java Advanced, Spring Boot, Apache Tapestry, and GWT.

## Features

- **User Authentication**: Secure login/registration with role-based access control
- **Contribution Tracking**: Add and manage pre-tax and Roth contributions
- **Employer Match Calculation**: Automatic 50% match up to 6% of salary
- **IRS Limit Validation**: Enforces annual contribution limits ($22,500 + catch-up)
- **Vesting Tracking**: Progressive vesting schedule (20% per year)
- **Report Generation**: PDF and CSV reports for annual statements
- **Admin Dashboard**: Employee management, audit logs, CSV bulk import
- **Real-time Calculator**: GWT widget for "what-if" contribution scenarios

## Tech Stack

| Layer | Technology |
|-------|------------|
| Backend | Java 17, Spring Boot 3.2 |
| Security | Spring Security |
| Data | Spring Data JPA, H2/PostgreSQL |
| Batch | Spring Batch (CSV imports) |
| Web UI | Apache Tapestry 5.8 |
| Rich Client | GWT 2.10 |
| Testing | JUnit 5, Mockito |
| Build | Maven |

## Project Structure

```
retirement-tracker/
├── src/main/java/com/retirement/
│   ├── config/          # Spring configurations
│   ├── model/           # JPA entities
│   ├── repository/      # Spring Data repositories
│   ├── service/         # Business logic
│   ├── controller/      # REST controllers
│   ├── security/        # Spring Security
│   ├── batch/           # Spring Batch jobs
│   ├── exception/       # Custom exceptions
│   └── tapestry/        # Tapestry pages/components
├── src/main/resources/
│   ├── application.yml  # Configuration
│   └── templates/       # Tapestry templates
├── gwt-client/          # GWT module
└── src/test/            # Tests
```

## Quick Start

### Prerequisites

- Java 17+
- Maven 3.8+
- (Optional) PostgreSQL for production

### Run the Application

```bash
# Clone and navigate to project
cd retirement-tracker

# Build the project
mvn clean install

# Run with embedded Tomcat
mvn spring-boot:run

# Or run the JAR
java -jar target/retirement-tracker-1.0.0-SNAPSHOT.war
```

### Access the Application

- **URL**: http://localhost:8080
- **H2 Console**: http://localhost:8080/h2-console

### Sample Credentials

| Role | Username | Password |
|------|----------|----------|
| Admin | admin | admin123 |
| Employee | jsmith | password123 |
| Employee | jdoe | password123 |

## API Endpoints

### Authentication
- `POST /api/auth/register` - Register new employee
- `POST /api/auth/login` - Login
- `GET /api/auth/me` - Get current user

### Contributions
- `GET /api/contributions` - List my contributions
- `POST /api/contributions` - Add contribution
- `POST /api/contributions/simulate-match` - Simulate match
- `GET /api/contributions/ytd` - Year-to-date total
- `GET /api/contributions/remaining` - Remaining allowance

### Account
- `GET /api/account` - Get account summary
- `GET /api/account/balance` - Get balance
- `POST /api/account/update-vesting` - Update vesting

### Reports
- `GET /api/reports/yearly/pdf` - Download PDF statement
- `GET /api/reports/yearly/csv` - Download CSV

### Admin (ADMIN role required)
- `GET /api/admin/employees` - List all employees
- `POST /api/admin/import/employees` - Import CSV
- `GET /api/admin/audit` - View audit logs
- `GET /api/admin/statistics` - Plan statistics

## Business Rules

### Contribution Limits (2023)
- Annual limit: $22,500
- Catch-up (age 50+): Additional $7,500

### Employer Match
- 50% of employee contribution
- Up to 6% of salary
- Example: $100,000 salary, $4,000 contribution = $2,000 match

### Vesting Schedule
| Years of Service | Vesting % |
|------------------|-----------|
| 1 | 20% |
| 2 | 40% |
| 3 | 60% |
| 4 | 80% |
| 5+ | 100% |

## Configuration

Key settings in `application.yml`:

```yaml
retirement:
  contribution:
    annual-limit: 22500
    catch-up-limit: 7500
  match:
    percentage: 50
    max-salary-percentage: 6
```

## Testing

```bash
# Run all tests
mvn test

# Run with coverage
mvn test jacoco:report
```

## CSV Import Format

```csv
username,password,email,firstName,lastName,salary,hireDate,dateOfBirth
jsmith,password123,john.smith@example.com,John,Smith,75000.00,2020-01-15,1985-03-20
```

## Architecture Highlights

### Java Core
- OOP with inheritance (Contribution types)
- Collections (ArrayList for histories)
- Custom exceptions (InvalidContributionException)

### Java Advanced
- Streams/Lambdas (filtering, aggregations)
- BigDecimal (financial precision)
- CompletableFuture (async operations)
- ReentrantLock (thread-safe updates)
- Optional (null safety)

### Spring
- Spring Boot (auto-configuration)
- Spring Security (authentication, authorization)
- Spring Data JPA (ORM)
- Spring Batch (CSV processing)
- @Scheduled (periodic tasks)

### Tapestry
- Component-based pages
- Form validation
- AJAX zones

### GWT
- Client-side widgets
- EventBus pattern
- CellTable for data grids

## License

This project is for demonstration purposes only.
