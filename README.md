# MarketHub

Учебная серверная часть интернет-магазина с REST API на Java, Spring Boot и PostgreSQL. Проект собран по материалам книги и показывает каталог, остатки, корзину, оформление заказа, тестовую оплату, историю статусов, безопасность и transactional outbox.

> Это учебный проект, а не production-магазин. Платёжный сценарий использует локальную заглушку и не списывает деньги; уведомитель записывает безопасные метаданные в журнал, а не отправляет реальные письма.

## Состав репозитория

- `src/main/java/com/markethub` — код, сгруппированный по областям приложения;
- `src/main/resources/db/migration` — миграции Flyway V1–V9;
- `src/test/java` — unit-тесты и интеграционная проверка PostgreSQL/Flyway;
- `docs/requests.http` — примеры HTTP-запросов с демонстрационными данными;
- `docs/architecture.md` — схема текущей структуры;
- `docs/VERIFYING_THE_CODE.md` — подробные команды и трактовка результатов.

В пошаговых главах используется учебный пакет `com.example.springfirstweb`; в этом собранном варианте код разложен по модулям под `com.markethub`. Несколько защит и миграций добавлены сверх минимального учебного сценария. Точные отличия перечислены в [`docs/BOOK_IMPLEMENTATION_NOTES.md`](docs/BOOK_IMPLEMENTATION_NOTES.md).

## Технологии

- JDK 21;
- Spring Boot 4.2.0;
- PostgreSQL 18;
- Maven Wrapper;
- Spring Data JPA, Spring Security и Flyway;
- JUnit, Mockito и Testcontainers 2.0.3;
- Docker Compose.

## Требования

Для компиляции нужен **полный JDK 21**, включая `javac`; одной среды выполнения Java недостаточно. Для запуска приложения с PostgreSQL нужны Docker Engine и Docker Compose plugin (на Windows/macOS проще начать с Docker Desktop).

Проверьте версии:

```text
java --version
javac --version
sh ./mvnw --version
```

Убедитесь, что `java`, `javac` и Maven Wrapper используют JDK 21.

## Локальный запуск

Команды выполняйте из корня репозитория.

1. Скопируйте `.env.example` в `.env` и задайте новый локальный пароль базы. Не используйте пароль от реального сервиса.
2. Проверьте Compose-конфигурацию:

   ```text
   docker compose config --quiet
   ```

3. Соберите и запустите приложение вместе с PostgreSQL:

   ```text
   docker compose up --build
   ```

4. Проверьте API:
   - каталог: <http://localhost:8080/products>
   - здоровье: <http://localhost:8080/actuator/health>

Compose привязывает порты к `127.0.0.1`, поэтому сервисы доступны только с этого компьютера. PostgreSQL хранит данные в именованном томе `postgres_data`. `docker compose down` удаляет контейнеры, но сохраняет том; `docker compose down -v` удалит и данные — используйте эту команду только для ненужной одноразовой базы.

Чтобы запустить только PostgreSQL и приложение из IntelliJ IDEA, выполните `docker compose up -d db`; локальный URL базы — `jdbc:postgresql://localhost:5432/markethub_lab`.

## Тесты

В наборе 14 unit-тестов; они не требуют Docker. Один интеграционный тест миграций использует PostgreSQL 18 через Testcontainers и пропускается, если Docker недоступен. Для полной проверки запустите Docker и выполните:

**macOS / Linux:**

```text
sh ./mvnw --batch-mode --no-transfer-progress clean verify
```

**Windows:**

```text
mvnw.cmd --batch-mode --no-transfer-progress clean verify
```

Затем проверьте `target/surefire-reports`: у теста миграций не должно быть статуса skipped. Успешный `BUILD SUCCESS` при пропущенном Testcontainers-тесте подтверждает только компиляцию и выполненные unit-тесты, но не запуск PostgreSQL и миграций.

## Основные маршруты

| Метод | Путь | Доступ |
|---|---|---|
| `GET` | `/products` | публичный каталог, поиск и пагинация |
| `GET` | `/products/{code}` | публичная карточка товара |
| `POST` | `/auth/register` | публичная регистрация покупателя `CUSTOMER` |
| `GET` | `/auth/me` | аутентифицированный пользователь |
| `POST` | `/admin/products` | `ADMIN`, создание товара |
| `PUT` | `/admin/products/{code}/details` | `ADMIN`, изменение карточки без остатка |
| `POST` | `/admin/products/{code}/stock-adjustments` | `ADMIN`, пополнение остатка |
| `POST` | `/carts` | `CUSTOMER`, создание корзины |
| `PUT` | `/carts/{cartId}/items/{productCode}` | владелец корзины |
| `POST` | `/orders/from-cart/{cartId}` | владелец корзины, оформление заказа |
| `POST` | `/orders/{orderId}/payments` | владелец заказа; требуется `Idempotency-Key` |
| `GET` | `/orders/{orderId}/history` | владелец заказа |
| `POST` | `/orders/{orderId}/cancellation` | владелец заказа; только разрешённые состояния |

Полные примеры находятся в `docs/requests.http`. Для защищённых запросов настройте локальные credentials в HTTP-клиенте; не помещайте рабочие пароли в отслеживаемые файлы.

## Пользователи и секреты

Публичная регистрация создаёт только роль `CUSTOMER`. Для локального администратора задайте **обе** переменные `ADMIN_EMAIL` и `ADMIN_PASSWORD` в `.env` до первого запуска. Учётная запись создаётся при инициализации; изменение `.env` после её создания не меняет пароль автоматически. Требования к паролю администратора описаны в `docs/VERIFYING_THE_CODE.md`.

`.env` исключён из Git, а `.env.example` содержит только шаблонные значения. Перед коммитом проверьте `git status --short` и `git diff --cached`. Если секрет уже попал в удалённую историю, его нужно отозвать или сменить, а не только удалить из текущего файла.

## Ограничения

- `test-success` и `test-decline` — локальные сценарии, не интеграция с банком или платёжной системой.
- Уведомления демонстрационные; реальная почта, SMS или очередь сообщений не подключены.
- Для облачной публикации нужны HTTPS, безопасное хранилище секретов, мониторинг, резервное копирование и дополнительные проверки безопасности.
- Наличие зелёной сборки не означает, что покрыты все API, security, конкурентные и отказные сценарии.

## Лицензия

Лицензия в репозиторий не добавлена. Перед распространением чужого или производного кода проверьте права и укажите лицензию только после того, как определите условия использования.
