# LSTM Recommender Online Cinema MVP

Монорепозиторий для курсового проекта: Python/PyTorch обучает LSTM-рекомендатель, экспортирует ONNX, Spring Boot запускает инференс через ONNX Runtime Java, React UI показывает каталог, историю и рекомендации.

## Структура

```text
ml/        Python ML pipeline: preprocessing, training, evaluation, ONNX export
backend/   Spring Boot REST API, PostgreSQL, ONNX Runtime integration
frontend/  React + Vite web UI
```

## Быстрый запуск

```powershell
docker compose up --build
```

После запуска:

- Frontend: http://localhost:5173
- Backend API: http://localhost:8080
- Demo user id: `1`

Backend стартует даже без `model.onnx`: если ONNX-артефакт ещё не создан, рекомендации возвращаются через fallback на популярные фильмы. После обучения скопируйте артефакты в `backend/src/main/resources/ml/`, пересоберите backend, и сервис начнёт использовать модель.

## ML pipeline

ML-окружение управляется через `uv` и Python 3.14.

```powershell
cd ml
uv venv --python 3.14
uv sync --dev
uv run python -m src.download_dataset --dataset ml-latest-small
uv run python -m src.preprocess
uv run python -m src.train --epochs 3
uv run python -m src.evaluate
uv run python -m src.export_onnx
uv run python -m src.validate_onnx
```

Артефакты появляются в `ml/artifacts/`:

- `model.pt`
- `model.onnx`
- `movie_encoder.json`
- `movie_decoder.json`
- `metadata.json`
- `evaluation_report.json`

Для подключения к backend:

```powershell
Copy-Item ml/artifacts/model.onnx backend/src/main/resources/ml/model.onnx
Copy-Item ml/artifacts/movie_encoder.json backend/src/main/resources/ml/movie_encoder.json
Copy-Item ml/artifacts/movie_decoder.json backend/src/main/resources/ml/movie_decoder.json
Copy-Item ml/artifacts/metadata.json backend/src/main/resources/ml/metadata.json
Copy-Item ml/artifacts/evaluation_report.json backend/src/main/resources/ml/evaluation_report.json
```

## Backend

Без глобального Maven можно собирать через Docker:

```powershell
docker build -t cinema-backend ./backend
```

Если Maven установлен, или через включенный Docker-backed wrapper:

```powershell
cd backend
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

Основные endpoint:

```http
GET  /api/movies
GET  /api/movies/{id}
GET  /api/movies/search?query=toy
GET  /api/movies/genre/Drama
POST /api/ratings
GET  /api/users/{id}/history
POST /api/recommendations
GET  /api/recommendations/{userId}
GET  /api/model/metadata
```

Пример запроса:

```powershell
Invoke-RestMethod http://localhost:8080/api/recommendations `
  -Method Post `
  -ContentType application/json `
  -Body '{"userId":1,"topK":10}'
```

## Frontend

```powershell
cd frontend
npm install
npm run dev
```

Переменная API:

```text
VITE_API_BASE_URL=http://localhost:8080
```

## Диаграмма архитектуры

```mermaid
flowchart TD
    U[User] --> UI[React UI]
    UI --> API[Spring Boot REST API]
    API --> RS[RecommendationService]
    RS --> Mapper[MovieIdMapper + SequenceBuilder]
    RS --> ORT[ONNX Runtime Java]
    ORT --> Model[model.onnx]
    RS --> DB[(PostgreSQL)]
    API --> UI
```

## Диаграмма запроса рекомендации

```mermaid
sequenceDiagram
    participant UI as React UI
    participant API as RecommendationController
    participant S as RecommendationService
    participant DB as PostgreSQL
    participant ONNX as OnnxModelRunner

    UI->>API: POST /api/recommendations
    API->>S: recommend(userId, topK)
    S->>DB: load user history
    S->>S: map movieId to model index, pad sequence
    alt model available
        S->>ONNX: predictTopK(sequence)
        ONNX-->>S: scored model indices
    else cold start or missing model
        S->>DB: load popular movies
    end
    S->>S: remove already watched movies
    S-->>API: RecommendationResponse
    API-->>UI: JSON recommendations
```

## Проверки

```powershell
cd ml
uv run pytest

cd ../frontend
npm run build

cd ../backend
.\mvnw.cmd test
```

Если Maven недоступен локально, backend-тесты выполняются внутри Docker build.
