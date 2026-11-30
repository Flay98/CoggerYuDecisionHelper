# Готовая программа

Требуется Java 17 или более новая совместимая версия. Для запуска достаточно Java;
Gradle, Python, IDE и сеть не требуются.

Из корня распакованного репозитория:

```text
java -jar dist/decision-helper.jar help
```

Сборка из исходников: `./gradlew prepareDist` (Windows: `.\gradlew.bat prepareDist`).
`SHA256SUMS` содержит хеш JAR. На Linux: `cd dist` и `sha256sum -c SHA256SUMS`.
На PowerShell: `Get-FileHash dist/decision-helper.jar -Algorithm SHA256`.
Лицензии проекта, Gson и уведомление JAMA включены в META-INF/licenses внутри JAR.
