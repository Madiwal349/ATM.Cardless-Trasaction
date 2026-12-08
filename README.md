# Facial Biometric Cardless ATM - Java Spring Boot

This is the Java/Spring Boot conversion of the uploaded Python Flask project.

Original Python project features:
- Mobile-number lookup
- Face authentication using camera
- Bank/account selection
- PIN validation
- PIN generation
- Balance inquiry
- Withdrawal
- Deposit screen
- Bank-to-bank transfer
- Transaction history
- Email transaction alerts

Java version:
- Frontend: HTML + CSS + JavaScript
- Backend: Java 17 + Spring Boot
- Database: MySQL + Spring Data JPA
- Face recognition: OpenCV LBPH + Haar cascade
- Camera: browser getUserMedia()
- API: REST

## 1. Requirements

Install:
- JDK 17+
- Maven 3.9+
- MySQL 8+
- Chrome/Edge with camera permission

## 2. Face cascade

Download the OpenCV file:
haarcascade_frontalface_default.xml

Put it in the project root beside pom.xml.

## 3. Database

The application is configured for:
host=localhost
database=atmdata
user=root
password=root123

Change src/main/resources/application.properties if your MySQL credentials differ.

## 4. Run

mvn spring-boot:run

Open:
http://localhost:8080/

## 5. First use

1. Open Face Enrollment.
2. Enter name, mobile and email.
3. Allow camera.
4. Capture a clear face.
5. The face model is trained.
6. Return to the ATM page.
7. Enter the registered mobile number.
8. Scan the same face.
9. On success, ATM menu opens.
10. Select bank and perform balance, withdrawal, transfer or history.

## Important security note

This is a college/demo project and not a production banking system. Real ATM systems require secure biometric matching, liveness detection, encrypted biometric templates, hardware security modules, audited authorization, rate limiting, PIN hashing, transaction controls and regulatory compliance.
