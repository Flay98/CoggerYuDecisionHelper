# Вычисленные демонстрационные эталоны

Получены фактическим запуском `java -jar dist/decision-helper.jar` 30.11.2026.
Они отличаются от научных эталонов публикаций и не используются алгоритмами для поиска ответа.

Каждая команда ниже выполнялась в новом каталоге `results/`; затем все выходные файлы
были скопированы в соответствующий каталог `examples/expected` без изменения чисел.
Программа сама не пишет в `examples/expected`.

```text
java -jar dist/decision-helper.jar compare --input examples/input/consistent_3x3.csv --seed 42 --output-dir results/expected-source/consistent_3x3
java -jar dist/decision-helper.jar compare --input examples/input/inconsistent_3x3.csv --seed 42 --output-dir results/reference-inconsistent
java -jar dist/decision-helper.jar compare --input examples/input/sayadi_4x4.csv --seed 42 --min-comparison 0.1111111111111111 --max-comparison 9 --output-dir results/expected-source/sayadi_4x4
java -jar dist/decision-helper.jar decision --matrix examples/input/criteria_3x3.csv --alternatives examples/input/alternatives_3x3.csv --directions max,min,max --seed 42 --output-dir results/reference-decision
```

Соответствие каталогов: `consistent_3x3`, `inconsistent_3x3`, `sayadi_4x4`, `decision`.
Для каждого нового запуска выбирается пустой каталог, затем выполняется:

```text
java -jar dist/decision-helper.jar verify --expected examples/expected/inconsistent_3x3 --actual results/demo-compare
```

Времена и абсолютные пути в JSON отражают среду формирования и не входят в проверку.
Числовой допуск: `1e-12 + 1e-10 × max(|a|,|b|)`; seed и целочисленные JSON-показатели — точно.
CSV, параметры, подробные истории, веса и рейтинги сверяются; CI/K пересчитываются из матриц.
Для варианта `--both-mutations` нужен эталон, сформированный с этой же опцией.
