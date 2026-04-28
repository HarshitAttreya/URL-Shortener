# ⚡ SnipURL — URL Shortener (Spring Boot + H2)

A production-ready URL shortener REST API with a built-in frontend UI.

## Features
- Shorten any URL with a random 6-char code
- Custom alias support (e.g. `/my-link`)
- Click tracking per short link
- Delete short links
- Stats API (clicks, created date)
- Built-in HTML frontend served by Spring Boot
- H2 browser console at `/h2-console`

## API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/shorten` | Create a short link |
| GET | `/{code}` | Redirect to original URL |
| GET | `/api/stats/{code}` | Get click stats |
| DELETE | `/api/delete/{code}` | Delete a short link |
| GET | `/api/health` | Health check |

### Example Request
```bash
curl -X POST http://localhost:8080/api/shorten \
  -H "Content-Type: application/json" \
  -d '{"url": "https://www.google.com", "customAlias": "goog"}'
```

### Example Response
```json
{
  "shortUrl": "http://localhost:8080/goog",
  "shortCode": "goog",
  "originalUrl": "https://www.google.com",
  "createdAt": "28 Apr 2026, 14:30",
  "expiresAt": "Never"
}
```

## Project Structure
```
url-shortener/
├── pom.xml
├── Procfile                          ← Railway deployment
├── railway.json                      ← Railway config
└── src/main/
    ├── java/com/urlshortener/
    │   ├── UrlShortenerApplication.java   ← Entry point
    │   ├── model/Url.java                 ← JPA entity
    │   ├── repository/UrlRepository.java  ← Spring Data JPA
    │   ├── service/UrlService.java        ← Business logic
    │   ├── controller/
    │   │   ├── UrlController.java         ← REST endpoints
    │   │   └── GlobalExceptionHandler.java
    │   └── dto/                           ← Request/Response objects
    └── resources/
        ├── application.properties         ← Config
        └── static/index.html             ← Frontend UI
```

---

## Run Locally

```bash
cd url-shortener
mvn clean package -DskipTests
java -jar target/url-shortener-1.0.0.jar
```

Then open: **http://localhost:8080**
H2 Console: **http://localhost:8080/h2-console** (JDBC URL: `jdbc:h2:file:./urldb`)

---

## 🚀 Deploy to Railway (Live Link)

### Step 1 — Push to GitHub
```bash
cd url-shortener
git init
git add .
git commit -m "Initial commit"
# Create a new repo on github.com, then:
git remote add origin https://github.com/YOUR_USERNAME/url-shortener.git
git push -u origin main
```

### Step 2 — Deploy on Railway
1. Go to **https://railway.app** → Sign up / Log in (free)
2. Click **New Project** → **Deploy from GitHub repo**
3. Select your `url-shortener` repository
4. Railway auto-detects Java + Maven and builds it

### Step 3 — Set Environment Variable
In Railway dashboard → your project → **Variables** tab:
```
BASE_URL = https://your-app-name.railway.app
```
(Get this URL from the **Settings** → **Domains** tab)

### Step 4 — Done!
Your live link will be: `https://your-app-name.railway.app`

---

## Concepts Covered
- Spring Boot 3 (REST API, dependency injection)
- Spring Data JPA + Hibernate (ORM)
- H2 embedded database
- Bean Validation (@Valid, @NotBlank, @Pattern)
- Global exception handling (@RestControllerAdvice)
- DTO pattern (Request/Response separation)
- Static file serving (HTML frontend)
- Railway cloud deployment
