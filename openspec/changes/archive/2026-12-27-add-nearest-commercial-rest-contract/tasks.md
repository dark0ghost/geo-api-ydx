# Tasks

## 1. OpenAPI-контракт

- [x] 1.1 Ревизия `docs/openapi/openapi.yaml` (OpenAPI 3.1): `info`
  (title/description/version), path `GET /api/v1/commercial-venues/nearest`
  с обязательными query-параметрами `lat` (double, [-90, 90]) и `lng`
  (double, [-180, 180]), ответы 200 (`NearestResponse`), 400
  (`ValidationErrorProblem`), 500 (`Problem`); существующий `GET /healthz`.
  В описаниях зафиксировать: `id` — номер строки файлов `/data/places`
  (1-based); дистанция — геодезическая WGS84 в метрах, округление до
  целых; сортировка по (точная дистанция, `id`). Проверка: файл
  существует и парсится —
  `python3 -c "import yaml; yaml.safe_load(open('docs/openapi/openapi.yaml'))"`.
- [x] 1.2 Компоненты: `CommercialVenue` (`id`: integer, minimum 1;
  `name`: minLength 1; `lat`/`lng`: double с границами, до 7 знаков
  после запятой; `distance`: integer, minimum 0) — без category;
  `NearestResponse` (`items`: массив `CommercialVenue`, minItems 100,
  maxItems 100); `Problem` и `ValidationErrorProblem` (RFC 9457: `type`,
  `title`, `status`, `detail`; `errors`: [{`param`, `message`}] для 400).
  Проверка: офлайн структурная проверка python3+PyYAML (версия `3.1.*`,
  оба пути и все компоненты на месте, min/maxItems = 100, problem+json
  у 400/500, id integer ≥ 1) завершается без ошибок.

## 2. Топология docker-compose

- [x] 2.1 Ревизия `docker-compose.yml`: сервис `db` — образ
  `postgis/postgis:17-3.5`, healthcheck `pg_isready`, volume `db_data`,
  порт `127.0.0.1:5432`, монтирование `/data/places:ro` (для COPY при
  ETL); сервис `app` — `build: .`, `depends_on: {db: {condition:
  service_healthy}}`, публикация порта 8080, env `PORT`/`DB_*` с
  дефолтами для целевой машины. Проверка: `docker compose config`
  выходит с кодом 0, объявлены сервисы `db` и `app`, `app` публикует
  8080, `db` монтирует `/data/places`.

## 3. Интеграционные проверки изменения

- [x] 3.1 Прогнать итоговые проверки: `openspec validate
  add-nearest-commercial-rest-contract` — без ошибок; `make check` —
  зелёный (Kotlin не менялся); в спеке все пункты «Open Questions»
  содержат полученные ответы.

## Workflow follow-up

- Реализация — отдельное OpenSpec-изменение: кодогенерация сабагентом
  `kotlin-expert` (запуск на flash-модели: `model: "flash"`) по
  контракту — `jvmToolchain(21)`, DTO/роуты/репозиторий
  PostGIS (GiST KNN), схема и миграции, ETL `/data/places` → COPY
  (контроль 30 399 465 строк), Dockerfile, контракт-тесты.
- Деплой на x.x.x.x: установка docker, `docker compose up`, загрузка
  данных, проверка привязки `0.0.0.0:8080`.
- Передача спеки → появление нагрузчика `/opt/knn/bin/loadgen` →
  capacity-прогон с x.x.x.x (p99 ≤ 100 мс).
- После реализации рассмотреть подключение валидации `openapi.yaml` к
  `make check` (офлайн python3-проверка).
- Архивировать изменение после ревью и закрытия «Done when».
