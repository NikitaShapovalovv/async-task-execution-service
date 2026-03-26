# Async Task Execution Service

Сервис распределенного асинхронного выполнения задач на `Spring Boot + Kafka + PostgreSQL`.

## Что реализовано

- Прием задач из Kafka (`task-submissions`) и сохранение в PostgreSQL.
- Идемпотентная регистрация задач по `idempotencyKey` (unique index в БД).
- Выбор задач к исполнению через `SELECT ... FOR UPDATE SKIP LOCKED`.
- Асинхронное выполнение bounded worker pool.
- Сохранение промежуточного и финального состояния в БД.
- Recovery зависших `IN_PROGRESS` задач и retry-механизм.
- REST API для получения статуса задачи.
- Swagger/OpenAPI документация.
- Flyway миграции.
- Docker Compose для локального запуска.

## Архитектура

### Компоненты

1. Kafka producer публикует событие задачи.
2. Kafka consumer в сервисе валидирует сообщение и создает `NEW` задачу в БД.
3. Dispatcher периодически забирает `NEW` задачи через `SKIP LOCKED`.
4. Worker pool выполняет задачи асинхронно.
5. Recovery scheduler обрабатывает зависшие задачи.
6. REST API отдает текущее состояние задачи по `id`.

### Почему `SKIP LOCKED`

Для нескольких инстансов это более эффективный путь, чем optimistic locking:

- воркеры не конфликтуют за одну и ту же строку;
- меньше лишних retry-конфликтов;
- выше предсказуемость throughput под конкуренцией.

## Жизненный цикл задачи

Статусы:

- `NEW`
- `IN_PROGRESS`
- `COMPLETED`
- `FAILED`
- `FINAL_FAILED`
- `CANCELED` (зарезервирован для ручной отмены)

Основные переходы:

- `NEW -> IN_PROGRESS`
- `IN_PROGRESS -> COMPLETED`
- `IN_PROGRESS -> FAILED`
- `FAILED -> NEW` (если retry доступен)
- `FAILED -> FINAL_FAILED` (если retry исчерпан)

## Модель данных

Таблица `tasks` хранит:

- идентификаторы: `id`, `idempotency_key`
- бизнес-данные: `name`, `duration_ms`
- исполнение: `status`, `worker_id`, `started_at`, `finished_at`
- результат: `result_message`, `error_message`
- прогресс: `progress_percent`, `progress_message`
- устойчивость: `retry_count`, `max_retries`
- аудит: `created_at`, `updated_at`

Индексы:

- PK: `id`
- Unique: `idempotency_key`
- `status`, `started_at`, `created_at`

## API

### Получить задачу

`GET /api/tasks/{id}`

Ответ включает:

- `id`, `name`, `durationMs`
- `status`
- `progressPercent`, `progressMessage`
- `resultMessage`, `errorMessage`
- `retryCount`, `maxRetries`, `workerId`
- `createdAt`, `startedAt`, `finishedAt`, `updatedAt`

Ошибки API в едином формате:

- `code`
- `message`
- `timestamp`
- `path`

## Конфигурация

Ключевые параметры (`application.yml`):

- `app.task.worker-pool-size` — размер пула
- `app.task.worker-queue-capacity` — емкость очереди
- `app.task.dispatch-delay-ms` — частота dispatch
- `app.task.progress-update-interval-ms` — частота обновления прогресса
- `app.task.max-retries` — максимум retry
- `app.task.execution-timeout-ms` — timeout для recovery
- `app.kafka.task-topic` — Kafka topic

## Как проверить работу (локально + Postman)

Ниже сценарий без запуска `app` в Docker и без `docker exec`.

### 1) Поднять только инфраструктуру

```bash
docker compose up -d postgres zookeeper kafka
```

### 2) Запустить приложение локально

```bash
mvn spring-boot:run
```

Проверка, что сервис жив:

- `GET http://localhost:8080/actuator/health` (можно в браузере или Postman).

### 3) Отправить задачу в Kafka без bash/exec

Использовать любой GUI-клиент Kafka, например:

- kafka из plugins от JetBrains

Параметры подключения:

- bootstrap servers: `localhost:9092`
- topic: `task-submissions`

Пример сообщения:

```json
{
  "name": "demo-task",
  "durationMs": 5000,
  "idempotencyKey": "task-001"
}
```

### 4) Получить `taskId` из БД через GUI-клиент

Используйте pgAdmin или DBeaver и выполните:

### 5) Проверить статус задачи в Postman

Создайте запрос:

- Method: `GET`
- URL: `http://localhost:8080/api/tasks/{taskId}`

Ожидаем:

- сначала `NEW` или `IN_PROGRESS`,
- затем `COMPLETED`,
- поля `progressPercent` и `updatedAt` меняются во времени.

### 6) Проверка идемпотентности (через GUI)

1. Повторно отправьте в Kafka то же сообщение с тем же `idempotencyKey`.
2. В БД выполните:

```sql
select idempotency_key, count(*) as cnt
from tasks
where idempotency_key = 'task-001'
group by idempotency_key;
```

Ожидается `cnt = 1`.

### 7) Проверка горизонтального режима (опционально)

Запустите второй локальный инстанс:

```bash
mvn spring-boot:run -Dspring-boot.run.jvmArguments="-DSERVER_PORT=8081"
```

Оба инстанса читают одну БД и один Kafka-топик, задачи распределяются без дублей за счет `SKIP LOCKED`.

## Тесты

Запуск тестов:

```bash
mvn test
```

Сборка:

```bash
mvn -DskipTests package
```

Примечание: интеграционный тест с Testcontainers пропускается, если Docker недоступен.

### Что проверяет каждый тест

- `TaskRegistrationServiceTest`  
  Проверяет идемпотентную регистрацию: новая задача создается, дубликат по `idempotencyKey` не сохраняется.

- `TaskControllerTest`  
  Проверяет REST-ответы контроллера: успешный `GET /api/tasks/{id}` и корректная обработка невалидного `id`.

- `TaskIdempotencyRepositoryTest`  
  Проверяет уникальное ограничение БД на `idempotency_key`.

- `TaskClaimServiceIntegrationTest`  
  Проверяет distributed-claim: задача `NEW` корректно переводится в `IN_PROGRESS`, проставляются `workerId` и `startedAt`.

- `TaskStateServiceIntegrationTest`  
  Проверяет переходы состояний при ошибке: `FAILED`/`FINAL_FAILED` и корректный `requeue` обратно в `NEW`.

- `TaskRecoverySchedulerIntegrationTest`  
  Проверяет recovery зависших задач: старые `IN_PROGRESS` переводятся в retry-поток (`NEW`) с увеличением `retryCount`.

