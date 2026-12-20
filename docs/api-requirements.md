## POST /login/get-otp

Отправляет одноразовый код на нормализованный адрес электронной почты (без крайних пробелов, в нижнем регистре). Тело успешного ответа одинаково для новых и существующих пользователей.

**Запрос**

```http
POST /login/get-otp
Content-Type: application/json

{"email": "name@example.com"}
```

**Ответ**

```json
{
  "data": {
    "challenge_id": "48dfeef0-a7db-41d5-9e9c-bd4b7f5c8b04",
    "expires_in": 300,
    "resend_after": 60
  }
}
```

## POST /login/send-otp

Проверяет код из шести ASCII-цифр (включая начальный ноль) для указанного UUID v4 и возвращает токены доступа и обновления. Код одноразовый. Когда сервер принимает повторный запрос на отправку, прежний код гасится. При ошибке доставки 503 OTP_DELIVERY_FAILED клиент запускает 60-секундную паузу для этого адреса. При отклонении повторного запроса с 429 OTP_RATE_LIMIT ранее выданный код действует до истечения срока.

**Запрос**

```http
POST /login/send-otp
Content-Type: application/json

{
  "challenge_id": "48dfeef0-a7db-41d5-9e9c-bd4b7f5c8b04",
  "otp": "012345"
}
```

**Ответ**

```json
{
  "data": {
    "access_token": "<access_token>",
    "refresh_token": "<refresh_token>"
  }
}
```

## Ошибки входа

Оба метода используют оболочку `{"error":{"code":"…","message":"…"}}`.

| HTTP | code | Причина |
| --- | --- | --- |
| 400 | `ValidationError` | Недопустимое тело запроса |
| 400 | `INVALID_OTP` | Неверный код |
| 400 | `OTP_EXPIRED` | Запрос истёк, заменён, уже использован или неизвестен |
| 429 | `OTP_RATE_LIMIT` | Лимит отправок или попыток подтверждения |
| 503 | `OTP_DELIVERY_FAILED` | Не удалось отправить письмо |

Защищённые методы принимают заголовок `Authorization: Bearer <access_token>`. При недействительной сессии сервер возвращает HTTP 401.

## POST /login/refresh

Обновляет токен доступа. Запрос без тела передаёт `Authorization: Bearer <refresh_token>` и тот же `User-Agent`, что использовался при входе. Успешный ответ 200 содержит `data.access_token` и может содержать новый `data.refresh_token`. Если новый refresh-токен пропущен или равен `null`, прежний остаётся действительным. HTTP 400 или 401 означает недействительную сессию.

## GET /me

Возвращает профиль, доступные роли и настройки пользователя. У нового пользователя `birth_date` и `active_role` могут быть пропущены или равны `null`.

**Запрос**

```http
GET /me
```

**Ответ**

```json
{
  "data": {
    "id": "person-42",
    "full_name": "Петров Иван Сергеевич",
    "email": "name@example.com",
    "birth_date": "1990-03-15",
    "roles": ["trainer", "client"],
    "active_role": null,
    "notifications_enabled": true,
    "time_zone": "Europe/Moscow"
  }
}
```

## PATCH /me

Обновляет только переданные поля и возвращает полный профиль.

**Запрос на смену роли**

```http
PATCH /me
Content-Type: application/json

{"active_role": "trainer"}
```

**Запрос на изменение личных данных**

```http
PATCH /me
Content-Type: application/json

{
  "full_name": "Петров Иван Сергеевич",
  "birth_date": "1990-03-15"
}
```

**Запрос на изменение настройки уведомлений**

```http
PATCH /me
Content-Type: application/json

{"notifications_enabled": false}
```

**Ответ**

```json
{
  "data": {
    "id": "person-42",
    "full_name": "Петров Иван Сергеевич",
    "email": "name@example.com",
    "birth_date": "1990-03-15",
    "roles": ["trainer", "client"],
    "active_role": "trainer",
    "notifications_enabled": false,
    "time_zone": "Europe/Moscow"
  }
}
```

## GET /relationships/invitations/current

Возвращает текущее приглашение тренера. Если кода ещё нет, `invitation` равен `null`.

**Запрос**

```http
GET /relationships/invitations/current
```

**Ответ**

```json
{
  "data": {
    "invitation": {
      "code": "IP-7X4K",
      "expires_on": "2026-03-05"
    }
  }
}
```

## POST /relationships/invitations

Создаёт код приглашения на семь дней и отменяет предыдущий. Код действует до даты `expires_on` включительно.

**Запрос**

```http
POST /relationships/invitations
Content-Type: application/json
Idempotency-Key: 785d5f09-f8b9-4bf8-927f-f2d19ad40d64

{}
```

**Ответ**

```json
{
  "data": {
    "invitation": {
      "code": "IP-9M2R",
      "expires_on": "2026-03-07"
    }
  }
}
```

## POST /relationships/invitations/preview

Проверяет код приглашения и показывает данные тренера без создания связи.

**Запрос**

```http
POST /relationships/invitations/preview
Content-Type: application/json

{"code": "IP-9M2R"}
```

**Ответ**

```json
{
  "data": {
    "first_name": "Иван",
    "last_name": "Петров",
    "specialty": "Силовые тренировки",
    "experience_years": 5
  }
}
```

## POST /relationships/trainers

Подключает клиента к тренеру по коду приглашения и возвращает идентификатор связи.

**Запрос**

```http
POST /relationships/trainers
Content-Type: application/json
Idempotency-Key: 0286e4c4-d227-4f58-bf5d-ce712c98ac86

{"code": "IP-9M2R"}
```

**Ответ**

```json
{
  "data": {
    "relationships_id": "rel-42"
  }
}
```

## GET /relationships/clients

