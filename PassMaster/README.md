# PassMaster — Online Ticket Booking System

Full-stack ticket booking platform built with **React + Tailwind CSS + Spring Boot + MySQL**.

## Theme & Design
- **Dark Charcoal + Brown + Silver/Yellow** color system with Dark/Light mode toggle.
- Clean, straightforward UI with zero complex animations.

## Tech Stack
- **Frontend**: React 18, Vite, Tailwind CSS, Recharts, QRCode.react, jsPDF
- **Backend**: Spring Boot 3.2.3 (Java 21), Spring Security + JWT, Spring Data JPA
- **Database**: MySQL 8 (`passmaster_db`, auto-created on startup)
- **Integrations**: Gemini AI API (Recommendations + Support Chatbot), Razorpay Checkout (with built-in Test Sandbox fallback), Google Login (with Sandbox fallback)

## Demo Credentials
- **Customer**: `demo@passmaster.in` / `demo123`
- **Admin**: `admin@passmaster.in` / `admin123`
- **Promo Codes**: `PASS10`, `VIP20`, `WELCOME15`
- **Referral Code**: `AARA2026`

## Configuration (`backend/src/main/resources/application.properties`)
Update MySQL password if different from `root` (or set `MYSQL_PASSWORD` env var):
- `spring.datasource.username=${MYSQL_USER:root}`
- `spring.datasource.password=${MYSQL_PASSWORD:root}`

## Running Locally
1. **Backend** (port `8080`):
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Java\jdk-21.0.11"
   cd backend
   & "C:\Users\shlok mishra\.m2\wrapper\dists\apache-maven-3.9.16\0daed3be3ebd1c706f0e69e8b07c6b73f5cc4ea3dfce72a8d0ec2e849ca2ddb0\bin\mvn.cmd" spring-boot:run
   ```
2. **Frontend** (port `5173`):
   ```powershell
   cd frontend
   npm run dev
   ```

