Automated Smart Parking Management System

A full-stack parking lot management and POS web app built with Spring Boot, MySQL, and React. Built for smooth day-to-day gate operations with separate operator shifts, voice guidance, QR exit receipts, and 80mm thermal printer support.

Links & Demo

•  Video Walkthrough: 

<https://github.com/user-attachments/assets/1e84462c-76bb-4b9b-ad39-dee7c578b725>

• Live Websit: [PASTE YOUR DEMO VIDEO LINK OR DRAG & DROP .MP4 HERE]

What It Does


• Separate Gate Terminals: Entry Gate, Exit Gate, and Admin Panel have their own login screens. Operators can only sign in to their assigned gate.
• Entry Gate Counter: Live clock, last 3 vehicle movements of the day, automatic VIP plate detection, voice announcements, and printable 80mm thermal entry tokens.
• Exit Gate & QR Billing: Calculates parking time and hourly rates (Bike: Rs. 30/hr, Car: Rs. 50/hr, Big Vehicle: Rs. 100/hr), generates an 80mm thermal receipt with a scannable QR code, and auto-resets the payment form after printing.
• Live 10-Slot Monitor: Read-only board showing available slots in green and parked slots in red with live running timers.
• Admin Reports: Saves daily vehicle counts and revenue in MySQL, reads out live end-of-day totals, and generates a 30-day monthly summary automatically.

Security & Code Checks

• Auth & Sessions: JWT tokens stored in HttpOnly + Secure cookies, BCrypt password hashing, CSRF protection, and token revocation on logout.
• Database: MySQL 8.0 over an SSL/TLS encrypted connection.
• Code Audits: Scanned with GitHub CodeQL (0 alerts) and Codacy (0 security issues, 3% code duplication).

How I Built It

I built this project using AI-assisted development alongside my own system planning, security fixes, and testing. I laid out the database tables, gate rules, billing logic, and thermal print requirements first, used AI to speed up coding, and manually tested and fixed security and UI issues found during code scans.

Tech Stack

• Backend: Java 21, Spring Boot 3.4, Spring Security, Spring Data JPA
• Database: MySQL 8.0
• Frontend: React (Vite), Web Speech API, qrcode.react, CSS (80mm print layout)

Run It Locally

1. MySQL: Start MySQL on port 3306 and set your local DB_PASSWORD and JWT_SECRET environment variables (or add them locally in application.properties).
2. Backend: Open /Backend in NetBeans or run mvn spring-boot:run (http://localhost:8080).
3. Frontend: Inside /Frontend, run npm install && npm run dev (http://localhost:5173).
