# 💼 NextHire (JobPrep Platform)

**Desktop Career, CV Builder, Recruitment & AI Interview Preparation Platform**

NextHire is a full-featured **Java 21 / JavaFX 21** desktop application backed by **MySQL**, **iTextPDF**, and **Google Gemini AI** to help candidates build CVs, track job applications, prepare for interviews, and allow recruiters & admins to manage offers and candidates.

---

## ✨ Key Features

- **Role-Based Experience**: Candidate / Student, Recruiter, and Admin dashboards (`AdminDashboardController`, `DashboardController`).
- **CV Builder & PDF Export**: Create, manage, and export structured CVs (skills, languages, education, experience, certifications) to PDF via **iTextPDF**.
- **AI Career Assistant**: Integrated **Gemini AI** assistant (`IAAssistantController`) for CV review, strengths/weaknesses feedback, and interview prep.
- **Job Offers & Applications**: Browse offers (`OffresController`), submit applications, and track status (`CandidaturesController`).
- **Bilingual Support (FR / EN)** & **Theme Management**: Dynamic `LanguageManager` (`i18n/messages_fr.properties`, `messages_en.properties`) and `ThemeManager`.

---

## 🛠️ Tech Stack

- **Java 21** & **JavaFX 21** (`javafx-controls`, `javafx-fxml`, `javafx-swing`)
- **MySQL 8** (`mysql-connector-java`)
- **iTextPDF 5.5** (PDF CV generation)
- **Google Gemini API** + **Gson** (AI career & CV assistant)
- **Maven**

---

## 🚀 Setup & Run Locally

### 1. Database Setup
Import the provided SQL schema into MySQL:
```sql
CREATE DATABASE IF NOT EXISTS jobprep_db;
USE jobprep_db;
-- Import "base job.sql"
```

### 2. Configuration
Copy `config.properties.example` to `config.properties` and set your local credentials:
```properties
DB_URL=jdbc:mysql://localhost:3306/jobprep_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
DB_USER=root
DB_PASS=your_mysql_password
GEMINI_API_KEY=your_gemini_api_key
```
*(Alternatively, set `DB_URL`, `DB_USER`, `DB_PASS`, and `GEMINI_API_KEY` as environment variables.)*

### 3. Run with Maven
```bash
mvn clean javafx:run
```
