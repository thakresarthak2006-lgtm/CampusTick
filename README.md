# CampusTick 🎓

**An AI-Powered Smart Attendance Management System**

CampusTick is a web-based attendance management platform designed to simplify classroom attendance and student record management.

It provides multiple attendance methods, including manual attendance, face attendance, group photo attendance, and AI-based voice attendance.

Teachers can manage subjects, student enrollment, attendance sessions and records, while students can access their attendance information through a dedicated dashboard.

## 🚀 Features

### Teacher

- Teacher login and dashboard
- Create and manage subjects
- Manage student enrollment
- Start and manage attendance sessions
- Mark manual attendance
- Face-based attendance workflow
- Group photo attendance
- AI-based voice attendance
- View attendance history and summaries

### Student

- Student login and dashboard
- View attendance records
- Check subject-wise attendance
- Access attendance information

### AI-Based Attendance

- Voice-based student identification
- Speech-to-text conversion
- Speaker recognition using registered voice profiles
- Face detection and recognition workflows
- Group photo face detection and review

### Platform

- Role-based user access
- RESTful APIs
- MySQL database integration
- Enrollment validation
- Duplicate attendance prevention
- Separate Python-based AI service

## 🏗️ System Architecture

CampusTick uses Java Spring Boot as its main backend and Python FastAPI as a separate service for voice AI processing.

```text
              TEACHER / STUDENT
                     |
                     v
                WEB FRONTEND
          HTML | CSS | JavaScript
                  Thymeleaf
                     |
                     v
             JAVA SPRING BOOT
                     |
          -----------------------
          |          |          |
          v          v          v
      Controller  Service  Repository
          |          |          |
          -----------------------
                     |
                     v
               MYSQL DATABASE

                     |
              VOICE AI API
                     |
                     v
               PYTHON FASTAPI
                     |
              ---------------
              |             |
              v             v
          SpeechBrain   Faster-Whisper
          ECAPA-TDNN    Speech-to-Text
```

## 🛠️ Tech Stack

| **Technology** | **Purpose** |
|---|---|
| Java 21 | Backend programming |
| Spring Boot | Backend framework |
| Spring Data JPA | Database operations |
| Hibernate | ORM and persistence |
| MySQL | Database management |
| HTML | Frontend structure |
| CSS | Styling |
| JavaScript | Frontend functionality |
| Thymeleaf | Server-side HTML templating |
| Python | AI and audio processing |
| FastAPI | Python AI service |
| SpeechBrain ECAPA-TDNN | Speaker recognition |
| Faster-Whisper | Speech-to-text conversion |
| OpenCV | Image processing |
| YuNet / SFace | Face detection and recognition |
| Maven | Dependency management |
| Postman | API testing |
| Git & GitHub | Version control |

## 📂 Project Structure

```text
CampusTick/
├── src/
│   ├── main/
│   │   ├── java/com/sarthak/aiattendance/
│   │   │   ├── config/
│   │   │   ├── controller/
│   │   │   ├── dto/
│   │   │   ├── entity/
│   │   │   ├── exception/
│   │   │   ├── repository/
│   │   │   └── service/
│   │   │
│   │   └── resources/
│   │       ├── application.properties
│   │       ├── static/
│   │       │   ├── css/
│   │       │   ├── img/
│   │       │   └── js/
│   │       └── templates/
│   │
│   ├── voice-ai/
│   │   ├── main.py
│   │   ├── requirements.txt
│   │   └── voice_profiles/
│   │
│   └── test/
│
├── pom.xml
├── mvnw
└── README.md
```

## ⚙️ Getting Started

### Prerequisites

- Java 21
- MySQL 8+
- Python 3.12
- Git
- Maven (or Maven Wrapper)

### 1. Clone the repository

```bash
git clone https://github.com/thakresarthak2006-lgtm/CampusTick.git
```

### 2. Open the project

```bash
cd CampusTick
```

Open the project in IntelliJ IDEA.

### 3. Create MySQL database

```sql
CREATE DATABASE ai_attendance_db;
```

### 4. Configure database connection

Configure your MySQL database credentials in:

`src/main/resources/application.properties`

Do not commit actual database passwords, API keys or other sensitive credentials to GitHub.

### 5. Install Python dependencies

```bash
cd src/voice-ai
pip install -r requirements.txt
```

### 6. Run the Python AI service

```bash
uvicorn main:app --host 127.0.0.1 --port 8000
```

### 7. Run the Spring Boot application

Open another terminal in the project root:

**Windows:**

```bash
.\mvnw.cmd spring-boot:run
```

### 8. Open in browser

```text
http://localhost:8080
```

## 🔐 Security & Validation

- Separate teacher and student access.
- Role-based application workflows.
- Student enrollment validation.
- Duplicate attendance prevention.
- Consent-based face and voice registration workflows.
- Backend validation before attendance processing.

## 👨‍💻 Developer

**Sarthak Thakre**

- GitHub: [https://github.com/thakresarthak2006-lgtm](https://github.com/thakresarthak2006-lgtm)
- LinkedIn: [https://www.linkedin.com/in/sarthak-thakre-devdose-daddu](https://www.linkedin.com/in/sarthak-thakre-devdose-daddu)

**Project Type:** Individual Development Project

---

⭐ If you find this project interesting, consider giving it a star!