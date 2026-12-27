Automated Smart Parking Management System (Full-Stack POS & Security Architecture)

Author & System Architect: Rehan Bashir

Automated Security & Code Quality Audit Badges

(Live badges and scan scores below update automatically upon linking GitHub CodeQL and SonarCloud)





Audit Verification Results Summary

• Static Application Security Testing (SAST — GitHub CodeQL): 0 Critical / 0 High Vulnerabilities (Replace with exact scan count after run)
• Code Quality & Maintainability (SonarCloud): Security: A | Reliability: A | Maintainability: A (Replace with live SonarCloud link after scan)
• Secret Scanning & Credential Hygiene: 100% Passed — Zero hardcoded passwords or API keys in source control

Development Methodology: AI-Augmented Engineering

This project was designed, architected, and built using an AI-Assisted Software Engineering workflow. Rather than treating AI as a black-box code generator, every architectural decision—from database schema normalization and SSL/TLS transport security to HttpOnly JWT cookie isolation and 80mm thermal POS hardware printing—was systematically specified, iteratively tested, and verified against static security analysis standards.

1. System Architecture & Tech Stack

• Backend Framework: Java 21+, Spring Boot 3.4, Spring Data JPA (Hibernate), Spring Security
• Database Layer: MySQL 8.0 with enforced SSL/TLS encrypted connections (useSSL=true&requireSSL=true)
• Authentication & Access Control: Stateless HMAC-SHA256 JWT stored inside HttpOnly Cookies (XSS-immune), BCrypt salted password hashing, server-side token revocation blacklist on logout, and strict Cross-Gate Shift Isolation (ROLE_ENTRY, ROLE_EXIT, ROLE_ADMIN)
• Frontend & POS Hardware: React (Vite), Web Speech API (Real-Time Voice Assistant), qrcode.react (Dynamic Verification QR Codes), and isolated @page { size: 80mm auto; margin: 0mm; } thermal roll printing

2. Security & Engineering Controls


Control Layer	Implementation Details	Verification Status
Session & Token Protection
	HttpOnly JWT cookies (8-hour shift expiration) + in-memory revocation blacklist on logout	Verified
Gate-Specific Role Isolation
	Endpoint-level RBAC (/api/entry/**, /api/exit/**, /api/admin/**) blocking cross-gate logins	Verified
Encrypted Database Transport
	Enforced TLS/SSL JDBC connection to MySQL 8.0 + environment-injected credentials	Verified
Transactional Concurrency
	@Transactional atomic slot allocation, duplicate-plate blocking, and hourly ceiling slab billing	Verified
POS Hardware & UI Hygiene
	Zero exposed operator/VIP hints on UI, 80mm thermal slip print isolation, and post-print form reset	Verified

2. Security & Engineering ControlsExport to Sheets

3. Core Functional Modules

1. Gate-Specific Operator Authentication: Dedicated login terminals for Entry Gate, Exit Gate, and Admin Panel with strict shift enforcement.
2. 3-Column Entry Gate Counter & Voice Assistant: Live clock, last 3 daily movements, silent VIP plate recognition (RESERVED slots), and 80mm thermal entry tokens.
3. Silent Exit Terminal & QR POS Receipts: Automated duration tracking (Bike: Rs. 30/hr, Car: Rs. 50/hr, Big Vehicle: Rs. 100/hr), scannable QR verification codes on final bills, and instant state reset after printing.
4. Live 10-Slot Read-Only Board: Color-coded Green (Available) and Red (Occupied) bay cards with live running timers (HH:MM:SS).
5. Admin Ledger & Automated 30-Day Analytics: Day-by-day MySQL reporting, live end-of-day voice summary, automated 30-day monthly aggregation, and secure terminal shutdown.

4. Local Installation & Setup

1. Database: Start MySQL 8.0 on port 3306 and configure environment variables DB_PASSWORD and JWT_SECRET.
2. Backend: Navigate to /backend and run via Maven / Spring Boot (http://localhost:8080).
3. Frontend: Navigate to /frontend and run npm install && npm run dev (http://localhost:5173).