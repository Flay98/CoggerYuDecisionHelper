# Очистка перед демонстрацией

Удалены старые классы и копии ресурсов `out/`, настройки `.idea/`, `.PVS-Studio/` и модуль IDE.
Удалены только восстанавливаемые входы comparison/PILOT и comparison/SMOKE.
Их конфигурации и сводки сохранены: оценка PILOT используется при обосновании плана REPORT.
Сводки SMOKE сохранены для аудита и проверки префиксов; результаты воспроизведения публикаций,
все REPORT, PNG и SVG сохранены. Оба формата графиков используются для просмотра и печати.
Существующие пути examples/matrices и examples/decision сохранены для совместимости;
examples/input содержит небольшие идентичные демонстрационные копии.

Файлы, удалённые из рабочего дерева (удаления доступны в git diff):

- `.PVS-Studio/ide-warnings.json`
- `.PVS-Studio/settings.json`
- `.idea/.gitignore`
- `.idea/misc.xml`
- `.idea/modules.xml`
- `.idea/uiDesigner.xml`
- `.idea/vcs.xml`
- `experiments/comparison/inputs/PILOT/A_n03_m000.csv`
- `experiments/comparison/inputs/PILOT/A_n03_m000.json`
- `experiments/comparison/inputs/PILOT/A_n06_m000.csv`
- `experiments/comparison/inputs/PILOT/A_n06_m000.json`
- `experiments/comparison/inputs/PILOT/A_n10_m000.csv`
- `experiments/comparison/inputs/PILOT/A_n10_m000.json`
- `experiments/comparison/inputs/PILOT/B_n03_m000.csv`
- `experiments/comparison/inputs/PILOT/B_n03_m000.json`
- `experiments/comparison/inputs/PILOT/B_n06_m000.csv`
- `experiments/comparison/inputs/PILOT/B_n06_m000.json`
- `experiments/comparison/inputs/PILOT/B_n10_m000.csv`
- `experiments/comparison/inputs/PILOT/B_n10_m000.json`
- `experiments/comparison/inputs/PILOT/WARMUP_n6.csv`
- `experiments/comparison/inputs/PILOT/WARMUP_n6.json`
- `experiments/comparison/inputs/SMOKE/A_n03_m000.csv`
- `experiments/comparison/inputs/SMOKE/A_n03_m000.json`
- `experiments/comparison/inputs/SMOKE/A_n05_m000.csv`
- `experiments/comparison/inputs/SMOKE/A_n05_m000.json`
- `experiments/comparison/inputs/SMOKE/B_n03_m000.csv`
- `experiments/comparison/inputs/SMOKE/B_n03_m000.json`
- `experiments/comparison/inputs/SMOKE/B_n05_m000.csv`
- `experiments/comparison/inputs/SMOKE/B_n05_m000.json`
- `experiments/comparison/inputs/SMOKE/WARMUP_n5.csv`
- `experiments/comparison/inputs/SMOKE/WARMUP_n5.json`
- `out/production/СoggerYu/Jama/ChangeLog`
- `out/production/СoggerYu/Jama/CholeskyDecomposition.class`
- `out/production/СoggerYu/Jama/EigenvalueDecomposition.class`
- `out/production/СoggerYu/Jama/LUDecomposition.class`
- `out/production/СoggerYu/Jama/Matrix.class`
- `out/production/СoggerYu/Jama/QRDecomposition.class`
- `out/production/СoggerYu/Jama/SingularValueDecomposition.class`
- `out/production/СoggerYu/Jama/examples/MagicSquareExample.class`
- `out/production/СoggerYu/Jama/test/TestMatrix.class`
- `out/production/СoggerYu/Jama/util/Maths.class`
- `out/production/СoggerYu/MCD/Application.class`
- `out/production/СoggerYu/MCD/CSVReader.class`
- `out/production/СoggerYu/MCD/ChoiceMethod.class`
- `out/production/СoggerYu/MCD/Main.class`
- `out/production/СoggerYu/MCD/Matrix.class`
- `out/production/СoggerYu/MCD/Ranker$1.class`
- `out/production/СoggerYu/MCD/Ranker.class`
- `out/test/СoggerYu/MCD/RankerTest.class`
- `СoggerYu.iml`

Историческая книга перемещена в docs/history без изменения байтов.

Также удалены устаревшие бинарные файлы из src/Jama, не используемые Gradle:

- `src/Jama/CholeskyDecomposition.class`
- `src/Jama/EigenvalueDecomposition.class`
- `src/Jama/LUDecomposition.class`
- `src/Jama/Matrix.class`
- `src/Jama/QRDecomposition.class`
- `src/Jama/SingularValueDecomposition.class`
- `src/Jama/examples/MagicSquareExample.class`
- `src/Jama/test/TestMatrix.class`
- `src/Jama/util/Maths.class`
