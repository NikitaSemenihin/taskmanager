# Task Manager API

Небольшой REST-сервис для управления задачами на Spring Boot.

Проект умеет:
- регистрировать пользователей;
- выполнять вход и выдавать JWT-токены;
- создавать, читать, обновлять и удалять задачи;
- назначать исполнителя;
- фильтровать список задач по статусу, автору и исполнителю.

Это учебный проект, но я постарался сделать его не только “по ТЗ”, а ещё и удобным для ручной проверки: есть Swagger UI, быстрый запуск на H2, профиль для PostgreSQL и набор unit/integration тестов.

## Что внутри

- `Spring Boot 3`
- `Spring Web`
- `Spring Security + JWT`
- `Spring Data JPA`
- `H2` для локального запуска и тестов
- `PostgreSQL` для рабочего профиля
- `Swagger UI`
- `JUnit 5 + Mockito + MockMvc`

## Что умеет API

- регистрация пользователя;
- вход и получение JWT;
- создание задачи;
- получение задачи по `id`;
- обновление задачи;
- удаление задачи;
- получение списка задач с фильтрами:
  - по статусу;
  - по автору;
  - по исполнителю.

## Модель доступа

- `POST /api/auth/register` и `POST /api/auth/login` доступны без авторизации;
- все `/api/tasks/**` требуют JWT;
- изменять и удалять задачу может только её автор или администратор.

## Быстрый старт

### Что нужно

- Java 21
- Maven 3.9+ или Maven Wrapper

### Запуск на H2

По умолчанию приложение стартует с in-memory базой H2.

```powershell
./mvnw spring-boot:run
```

Если Maven Wrapper не используется:

```powershell
mvn spring-boot:run
```

После старта будут доступны:

- Swagger UI: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- H2 Console: [http://localhost:8080/h2-console](http://localhost:8080/h2-console)

Параметры H2:

- JDBC URL: `jdbc:h2:mem:taskmanager`
- User: `sa`
- Password: пустой

### JWT_SECRET

Для локального старта отдельный `JWT_SECRET` задавать не обязательно: в проекте есть безопасный fallback для dev-сценария.

Если хотите использовать свой секрет, можно задать его так:

```powershell
$env:JWT_SECRET="your-very-secure-jwt-secret-key-123456"
```

Важно: для реального окружения секрет должен быть своим и достаточно длинным для HMAC-ключа.

### Запуск с PostgreSQL

Если хотите поднять приложение не на H2, а на PostgreSQL, задайте переменные окружения:

```powershell
$env:POSTGRES_USERNAME="postgres"
$env:POSTGRES_PASSWORD="postgres"
```

Затем создайте базу `taskmanager` и запустите приложение с профилем `postgres`:

```powershell
./mvnw spring-boot:run "-Dspring-boot.run.profiles=postgres"
```

или

```powershell
mvn spring-boot:run "-Dspring-boot.run.profiles=postgres"
```

По умолчанию используется подключение:

- host: `localhost`
- port: `5432`
- database: `taskmanager`

## Как собрать и проверить проект

Скомпилировать:

```powershell
./mvnw -q -DskipTests compile
```

Запустить тесты:

```powershell
./mvnw test
```

## Основные endpoint'ы

### Аутентификация

- `POST /api/auth/register`
- `POST /api/auth/login`
- `POST /api/auth/refresh`
- `POST /api/auth/validate`

### Задачи

- `POST /api/tasks`
- `GET /api/tasks/{id}`
- `PUT /api/tasks/{id}`
- `DELETE /api/tasks/{id}`
- `GET /api/tasks`

## Примеры запросов

### Регистрация

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "alice",
    "email": "alice@example.com",
    "password": "secret123"
  }'
```

### Логин

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "alice",
    "password": "secret123"
  }'
```

В ответе вернётся `token`. Его нужно передавать в заголовке:

```text
Authorization: Bearer <JWT>
```

### Создание задачи

```bash
curl -X POST http://localhost:8080/api/tasks \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <JWT>" \
  -d '{
    "title": "Подготовить README",
    "description": "Сделать понятную инструкцию по запуску",
    "status": "TODO",
    "priority": "HIGH",
    "assigneeId": null
  }'
```

### Получение задачи по id

```bash
curl -X GET http://localhost:8080/api/tasks/1 \
  -H "Authorization: Bearer <JWT>"
```

### Обновление задачи

```bash
curl -X PUT http://localhost:8080/api/tasks/1 \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <JWT>" \
  -d '{
    "title": "Подготовить README и примеры",
    "description": "Добавить инструкции и curl-запросы",
    "status": "IN_PROGRESS",
    "priority": "HIGH",
    "assigneeId": null
  }'
```

### Удаление задачи

```bash
curl -X DELETE http://localhost:8080/api/tasks/1 \
  -H "Authorization: Bearer <JWT>"
```

### Фильтрация задач

По статусу:

```bash
curl "http://localhost:8080/api/tasks?status=IN_PROGRESS" \
  -H "Authorization: Bearer <JWT>"
```

По автору:

```bash
curl "http://localhost:8080/api/tasks?authorId=1" \
  -H "Authorization: Bearer <JWT>"
```

По исполнителю:

```bash
curl "http://localhost:8080/api/tasks?assigneeId=2" \
  -H "Authorization: Bearer <JWT>"
```

Комбинированный фильтр:

```bash
curl "http://localhost:8080/api/tasks?status=TODO&authorId=1&assigneeId=2" \
  -H "Authorization: Bearer <JWT>"
```

## Что покрыто тестами

В проекте есть:

- unit-тесты сервисов;
- integration-тесты основных auth/task сценариев через `MockMvc`;
- проверки обработки невалидных enum-значений и ошибок валидации.

## Структура проекта

- `controller` — REST endpoints
- `service` — бизнес-логика
- `repository` — доступ к данным
- `security` — JWT и настройка Spring Security
- `model/entity` — JPA-сущности
- `model/dto` — запросы и ответы API
- `exception` — централизованная обработка ошибок