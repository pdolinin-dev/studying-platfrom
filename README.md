# Учебная платформа по ORM и Hibernate

REST-приложение на Java 17, Spring Boot, Spring Data JPA, Hibernate и PostgreSQL. Преподаватель ведёт курсы, добавляет задания и оценивает решения. Студент записывается на курс, сдаёт работы, проходит тесты и просматривает результаты.

## Запуск в Docker

Понадобятся Docker Engine или Docker Desktop и Docker Compose. В корне проекта скопируйте `.env.example` в `.env` (`Copy-Item .env.example .env` в PowerShell), укажите локальный пароль в `DB_PASSWORD` и запустите:

```sh
docker compose up --build -d
docker compose logs -f app
```

- Swagger UI — [localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)
- OpenAPI JSON — [localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)
- Список курсов — [localhost:8080/api/courses](http://localhost:8080/api/courses)

Порты и параметры PostgreSQL задаются в `.env`. В профиле `dev` Hibernate обновляет схему при запуске. Демо-курс **Hibernate Fundamentals** включает преподавателя, студента, два модуля с уроками, проверенную работу, тест с результатом и отзыв. При повторном запуске демоданные повторно не загружаются. Для пустой базы задайте `DEMO_DATA=false` перед первым запуском.

`docker compose down` останавливает сервисы, данные хранятся в именованном томе.

## Запуск через Maven

Понадобятся JDK 17+, Maven 3.9+ и доступный PostgreSQL. Базу PostgreSQL можно поднять командой `docker compose up -d db`. Приложение читает параметры подключения из переменных окружения. Пример для PowerShell:

```powershell
$env:DB_URL = 'jdbc:postgresql://localhost:5433/studying'
$env:DB_USER = 'studying'
$env:DB_PASSWORD = '<пароль из .env>'
mvn spring-boot:run
```

## REST API

Примеры тел запросов и актуальный список операций доступны в Swagger UI.

| Действие | Запросы |
|---|---|
| Пользователи и профили | `GET`, `POST /api/users`. `GET`, `PUT`, `DELETE /api/users/{id}` и `/api/users/{id}/profile` |
| Категории и теги | `GET`, `POST /api/categories` и `/api/tags`. `PUT`, `DELETE` с указанием ID |
| Курсы | `GET`, `POST /api/courses`. `GET`, `PUT`, `DELETE /api/courses/{id}`. Запрос по ID возвращает модули и уроки |
| Модули и уроки | `POST /api/courses/{id}/modules`, `POST /api/modules/{id}/lessons`. `GET`, `PUT`, `DELETE /api/modules/{id}` и `/api/lessons/{id}` |
| Запись и отписка | `POST /api/courses/{id}/enrollments` с `studentId`. `PUT`, `DELETE /api/courses/{id}/enrollments/{studentId}` |
| Списки записей | `GET /api/courses/{id}/enrollments`, `GET /api/users/{id}/enrollments` |
| Задания | `GET`, `POST /api/lessons/{id}/assignments`. `GET`, `PUT`, `DELETE /api/assignments/{id}` |
| Решения и оценки | `POST /api/assignments/{id}/submissions`, `PUT /api/submissions/{id}/grade`, `GET /api/assignments/{id}/submissions?teacherId=…`, `GET /api/users/{id}/submissions` |
| Тесты | `GET`, `POST /api/modules/{id}/quiz`. `GET`, `PUT`, `DELETE /api/quizzes/{id}` |
| Попытки и результаты | `POST /api/quizzes/{id}/attempts`, `GET /api/quizzes/{id}/attempts?teacherId=…`, `GET /api/users/{id}/quiz-results` |
| Отзывы | `GET`, `POST /api/courses/{id}/reviews` |

### Сквозной сценарий в Swagger UI

1. Получите ID демо-курса через `GET /api/courses`, а ID преподавателя и студента — через `GET /api/users`. Чтобы проверить новую запись и сдачу работы, создайте второго пользователя с ролью `STUDENT`.
2. Выполните `POST /api/courses/{id}/enrollments` с телом `{"studentId": 2}`, подставив ID созданного студента. Повторный запрос возвращает `409 Conflict`.
3. Получите ID урока через `GET /api/courses/{id}`. Возьмите ID задания через `GET /api/lessons/{id}/assignments` и сдайте ответ в `POST /api/assignments/{id}/submissions` с полями `studentId` и `content`. Выполните `PUT /api/submissions/{id}/grade` с полями `teacherId`, `score` и `feedback`.
4. Получите тест через `GET /api/modules/{id}/quiz`. В запросе `POST /api/quizzes/{id}/attempts` передайте ID студента и объект `answers`, где каждый ключ — ID вопроса, а значение — ID выбранного варианта, например `{"studentId": 2, "answers": {"1": 1}}`. Подставьте ID из ответа API.
5. Проверьте результаты через `GET /api/users/{id}/submissions` и `GET /api/users/{id}/quiz-results`.

Синтаксические ошибки и ошибки валидации возвращают `400`, нарушение правил допуска — `403`, отсутствующий объект — `404`, дубли и конфликты с сохранёнными данными — `409`. Ответы об ошибках имеют формат `ProblemDetail`. Роли проверяются по переданным ID. API предназначен для локальной учебной демонстрации, аутентификация в проект не входит.

## Модель и транзакции

| Слой | Ответственность |
|---|---|
| `entity` | 15 JPA-сущностей, ограничения и маппинги |
| `repository` | CRUD, запросы по связям и блокировка строки курса для операций записи |
| `service` | Транзакции, проверка ролей, правила удаления, подсчёт баллов и формирование DTO |
| `dto`, `web` | REST-контракт, валидация входных данных и централизованные HTTP-ошибки |
| `config` | Демоданные профиля `dev` |

`Profile` связан с `User` один к одному. Иерархия `Course → CourseModule → Lesson → Assignment` использует связи один ко многим. Теги связаны с курсами через таблицу `course_tag`. Запись на курс, решение задания и попытка теста представлены отдельными сущностями: `Enrollment`, `Submission` и `QuizSubmission`.

- Уникальность пары «студент + курс» и «студент + задание» гарантирует база. Сдача после дедлайна отклоняется. Оценивание доступно преподавателю курса.
- Тест использует один правильный вариант на вопрос. Пропущенный вопрос даёт ноль баллов. Попытки сохраняются отдельно. После первой попытки содержимое теста фиксируется.
- Удаление курса без учебной истории каскадно удаляет его контент. При наличии записей, отзывов, решений или попыток удаление блокируется. Категории, теги и пользователи хранятся отдельно.
- Коллекции загружаются лениво, `open-in-view=false`. Сервис чтения курса формирует DTO внутри транзакции. Интеграционный тест отсоединяет сущность и проверяет, что прямое обращение к её незагруженной коллекции выдаёт `LazyInitializationException`, а сервис возвращает структуру курса.

## Тестирование и CI

При запущенном Docker:

```sh
mvn -B verify
```

Профиль `test` создаёт и удаляет схему во временном PostgreSQL 17 через Testcontainers. Тесты проверяют структуру схемы, CRUD и каскады, ленивую загрузку, правила записи, сдачи и оценивания, тесты с подсчётом баллов, HTTP-ответы и OpenAPI. Checkstyle запускается на стадии `verify`. GitHub Actions выполняет ту же проверку и собирает Docker-образ. Отчёты JUnit доступны в `target/surefire-reports`.
