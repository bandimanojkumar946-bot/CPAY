Cpay – Digital Payment Application

1. Project Overview

Cpay is a digital payment application developed using Java Spring Boot, HTML, CSS, JavaScript, and MySQL.

The main purpose of this project is to provide a simple and user-friendly digital payment platform where users can register, log in, manage their wallet, check their balance, and perform money transfer operations.

2. Technologies Used

Frontend:

- HTML5
- CSS3
- JavaScript

Backend:

- Java 17
- Spring Boot
- Spring Web
- Spring Data JPA / JDBC (as configured)

Database:

- MySQL

Development Tools:

- IntelliJ IDEA
- MySQL Workbench
- Git and GitHub
- Maven

3. Project Features

- User Registration
- User Login
- User Logout
- Secure PIN Management
- Wallet Management
- Balance Checking
- Money Transfer
- Transaction Management

Note: Only features implemented in the source code should be considered completed.

4. Project Structure

Cpay/
│
├── frontend/
│   ├── index.html
│   ├── style.css
│   ├── script.js
│   └── other frontend files
│
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   └── resources/
│   │   └── test/
│   ├── pom.xml
│   └── other backend files
│
├── database/
│   └── cpay.sql
│
└── README.md

5. System Requirements

- Java JDK 17 or above
- MySQL Server
- MySQL Workbench
- IntelliJ IDEA or another Java IDE
- Maven
- Web Browser

6. Database Configuration

1. Install and start MySQL Server.
2. Open MySQL Workbench.
3. Create the Cpay database.
4. Configure the database connection in the Spring Boot application.

Example:

CREATE DATABASE cpay;

Update the database configuration in "application.properties" according to your MySQL username and password.

spring.datasource.url=jdbc:mysql://localhost:3306/cpay
spring.datasource.username=YOUR_USERNAME
spring.datasource.password=YOUR_PASSWORD

Use the actual database configuration required by the project.

7. Backend Execution Steps

1. Open IntelliJ IDEA.
2. Open the Cpay backend project.
3. Make sure Java JDK 17 is configured.
4. Configure the MySQL database.
5. Load Maven dependencies.
6. Run the main Spring Boot application class.
7. Check the console for successful server startup.

8. Frontend Execution Steps

1. Open the frontend project folder.
2. Open the "index.html" file in a browser or use VS Code Live Server.
3. Ensure the backend server is running.
4. Configure the frontend API URL to match the backend server.
5. Test the frontend and backend integration.

9. Application Integration

The frontend communicates with the Java Spring Boot backend through REST APIs.

The backend processes application requests and communicates with the MySQL database.

10. Security

- User authentication.
- Password encryption using BCrypt, if configured.
- JWT-based authentication, if configured.
- Secure PIN handling.

11. Future Enhancements

- Payment Gateway Integration.
- Bank Account Integration.
- QR Code Payments.
- Transaction History.
- Improved Security Features.

12. Conclusion

Cpay is a digital payment application developed as a Java programming project. It combines frontend technologies, Java Spring Boot backend services, and MySQL database management to provide a digital payment application experience.

Project Name: Cpay
Project Type: Java Programming Project
Developed By: Manoj Kumar