# ObCIdian backend: бинарный комплект GitHub Actions

`SOURCE-COMMIT.txt` указывает точную ревизию. До распаковки проверьте `sha256sum -c obcidian-backend-<SHA>.tar.gz.sha256`, после распаковки — `sha256sum -c SHA256SUMS` в корне комплекта. JAR запустятся с Java 21; исходники и Gradle для запуска уже не требуются. Публикация этого комплекта не разворачивает его автоматически.

В изолированном тестовом окружении нужны PostgreSQL 17 с pgvector, отдельные пустые БД `auth_db`/`rag_workspace_db` со схемами `auth_user`/`rag`, локальный Ollama на `127.0.0.1:11435` с `mxbai-embed-large` и `qwen2:0.5b`, и локальное S3-совместимое хранилище на `127.0.0.1:19000`. Формат конфигурации для этой среды сохранён в `local-demo/*.yml`. Ничего не открывайте наружу и не используйте данные production.

Запустите `python3 local-demo/ollama_compat.py` для совместимости версии локального API. Установите один и тот же случайный, локальный `SECURITY_JWT_SECRET` для всех трёх JVM, учётные данные локальной БД через `SPRING_DATASOURCE_USERNAME` и `SPRING_DATASOURCE_PASSWORD`, для RAG значения `MINIO_USERNAME`, `MINIO_KEY`, `MINIO_BUCKET`. Пустой репозиторий не хранит эти значения. Запустите отдельные процессы:

```bash
# Auth: SPRING_DATASOURCE_URL=jdbc:postgresql://127.0.0.1:15432/auth_db?currentSchema=auth_user,public
java -jar services/auth-ms.jar --spring.config.location=file:./local-demo/auth.yml
# RAG: SPRING_DATASOURCE_URL=jdbc:postgresql://127.0.0.1:15432/rag_workspace_db?currentSchema=rag,public
java -jar services/rag-workspace-ms.jar --spring.config.location=file:./local-demo/rag.yml
java -jar services/gateway-server.jar --spring.config.location=file:./local-demo/gateway.yml
```

URL выше задаётся для соответствующего процесса, не глобально между Auth и RAG. Liquibase создаёт таблицы при первом старте на пустой БД. Frontend запускается отдельно на проверенном `http://localhost:3000` и проксирует API в Gateway `127.0.0.1:18080`. Промышленное развёртывание требует согласованной среды и отдельного процесса доставки; профиль, аудио и AI smoke в этом workflow не проверяются.
