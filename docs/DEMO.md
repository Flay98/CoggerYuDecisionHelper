# Сценарий видео: 5–7 минут

Предварительное условие: Java 17 установлена, готовый JAR включён в скачиваемую
версию репозитория. Установка среды и сборка в обязательную часть видео не входят.
Все команды выполняются из корня распакованного проекта. Каталог `results/video`
перед записью не должен содержать предыдущих запусков: при повторной записи нужно
выбрать другое имя (например, `results/video2`) во всех командах.

## 0:00–0:50 — скачивание и подготовка

Открыть https://github.com/Flay98/CoggerYuDecisionHelper, показать **Code → Download ZIP**,
скачать и распаковать архив. Открыть терминал в распакованном каталоге.
Показать `dist`, `examples/input` и краткий README.

```text
java -version
java -jar dist/decision-helper.jar help
```

Пояснение: для готовой программы достаточно Java; Gradle, Python и IDE не нужны.

## 0:50–1:30 — исходные данные и показатели

Открыть `examples/input/inconsistent_3x3.csv` в текстовом редакторе: три строки, три столбца.

```text
java -jar dist/decision-helper.jar analyze --input examples/input/inconsistent_3x3.csv --output-dir results/video/analyze
```

Ожидается CI ≈ **0.183720900491**, K ≈ **0.833333333333**.
Оба порога нарушены. Критерии остановки различны: CI ≤ 0.1 и K < 0.3.

## 1:30–2:15 — исправление двумя методами

```text
java -jar dist/decision-helper.jar cosine --input examples/input/inconsistent_3x3.csv --output-dir results/video/cosine
java -jar dist/decision-helper.jar genetic --input examples/input/inconsistent_3x3.csv --seed 42 --output-dir results/video/genetic
```

Cosine: одно независимое сравнение, `a13: 1 → 6`, CI ≈ 0, K = 0,
D ≈ **1.03447281**. GA: K ≈ **0.0719446052082**, CI ≈ **0.000309721058222**,
3 поколения, 2 изменённых сравнения, D ≈ **0.722019312**.
Пояснение: уменьшение противоречий достигается изменением исходных оценок;
точность экспертных суждений не доказывается одним индексом.

## 2:15–3:15 — сравнение и проверка файлов

```text
java -jar dist/decision-helper.jar compare --input examples/input/inconsistent_3x3.csv --seed 42 --output-dir results/video/compare
java -jar dist/decision-helper.jar verify --expected examples/expected/inconsistent_3x3 --actual results/video/compare
```

Открыть `results/video/compare/comparison.csv`, `cosine_corrected.csv`,
`genetic_corrected.csv`, затем `result.json` (параметры и история).
Ожидается сообщение «Проверка пройдена». Время и абсолютные пути не сравниваются.
Каждый метод получил одну исходную МПС — это независимое сравнение.
`TARGET_REACHED` означает достижение собственной цели метода;
`MAX_ITERATIONS` или `MAX_GENERATIONS` означали бы лимит без достижения цели.

## 3:15–4:00 — опубликованный пример 2026 года

```text
java -jar dist/decision-helper.jar compare --input examples/input/sayadi_4x4.csv --seed 42 --min-comparison 0.1111111111111111 --max-comparison 9 --output-dir results/video/sayadi
java -jar dist/decision-helper.jar verify --expected examples/expected/sayadi_4x4 --actual results/video/sayadi
```

Исходные CI ≈ **0.0245317176445**, K = **0.55**.
Cosine: `ALREADY_ACCEPTABLE`, без изменений. GA `UPPER_ONLY`: K ≈ **0.237072680424**,
5 поколений. Границы шкалы указаны явно, поскольку матрица содержит 8 и 9.
Исправленная матрица может отличаться от опубликованной из-за стохастичности и уточнений операторов.

## 4:00–5:15 — практическое влияние на выбор альтернатив

Показать `criteria_3x3.csv`, `alternatives_3x3.csv`: speed и accuracy максимизируются,
cost минимизируется.

```text
java -jar dist/decision-helper.jar decision --matrix examples/input/criteria_3x3.csv --alternatives examples/input/alternatives_3x3.csv --directions max,min,max --seed 42 --output-dir results/video/decision
java -jar dist/decision-helper.jar verify --expected examples/expected/decision --actual results/video/decision
```

Открыть `criterion_weights.csv` и `ranking_comparison.csv`.
Исходные веса ≈ **(0.463815853, 0.280936446, 0.255247701)**, рейтинг **C > B > A**.
После cosine веса **(2/3, 2/9, 1/9)**, рейтинг **A > B > C**.
GA `UPPER_ONLY`: **A > B > C**; `BIDIRECTIONAL`: **C > B > A**.
Пояснение: главный правый собственный вектор + нормализация + взвешенная сумма —
отдельная интеграционная процедура, не исходный алгоритм Cogger–Yu.

## 5:15–6:30 — научные материалы и завершение

Открыть сохранённые документы, не запускать тяжёлые эксперименты:

- `experiments/reproduction/summary/report.md` — проверки доступных примеров статей.
- `experiments/comparison/summary/REPORT/report.md` и график в `figures/REPORT` — 64 общие МПС.
- `experiments/kurennykh2018/summary/REPORT/report.md` — 8000 МПС, цель CI достигнута
  для **7074/8000**, из **7644** требовавших коррекции успешно исправлены **6718**,
  неудачных коррекций **926**. Часть закономерностей подтверждена, точное воспроизведение не достигнуто.

При наличии времени выполнить короткую проверку публикаций:

```text
java -jar dist/decision-helper.jar reproduce --output-dir results/video/reproduce
```

Ожидается 10/10 достижений K < 0.3 для каждого режима GA и три отдельных контрольных
примера cosine. Они запускаются в новом каталоге, не изменяя сохранённые материалы.
Для показа исходного интерфейса: `java -jar dist/decision-helper.jar original`, затем выбрать `1` (выход).

Рекомендуемый финальный комментарий: программа включает автономный запуск,
проверяемые числовые примеры и сохранённые исследовательские результаты;
снижение несогласованности может менять рейтинг, но не заменяет содержательную оценку эксперта.

## Дополнительные 30–45 секунд: исходный Cogger–Yu

Этот блок можно включить вместо необязательного короткого запуска reproduce,
сохранив общий хронометраж около 5–7 минут. Открыть согласованную МПС
`examples/decision/cogger_yu/consistent_3x3.csv`: соседние оценки равны 2.

```text
java -jar dist/decision-helper.jar decision --matrix examples/decision/cogger_yu/consistent_3x3.csv --alternatives examples/decision/cogger_yu/alternatives_3x3.csv --directions max,min,max --include-cogger-yu --seed 42 --min-comparison 0.0625 --max-comparison 16 --output-dir results/video/cogger-yu
java -jar dist/decision-helper.jar verify --expected examples/decision/cogger_yu/expected/consistent_3x3 --actual results/video/cogger-yu
```

Показать `comparison.csv` — пять сценариев. Все аналитические МПС совпадают,
CI≈0, K=0, но веса различаются: Cogger–Yu ≈(0.530806,0.298578,0.170616),
Перрон ≈(0.571429,0.285714,0.142857). При общей процедуре лидеры C и A;
собственная процедура исходной программы выбирает B — показать
`cogger_yu_native_scores.csv`. Объяснить: различаются два фактора — вычисление
весов и оценивание объектов; построение по соседним оценкам не является коррекцией полной МПС.
При n≥4 в исходной реализации есть нетранзитивная рекурсия: это отмечено, но не исправлено.
[Три полных эксперимента](COGGER_YU_COMPARISON.md).
