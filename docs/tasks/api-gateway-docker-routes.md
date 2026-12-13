# Настроить маршруты API Gateway в Docker

**Роль:** Backend. **ИСР** — 2.2.2. **Issue:** #10

## Чек-лист
- [ ] Проверить маршруты workspace и workspace-processor в Docker-профиле Gateway.
- [ ] На локальном Compose проверить один адрес для auth, профиля, workspace, документов и чтения аудио.
- [ ] Проверить CORS с адреса веб-клиента и обработку 401 при истёкшей сессии.

## Результат
Команды запуска и smoke-проверки для фронтенда и QA.

Конфигурация: [`configurations/gateway-server/gateway-server-docker.yml`](../../configurations/gateway-server/gateway-server-docker.yml)
