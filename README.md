# Hospital Management System

A web-based Hospital Management System developed using Java, Spring Boot, Spring Data JPA, Hibernate, MySQL, and Thymeleaf.

The application provides separate functionalities for Admin, Doctor, and Patient users to manage hospital operations, appointments, medical records, prescriptions, and billing.

## Features

### Admin Module
- Admin login with role-based access.
- Admin dashboard with summary information and recent 5 appointments.
- Add, update, view, and delete doctor details.
- Manage patient information and search patients.
- Add, update, and delete hospital departments.
- Manage appointment information.
- Generate patient bills.
- Update admin profile.

### Doctor Module
- Doctor login and dashboard.
- View assigned appointments.
- Update appointment status.
- View patient information.
- Add and manage patient medical records.
- Add prescriptions with medicine, dosage, duration, and instructions.
- Generate patient bills.
- Update doctor profile.

### Patient Module
- Patient registration and login.
- View available doctors.
- Book appointments by selecting department, doctor, date, and time.
- View appointment details and status.
- View medical records and prescriptions.
- View personal billing information.
- Demo payment functionality.
- Update patient profile.

### Security and Validation
- Separate login for Admin, Doctor, and Patient.
- Role-based access validation.
- BCrypt password hashing.
- Email-based OTP functionality for password recovery.
- Session-based authentication.
- Appointment date and duplicate-slot validation.
- Patient and doctor ownership checks for relevant operations.

### Appointment Management
- Book appointments with doctors.
- Select department, doctor, date, and time.
- Prevent booking for past dates.
- Prevent duplicate doctor appointment slots.
- Manage appointment status.

### Medical Records and Prescriptions
- Doctors can add patient medical records.
- Store diagnosis, record date, and notes.
- Doctors can add prescriptions.
- Patients can view their medical records and prescriptions.

### Billing Management
- Admin and Doctor can generate patient bills.
- Enter service details and amount.
- Manage bill status.
- Patients can view their own bills.
- Demo payment is simulated and is not a real payment gateway.

## Technologies Used

| Technology | Purpose |
|---|---|
| Java 17+ | Programming Language |
| Spring Boot 4.1.1 | Backend Framework |
| Spring MVC | Web Layer |
| Spring Data JPA | Database Operations |
| Hibernate | ORM |
| MySQL 8+ | Database |
| Thymeleaf | Template Engine |
| HTML5 | Frontend Structure |
| CSS3 | Styling |
| Maven | Dependency Management |
| JUnit 5 | Testing |

## Project Structure

```text
Hospital-management/
│
├── src/
│   ├── main/
│   │   ├── java/com/rest/springboot/
│   │   │   ├── controller/
│   │   │   ├── dao/
│   │   │   ├── entity/
│   │   │   └── HospitalManagementApplication.java
│   │   │
│   │   └── resources/
│   │       ├── static/
│   │       │   ├── css/
│   │       │   └── images/
│   │       ├── templates/
│   │       └── application.properties
│   │
│   └── test/
│       └── java/com/rest/springboot/
│           └── HospitalManagementApplicationTests.java
│
├── pom.xml
└── README.md
```

## Requirements

- Java JDK 17 or above.
- MySQL 8 or above.
- Eclipse IDE or another Java IDE.
- Maven.
- Gmail account and App Password for email OTP functionality.

## Database Configuration

1. Start MySQL Server.
2. Create a database named `java11`:

```sql
CREATE DATABASE java11;
```

3. Configure the database credentials using environment variables.

The application uses these environment variables:

```text
DB_PASSWORD=your_mysql_password
GMAIL_USERNAME=your_gmail_address
GMAIL_APP_PASSWORD=your_gmail_app_password
```

Do not upload actual passwords or secret credentials to GitHub.

## How to Run the Project

1. Clone the repository:

```bash
git clone https://github.com/Mayank1624/Hospital-management.git
```

2. Open the project in Eclipse IDE as an existing Maven project.
3. Configure MySQL and the required environment variables.
4. Allow Maven to download the project dependencies.
5. Run `HospitalManagementApplication.java`.
6. Open the application in your browser:

```text
http://localhost:8080
```

## Testing

The project includes a Spring Boot application context test using JUnit 5.

Testing performed during development includes:

- Application startup and database connectivity.
- Admin, Doctor, and Patient login.
- Appointment booking and validation.
- Appointment status management.
- Medical record and prescription operations.
- Billing and demo payment workflow.
- Profile update functionality.

## Future Improvements

- Integration with a real payment gateway.
- Enhanced application security.
- Improved reporting and analytics.
- Additional automated integration tests.

## Author

**Mayank Srivastava**

B.Tech – Computer Science and Engineering

## Project Purpose

This project was developed as a practical learning and portfolio project to demonstrate Java backend development, Spring Boot, database integration, MVC architecture, and full-stack web application development.