# CoggerYuDecisionHelper

Программа для лабораторной работы по дисциплине «Методы принятия решений» СПбПУ.
Она измеряет несогласованность матриц парных сравнений (МПС), исправляет их
косинусным методом 2018 года или генетическим алгоритмом 2026 года и показывает
влияние исправлений на веса критериев и рейтинг альтернатив.

Основа — [CoggerYuDecisionHelper Артёма Лазаренко](https://github.com/Th3Spac3/CoggerYuDecisionHelper),
научный руководитель — В. А. Пархоменко. Исходная программа Cogger–Yu сохранена.
Лицензия проекта — [GPL-3.0](LICENSE).

## Системные требования

**Java 17** или более новая совместимая версия и терминал.
Готовая программа работает без Gradle, Python, IntelliJ IDEA и доступа к интернету.
Для самостоятельной сборки требуется JDK 17; готовому JAR достаточно среды Java.
Новый CLI выводит UTF-8; при неверном отображении кириллицы в терминале Windows
перед запуском можно переключить кодовую страницу командой `chcp 65001`.

## Скачивание

1. Открыть [репозиторий на GitHub](https://github.com/Flay98/CoggerYuDecisionHelper).
2. Нажать **Code → Download ZIP**.
3. Распаковать архив.
4. Открыть терминал в распакованном каталоге, содержащем `dist`, `examples` и этот README.

## Быстрый запуск

Команды одинаковы в Linux, macOS и PowerShell Windows. Пути с пробелами заключаются в кавычки.

```text
java -version
java -jar dist/decision-helper.jar help
java -jar dist/decision-helper.jar compare --input examples/input/inconsistent_3x3.csv --seed 42 --output-dir results/demo-compare
java -jar dist/decision-helper.jar verify --expected examples/expected/inconsistent_3x3 --actual results/demo-compare
```

Ожидается исходный **CI ≈ 0.183720900491, K ≈ 0.833333333333**.
Косинусная коррекция заменяет `a13: 1 → 6`, после чего CI и K практически нулевые.
GA `UPPER_ONLY`, seed 42: **K ≈ 0.0719446052082**, 3 поколения.
`verify` должен сообщить, что проверка пройдена.

## Команды программы

| Команда | Назначение |
|---|---|
| `help` | Справка; также `КОМАНДА --help` |
| `analyze --input ФАЙЛ` | Исходная МПС, CI и K без исправлений |
| `cosine --input ФАЙЛ` | Косинусная коррекция |
| `genetic --input ФАЙЛ --seed 42` | Генетическая коррекция |
| `compare --input ФАЙЛ --seed 42` | Независимый запуск cosine и GA |
| `decision` | Веса критериев и рейтинг до/после трёх коррекций |
| `reproduce` | Короткая проверка доступных примеров публикаций |
| `original` | Исходное интерактивное приложение Cogger–Yu |
| `verify --expected КАТАЛОГ --actual КАТАЛОГ` | Сравнение с вычисленным демонстрационным эталоном |

Примеры отдельных запусков:

```text
java -jar dist/decision-helper.jar analyze --input examples/input/inconsistent_3x3.csv
java -jar dist/decision-helper.jar cosine --input examples/input/inconsistent_3x3.csv
java -jar dist/decision-helper.jar genetic --input examples/input/inconsistent_3x3.csv --seed 42
java -jar dist/decision-helper.jar compare --input examples/input/inconsistent_3x3.csv --seed 42 --both-mutations
java -jar dist/decision-helper.jar original
java -jar dist/decision-helper.jar reproduce
```

Параметры коррекции: `--seed`, `--min-comparison`, `--max-comparison`,
`--cosine-target-ci`, `--genetic-target-k`, `--max-iterations`, `--max-generations`, `--population`.
В `genetic` и `compare` доступен `--mutation-mode UPPER_ONLY|BIDIRECTIONAL`.
`compare --both-mutations` добавляет второй режим; `decision` всегда проверяет оба.
Значения по умолчанию сохранены: seed **0**, популяция **1000**, лимиты **100**,
CI ≤ **0.1**, K < **0.3**, 64 попытки мутации. Демонстрационные команды явно задают seed 42.
GA по умолчанию использует **[1/7, 7]**, cosine — без дополнительного ограничения шкалы.

Для опубликованной МПС с элементами 8 и 9 необходимо явно расширить диапазон:

```text
java -jar dist/decision-helper.jar genetic --input examples/input/sayadi_4x4.csv --seed 42 --mutation-mode BIDIRECTIONAL --min-comparison 0.1111111111111111 --max-comparison 9
java -jar dist/decision-helper.jar compare --input examples/input/sayadi_4x4.json --seed 42 --min-comparison 0.1111111111111111 --max-comparison 9
```

Исходные CI ≈ **0.0245317176445**, K = **0.55**. При стандартном CI ≤ 0.1
косинусный метод ничего не исправляет — его собственный критерий уже выполнен.
GA оптимизирует K: для CSV и seed 42 `UPPER_ONLY` даёт K ≈ **0.237072680424** за 5 поколений.

## Входные данные

В [examples/input](examples/input) находятся:

| Файл | Содержание |
|---|---|
| `consistent_3x3.csv` | Согласованная МПС, исправления не нужны |
| `inconsistent_3x3.csv` | Основной пример исправления |
| `sayadi_4x4.csv`, `sayadi_4x4.json` | Один опубликованный пример в двух форматах |
| `criteria_3x3.csv` | МПС критериев для рейтинга |
| `alternatives_3x3.csv` | Альтернативы A, B, C: speed, cost, accuracy |

Собственный CSV: UTF-8, запятая между значениями, точка в дробях, без заголовка;
квадратная МПС n ≥ 2, конечные положительные числа, единичная диагональ,
обратная симметричность с допуском существующей модели. Поддерживается JSON
`{"name":"необязательное имя","matrix":[[1,2],[0.5,1]]}`. Числа в кавычках не принимаются.
Таблица альтернатив имеет заголовок `alternative,критерий1,...`, уникальные имена и
строго положительные значения; её порядок критериев должен совпадать с МПС.
Старые пути `examples/matrices` и `examples/decision` сохранены для совместимости.

## Выходные данные

Без `--output-dir` создаётся новый каталог
`results/имя_входа/команда/режим/run-NNNNNN`. При повторном запуске номер увеличивается.
`--output-dir results/custom` задаёт новый или пустой каталог; непустой каталог отклоняется.
Запись в `examples`, `experiments` и каталоги исходников/дистрибутива запрещена новым CLI.
Входные данные и эталоны при обычных запусках не перезаписываются.

`compare` сохраняет `original_matrix.csv`, `cosine_corrected.csv`, `genetic_corrected.csv`,
`comparison.csv`, `result.json`. Дополнительный режим GA имеет отдельный CSV и подкаталог.
`result.json` содержит параметры, seed, статусы, CI/K, D и подробные истории;
старые поля схемы сохранены. D — среднеквадратическое логарифмическое отклонение
независимых сравнений; D = 0 означает отсутствие изменений. CSV использует полную точность double и UTF-8.
В `reproduce` копии встроенных эталонов и новые результаты размещаются только в новом рабочем каталоге.

Код завершения **0** означает выполнение команды. `TARGET_REACHED` означает достижение цели,
`ALREADY_ACCEPTABLE` — первоначально приемлемую МПС, `MAX_ITERATIONS`/`MAX_GENERATIONS` —
лимит без достижения цели. Отсутствие допустимого улучшения показывается отдельным статусом.
Ошибки файлов/вычислений возвращают 1, неверные параметры/данные/расхождения проверки — 2.

## Проверка результатов

[examples/expected](examples/expected/README.md) содержит результаты фактических запусков JAR и точные команды.
Проверка не требует Gradle или Python:

```text
java -jar dist/decision-helper.jar compare --input examples/input/consistent_3x3.csv --seed 42 --output-dir results/check-consistent
java -jar dist/decision-helper.jar verify --expected examples/expected/consistent_3x3 --actual results/check-consistent
```

Сравниваются матрицы, CI/K, изменённые сравнения, D, статусы, параметры, истории,
веса, баллы, места и победители; CI и K дополнительно пересчитываются.
Допуск: `1e-12 + 1e-10 × max(|a|, |b|)`; целочисленные JSON-поля сравниваются точно.
Время и абсолютные пути не сравниваются. При ошибке указываются файл и поле/ячейка.
Эталон необходимо выбирать для **той же команды, параметров и seed**.

## Демонстрация ранжирования альтернатив

```text
java -jar dist/decision-helper.jar decision --matrix examples/input/criteria_3x3.csv --alternatives examples/input/alternatives_3x3.csv --directions max,min,max --seed 42 --output-dir results/demo-decision
java -jar dist/decision-helper.jar verify --expected examples/expected/decision --actual results/demo-decision
```

До исправления лидер **C**, после cosine — **A**. Веса после cosine: **(2/3, 2/9, 1/9)**.
GA `UPPER_ONLY` выбирает A, `BIDIRECTIONAL` — C для заданного seed.
Изменение рейтинга не является универсальным следствием повышения согласованности.
Используется главный **правый собственный вектор**, нормализация столбцов и взвешенная сумма;
это отдельная интеграционная процедура, отличающаяся от исходного Cogger–Yu. 
Экспорт включает `criterion_weights.csv`,
`alternative_scores.csv`, `ranking_comparison.csv`, матрицы и подробные истории в `corrections/`.

## Сопоставление с исходным Cogger–Yu

Опция `decision --include-cogger-yu` добавляет пятый сценарий. Соседние оценки
должны точно представляться в исходной шкале P=2: 16,8,4,2,1,1/2,1/4,1/8,1/16.
Округление и подбор основания шкалы не выполняются. Прежний пример с соседним
значением 3 работает без этой опции, а с ней возвращает понятную ошибку.

```text
java -jar dist/decision-helper.jar decision --matrix examples/decision/cogger_yu/consistent_3x3.csv --alternatives examples/decision/cogger_yu/alternatives_3x3.csv --directions max,min,max --include-cogger-yu --seed 42 --min-comparison 0.0625 --max-comparison 16 --output-dir results/demo-cogger-yu
java -jar dist/decision-helper.jar verify --expected examples/decision/cogger_yu/expected/consistent_3x3 --actual results/demo-cogger-yu
```

С общей нормализацией веса Cogger–Yu дают лидера C, веса Перрона — A;
собственная процедура исходного приложения даёт B. Матрицы при этом совпадают.
Пятый сценарий в общей таблице использует **исходные веса Cogger–Yu с общей
интеграционной процедурой**; его собственные баллы и рейтинг экспортируются отдельно.
Это позволяет различать влияние весов и оценивания объектов.

Cogger–Yu использует n−1 соседних сравнений; корректоры — n(n−1)/2 сравнений полной МПС.
Историческая рекурсия верхнего треугольника при n≥4 может оставлять противоречия:
при соседних 2,2,2 она даёт a14=16, а не транзитивное 8. Формула сохранена буквально.

Подробная методика и результаты: [сравнение с исходным Cogger–Yu](docs/COGGER_YU_COMPARISON.md).

## Самостоятельная сборка

Linux/macOS:

```bash
./gradlew clean build
./gradlew prepareDist
```

Windows (PowerShell):

```text
.\gradlew.bat clean build
.\gradlew.bat prepareDist
```

`build` запускает тесты; отдельно: `./gradlew test` или `.\gradlew.bat test`.
`prepareDist` создаёт `dist/decision-helper.jar` и `dist/SHA256SUMS`.
При первой сборке Wrapper загружает Gradle 8.14; библиотеки уже находятся в `lib`.
После загрузки Wrapper доступна сборка `--offline`. Для запуска готового JAR загрузки не нужны.
Лицензии включены в JAR, JUnit/Hamcrest в него не входят.

## Научные эксперименты

- [Воспроизведение доступных примеров статей](experiments/reproduction/README.md).
- [Сравнение трёх конфигураций на 64 МПС](experiments/comparison/README.md), [основной отчёт](experiments/comparison/summary/REPORT/report.md).
- [Исследование Kurennykh 2018 на 8000 МПС](experiments/kurennykh2018/README.md), [результаты](experiments/kurennykh2018/summary/REPORT/report.md).

Старые Gradle CLI/задачи сохранены. Для свежего клона сначала `./gradlew benchmarkReport`,
затем `./gradlew verifyComparison`: промежуточные outputs не хранятся в Git.
Тяжёлые эксперименты и Python-графики не нужны для демонстрации JAR и не входят в обычные тесты.


Предварительные выгрузки SMOKE/PILOT доступны в [сохранённом снимке репозитория](https://github.com/Flay98/CoggerYuDecisionHelper/tree/dc2826b0fe3daf2b1709221f5234bded9ef1a19d). В рабочей ветке оставлены конфигурации, оценка ресурсов и итоговые результаты REPORT. Предварительные выгрузки можно получить заново штатными задачами Gradle; они не входят в Git.

## Структура проекта

`dist/` — готовый JAR и хеш; `examples/input/` — входы; `examples/expected/` — эталоны;
`results/` — пользовательские запуски (игнорируется Git); `src/`, `test/` — Java и JUnit;
`lib/`, `gradle/` — зависимости и Wrapper; `docs/` — инструкции и технические сведения;
`experiments/` — научные материалы.

## Ограничения

Методы используют разные цели CI и K; каждый получает одну исходную МПС независимо.
Снижение одного индекса не гарантирует снижение другого или обоснованность экспертных предпочтений.
GA стохастический, для проверки нужны одинаковые seed и параметры.
Точное воспроизведение массового исследования авторов не достигнуто: часть условий публикаций не определена.
Время зависит от оборудования. Проверки выполнены на Ubuntu/Java 17; фактическая проверка Windows и macOS не проводилась.
Исходная программа сохраняет исторический интерфейс и его ограничения; новый CLI его не заменяет.
