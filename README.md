# Микросервисное приложение «Банк»

Учебный микросервисный проект, реализующий функциональность виртуального банка с веб-интерфейсом. Пользователь (клиент банка) может редактировать данные своего аккаунта, пополнять счёт и снимать с него виртуальные деньги, а также переводить средства на счёт другого клиента.

Проект демонстрирует применение паттернов микросервисной архитектуры и развертывание бэкэнд-составляющей в K8s через Helm Charts.

## Состав приложения

| Компонент | Назначение |
|---|---|
| **Front UI** | Веб-интерфейс (одна HTML-страница после аутентификации). Выполняет запросы в микросервисы **только через Gateway API**. Авторизация — OAuth 2.0 Authorization Code Flow. |
| **Gateway API** | K8s, через настроенный Ingress |
| **Accounts** | Хранит аккаунты и счета: логин, фамилия и имя, дата рождения, сумма на счету. Ходит в **Notifications** по Client Credentials Flow. |
| **Cash** | Пополнение и снятие денег. Ходит в **Accounts** и **Notifications** по Client Credentials Flow. |
| **Transfer** | Перевод денег между счетами разных пользователей. Ходит в **Accounts** и **Notifications** по Client Credentials Flow. |
| **Notifications** | Отправляет уведомления о выполненных действиях (лог). |
| **Service Discovery** | K8s |
| **Config Server** | K8s |
| **OAuth 2.0 Server** | Keycloak |

---

# Взаимодействие компонентов

### UI (webui)
- Аутентифицирует пользователя через Keycloak.
- Получает user-token (JWT).
- Делает запросы к Gateway с пользовательским токеном.
- Показывает страницу перевода и результат операции.

### transfer-service
- Принимает запросы с user-token.
- Проверяет роли пользователя (`USER`, `transfer.write`).
- Для вызова accounts-service получает service-token (Client Credentials Flow).
- Проверяет владельца счёта и выполняет перевод.

### cash-service
- Принимает запросы с user-token.
- Проверяет роли пользователя (`USER`, `cash.ops`).
- Для вызова accounts-service получает service-token (Client Credentials Flow).
- Проверяет владельца счёта и производит операции со счетом.

### account-service
- Принимает запросы с service-token.
- Проверяет роль (`USER`) для работы с данными пользователя
- Проверяет роли (`SERVICE`, `accounts.write`) для операций с деньгами.
- Выполняет перевод.

### notification-service
- Принимает запросы с service-token.
- Выводит в лог уведомления от остальных сервисов
- Проверяет роли (`SERVICE`,`notification.send`) 

### Keycloak
- Управляет пользователями, ролями и клиентами.
- Выдаёт JWT для UI и сервисов.



---

# Запуск проекта

## 1. Keycloak

В проекте есть экспорт realm’а:

[bank-realm.json](.dev/keycloak/realms/bank-realm-realm.json)

Он включает:

- realm `bank-realm`;
- пользователей (`tu1`, `tu2`, `tu3`); 
- роли (`Service`, `USER`, `TRANSFER_WRITE`, `CASH_OPS`, `ACCOUNTS_WRITE`, `NOTIFICATION_SEND`);
- клиентов (`bank-ui`, `transfer-service`, `cash-service`, `account-service`, `notification-service`);
- протокольные мапперы.

**Создавать realm, роли, пользователей или клиентов вручную НЕ нужно.**
При запуске контейнера Keycloak автоматически применяет этот экспорт,
и вы сразу получаете полностью готовый к работе Keycloak без ручной настройки.

### Запуск Keycloak

```bash
cd .dev
docker compose up
```

Keycloak поднимется на:

```
http://keycloak:8085
```

Перед паботой с Keycloak необходимо прописать 
```
127.0.0.1    keycloak
```
в hosts и сбросить DNS кэш командой (Windows)
```
ipconfig /flushdns
```
Эти действия необходимы, чтобы докер образы с сервисами могли корректно взаимодействовать с Keycloak.

---

## 2. Ручной запуск сервисов
### Бэкэнд
Бэкэнд сервисы разворачиваются в K8s через Helm Chart.

Предварительно нужно:
1) Собрать проект и Docker-образы:
```bash
gradlew.bat build -x test -x contractTest
```
2) Собрать Docker-образы:
```bash
docker build -t notification-service:1.0 ./services/notification-service  
docker build -t account-service:1.0 ./services/account-service  
docker build -t cash-service:1.0 ./services/cash-service  
docker build -t transfer-service:1.0 ./services/transfer-service  
```
3) Развернуть сервисы в K8s с помощью helm
```bash
helm dependency update .\my-bank-chart\ 
helm dependency build .\my-bank-chart\
helm install bank-app .\my-bank-chart\ -f .\my-bank-chart\values.yaml -f .\my-bank-chart\values-secret.yaml
```

### Фронт
```bash
docker compose up
```

UI будет доступен по адресу:

```
http://localhost:8084
```

## 3. Jenkins CI/CD Pipeline
В проекте присутствует Jenkinsfile с пайплайном для сборки и развертывания Бэкэнд части проекта, а так же для сборки образа фронтовой части.
Пайплайн рассчитан на локально развернутый Jenkins.

# Дополнительная информация
### У тестовых пользователей одинаковые пароли в keycloak (`12345`)

# Возможные проблемы

В ходе импорта данных в Keycloak могут сбиться `credentials` для сервисов. 
Если это произошло, нужно залогиниться в Keycloak под `admin\admin`, перегенерировать `credentials` и прописать их в [values-secret.yaml](my-bank-chart/values-secret.yaml)