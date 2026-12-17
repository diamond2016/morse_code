# Morse Code— System Design

TO description

## Backend

### Technology Stack

| Layer | Technology |
|---|---|
| Runtime | Java 25, Spring Boot 4.2 |
| HTTP | Spring Web, RestTemplate |
| Documentation | Springdoc OpenAPI / Swagger UI |
| Build | Maven (checkstyle, Lombok) |

### API Endpoints

| Method | Path | Description |
|---|---|---|
| POST | `/api/encode` | encode in Morse |
| POST | `/api/decode` | decode Morse |


## Frontend

### Technology Stack

| Layer | Technology |
|---|---|
| Framework | Vue 3 (Composition API, `<script setup>`) |
| Language | TypeScript |
| Styling | Tailwind CSS 4 (CSS-first with `@theme`) |
| Build | Vite |
| Routing | Vue Router (createWebHistory) |
| Icons | Lucide Vue |
| Testing | Vitest  |
| Linting | ESLint  |



# Structure

```
├── pom.xml                          # Maven build (Spring Boot 4.2, Java 25)
├── morse-code-app/                    # Vue 3 + TypeScript + Tailwind CSS 4
│   ├── package.json
│   ├── vite.config.ts
│   └── src/
├── src/main/java/it/diamondnet/morse_code/
│   ├── MorseCodeApplicationjava
│   ├── config/                      # Spring configuration classes
│   ├── controller/                  # REST API endpoints
│   ├── domain/
│   │   └── valueobject/             # DTOs and value objects
│   ├── service/                     # Business logic services
│   └── exception                    # Custo java exceptions
├── src/main/resources/
│   ├── application.yaml             # Application, AI, and server configuration
└── src/test/resources/
    └── application.properties       # Test-only H2 and placeholder AI keys
```

# How to manage pauses


• Dot (·): a short sound, lasting 1 unit of time.
• Dash (-): a long sound, equal to 3 units of time (three times the duration of a dot).
• Pause between dots and dashes of the same letter: a silence of 1 unit.
• Pause between different letters: a silence of 3 units.
• Pause between words: a silence of 7 units.
• Tone: approximately 600–700 Hz.
• Speed: (UNIT_MS) 100 msec