Возвращает страницу клиентов тренера и общее число совпадений. Необязательный параметр `query` задаёт поиск по имени или фамилии.

**Запрос**

```http
GET /relationships/clients?limit=20&offset=0&query=Смирнова
```

**Ответ**

```json
{
  "data": {
    "clients": [
      {
        "relationships_id": "rel-42",
        "first_name": "Анна",
        "last_name": "Смирнова",
        "remaining_workouts": 5,
        "workouts_status": "Мало"
      }
    ],
    "total": 1
  }
}
```

## GET /relationships/clients/{relationships_id}

Возвращает карточку клиента по идентификатору связи с тренером.

**Запрос**

```http
GET /relationships/clients/rel-42
```

**Ответ**

```json
{
  "data": {
    "relationships_id": "rel-42",
    "first_name": "Анна",
    "last_name": "Смирнова",
    "remaining_workouts": 5,
    "workouts_status": "Пора предложить продление!",
    "weight_kg": 68.4,
    "height_cm": 168,
    "age": 29,
    "client_since": "2026-03-01"
  }
}
```

## GET /relationships/clients/{relationships_id}/trainings

Возвращает тренеру список тренировок выбранного клиента за указанный день.

**Запрос**

```http
GET /relationships/clients/rel-42/trainings?date=2026-03-26
```

**Ответ**

```json
{
  "data": {
    "trainings": [
      {
        "id": 101,
        "start_time": "10:00",
        "end_time": "11:00",
        "duration_minutes": 60,
        "title": "Силовая тренировка",
        "status": "SOON"
      }
    ]
  }
}
```

## GET /relationships/trainers

Возвращает страницу тренеров клиента и общее число совпадений. Необязательный параметр `query` задаёт поиск по имени или фамилии.

**Запрос**

```http
GET /relationships/trainers?limit=20&offset=0&query=Петров
```

**Ответ**

```json
{
  "data": {
    "trainers": [
      {
        "relationships_id": "rel-42",
        "first_name": "Иван",
        "last_name": "Петров",
        "total_workouts": 12
      }
    ],
    "total": 1
  }
}
```

## GET /relationships/trainers/{relationships_id}

Возвращает карточку тренера по идентификатору связи с клиентом.

**Запрос**

```http
GET /relationships/trainers/rel-42
```

**Ответ**

```json
{
  "data": {
    "relationships_id": "rel-42",
    "first_name": "Иван",
    "last_name": "Петров",
    "total_workouts": 12,
    "trainer_since": "2026-03-01",
    "remaining_workouts": 5,
    "workouts_status": "Пора продлить!"
  }
}
```

## GET /relationships/trainers/{relationships_id}/trainings

Возвращает клиенту список тренировок с выбранным тренером за указанный день.

**Запрос**

```http
GET /relationships/trainers/rel-42/trainings?date=2026-03-26
```

**Ответ**

```json
{
  "data": {
    "trainings": [
      {
        "id": 101,
        "start_time": "10:00",
        "end_time": "11:00",
        "duration_minutes": 60,
        "title": "Силовая тренировка",
        "status": "SOON"
      }
    ]
  }
}
```

## POST /calendar/appointments

Возвращает расписание тренера (`trainer`) или клиента (`client`) за указанный период. Поле `duration` содержит время окончания тренировки.

**Запрос**

```http
POST /calendar/appointments
Content-Type: application/json

{
  "role": "trainer",
  "start_date": "2026-03-23",
  "end_date": "2026-03-29",
  "time_zone": "Europe/Moscow"
}
```

**Ответ**

```json
{
  "data": {
    "appointments": [
      {
        "id": 101,
        "relationships_id": "rel-42",
        "date": "2026-03-26",
        "day_number": 26,
        "time": "10:00",
        "duration": "11:00",
        "title": "Силовая тренировка",
        "client_name": "Анна Смирнова",
        "trainer_name": "Иван Петров",
        "status": "SOON"
      }
    ]
  }
}
```

## POST /calendar/appointments/create

Создаёт для выбранного клиента часовые тренировки на одну или несколько дат в пределах одной недели.

**Запрос**

```http
POST /calendar/appointments/create
Content-Type: application/json
Idempotency-Key: 785dca8b-4976-4f57-8b10-b6fb8bc7fd63

{
  "relationships_id": "rel-42",
  "dates": ["2026-03-26", "2026-03-28"],
  "start_time": "10:00",
  "duration_minutes": 60,
  "time_zone": "Europe/Moscow",
  "title": "Силовая тренировка"
}
```

**Ответ**

```json
{
  "data": {
    "appointment_ids": [101, 102],
    "relationships_id": "rel-42",
    "dates": ["2026-03-26", "2026-03-28"]
  }
}
```

## GET /progress

Возвращает целевой вес, число завершённых тренировок и историю измерений клиента. Вес указан в десятых долях килограмма.

**Запрос**

```http
GET /progress
```

**Ответ**

```json
{
  "data": {
    "goal_tenths": 650,
    "workouts": 12,
    "history": [
      {"date": "2026-03-24", "tenths": 689},
      {"date": "2026-03-25", "tenths": 686}
    ]
  }
}
```

## PUT /progress/weight/{date}

Добавляет или заменяет измерение веса за указанную дату и возвращает обновлённый прогресс. Значение `684` соответствует 68,4 кг.

**Запрос**

```http
PUT /progress/weight/2026-03-26
Content-Type: application/json

{"tenths": 684}
```

**Ответ**

```json
{
  "data": {
    "goal_tenths": 650,
    "workouts": 12,
    "history": [
      {"date": "2026-03-24", "tenths": 689},
      {"date": "2026-03-25", "tenths": 686},
      {"date": "2026-03-26", "tenths": 684}
    ]
  }
}
```
