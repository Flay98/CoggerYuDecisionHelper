package MCD.demo;

import MCD.consistency.*;
import MCD.consistency.cli.*;
import MCD.consistency.decision.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Distribution entry point. Original CLI entry points, defaults and mathematical code remain unchanged. */
public final class DemoCli {
    private DemoCli() { }
    public static void main(String[] args) {
        // Explicit UTF-8 for reproducible redirected output on Java 17; original mode retains legacy streams.
        boolean original=args.length>0 && args[0].equals("original");
        PrintStream out=original?System.out:new PrintStream(System.out,true,StandardCharsets.UTF_8);
        PrintStream err=original?System.err:new PrintStream(System.err,true,StandardCharsets.UTF_8);
        int code=run(args,out,err);if(code!=0)System.exit(code);
    }
    public static int run(String[] args,PrintStream out,PrintStream err) {
        try {
            String command=args.length==0?"help":args[0];
            if(!Set.of("help","--help","analyze","cosine","genetic","compare","decision","reproduce","original","verify").contains(command))
                throw new IllegalArgumentException("Неизвестная команда: "+command);
            String[] tail=Arrays.copyOfRange(args,Math.min(1,args.length),args.length);
            if(command.equals("help")||command.equals("--help")||Arrays.asList(tail).contains("--help")) { out.print(help(command));return 0; }
            if(command.equals("original")) {
                if(tail.length!=0)throw new IllegalArgumentException("original не принимает параметры");
                MCD.Main.main(new String[0]);return 0;
            }
            if(command.equals("verify")) {
                var p=CliOptions.parse(tail,Set.of("--expected","--actual"));
                if(!p.values().keySet().containsAll(Set.of("--expected","--actual")))throw new IllegalArgumentException("verify требует --expected КАТАЛОГ --actual КАТАЛОГ");
                DemoVerifier.verify(Path.of(p.values().get("--expected")),Path.of(p.values().get("--actual")));
                out.println("Проверка пройдена: матрицы, показатели, параметры, статусы и рейтинги совпадают с эталоном. Время и абсолютные пути не сравниваются.");return 0;
            }
            if(command.equals("reproduce")) {
                var p=CliOptions.parse(tail,Set.of("--output-dir"));
                Path output=DemoOutputs.create(p.values().containsKey("--output-dir")?Path.of(p.values().get("--output-dir")):null,"articles",command,"fixed-plan");
                DemoReproduction.run(output,out);return 0;
            }
            if(command.equals("decision")) {
                var p=DecisionArguments.parse(tail); if(p.help()){out.print(help(command));return 0;}
                var input=new MatrixFileReader().read(p.matrix());
                var table=new AlternativesReader().read(p.alternatives(),p.directions(),input.matrix().size());
                var analysis=new DecisionRunner().analyze(input,p.alternatives(),table,p);
                Path output=DemoOutputs.create(explicitOutput(tail),DemoOutputs.stem(p.matrix()),command,p.includeCoggerYu()?"with-cogger-yu":"both-mutations");
                new DecisionWriter().write(analysis,output);DemoReport.initial(input,out);DemoReport.decision(analysis,output,out);return 0;
            }
            if(tail.length==0) {out.print(help(command));return 0;}
            var list=new ArrayList<>(List.of(tail)); boolean both=list.remove("--both-mutations");
            if(both && !command.equals("compare"))throw new IllegalArgumentException("--both-mutations допустим только для compare");
            if(list.stream().anyMatch(x->x.equals("--method")||x.startsWith("--method=")))throw new IllegalArgumentException("Метод задаётся названием команды, параметр --method не нужен");
            String selected=command.equals("cosine")?"cosine":command.equals("genetic")?"genetic":"both";
            list.add("--method");list.add(selected);
            var p=CliArguments.parse(list.toArray(String[]::new));
            var input=new MatrixFileReader().read(p.input());
            if(command.equals("analyze")) {
                // Parse only file/output options for analysis; correction switches would silently do nothing.
                CliOptions.parse(tail,Set.of("--input","--output-dir"));
                Path output=DemoOutputs.create(explicitOutput(tail),DemoOutputs.stem(p.input()),command,"metrics");
                DemoReport.initial(input,out);DemoReport.analyze(input,output,out);return 0;
            }
            var analysis=new AnalysisRunner().analyze(input,p); AnalysisResult extra=null;
            if(both) {
                var g=p.geneticOptions();var other=g.mutationMode()==GeneticMutationMode.UPPER_ONLY?GeneticMutationMode.BIDIRECTIONAL:GeneticMutationMode.UPPER_ONLY;
                var options=new GeneticCorrectionOptions(g.populationSize(),g.maxGenerations(),g.targetK(),g.minimumComparison(),g.maximumComparison(),g.seed(),g.maxMutationAttempts(),other);
                extra=new AnalysisRunner().analyze(input,new CliArguments(input.path(),p.outputDirectory(),CliArguments.Method.GENETIC,p.cosineOptions(),options,false));
            }
            Path output=DemoOutputs.create(explicitOutput(tail),DemoOutputs.stem(p.input()),command,both?"both-mutations":command.equals("cosine")?"ci":p.geneticOptions().mutationMode().name());
            DemoReport.initial(input,out);DemoReport.corrections(analysis,extra,output,out);return 0;
        } catch(com.google.gson.JsonParseException ex) {err.println("Ошибка JSON: "+ex.getMessage());return 2;}
        catch(IOException ex) {err.println("Ошибка файлов: "+ex.getMessage());return 1;}
        catch(IllegalArgumentException ex) {err.println("Ошибка параметров или данных: "+ex.getMessage()+". Справка: java -jar dist/decision-helper.jar help");return 2;}
        catch(ArithmeticException|IllegalStateException ex) {err.println("Ошибка вычисления или проверки: "+ex.getMessage());return 1;}
    }
    private static Path explicitOutput(String[] args) {
        for(int i=0;i<args.length;i++) {
            if(args[i].equals("--output-dir"))return Path.of(args[i+1]);
            if(args[i].startsWith("--output-dir="))return Path.of(args[i].substring("--output-dir=".length()));
        }
        return null;
    }
    public static String help(String command) {
        return """
                CoggerYuDecisionHelper — анализ и исправление матриц парных сравнений
                Запуск: java -jar dist/decision-helper.jar КОМАНДА [параметры]
                  help       Справка (также КОМАНДА --help)
                  analyze    Только CI и K: --input matrix.csv|json
                  cosine     Косинусный метод 2018: --input matrix.csv|json
                  genetic    Генетический алгоритм 2026: --input matrix.csv|json
                  compare    Независимый запуск cosine и genetic; --both-mutations добавляет второй режим GA
                  decision   Рейтинг: --matrix criteria.csv --alternatives table.csv --directions max,min,max
                  reproduce  Контрольные примеры статей в отдельном рабочем каталоге
                  original   Исходная интерактивная программа Cogger–Yu
                  verify     --expected КАТАЛОГ_ЭТАЛОНА --actual КАТАЛОГ_РЕЗУЛЬТАТА
                Общие параметры исправления и decision:
                  --seed ЦЕЛОЕ                 По умолчанию 0; в демонстрации задаётся 42
                  --min-comparison ЧИСЛО       Явная нижняя граница шкалы
                  --max-comparison ЧИСЛО       Явная верхняя граница шкалы
                  --cosine-target-ci ЧИСЛО     По умолчанию 0.1; остановка CI <= порога
                  --genetic-target-k ЧИСЛО     По умолчанию 0.3; остановка K < порога
                  --max-iterations ЦЕЛОЕ       По умолчанию 100
                  --max-generations ЦЕЛОЕ      По умолчанию 100
                  --population ЦЕЛОЕ           По умолчанию 1000
                genetic/compare: --mutation-mode UPPER_ONLY (по умолчанию) | BIDIRECTIONAL
                decision: --include-cogger-yu добавляет исходные веса и собственные баллы Cogger–Yu (шкала P=2)
                decision: --criterion-order speed,cost,accuracy (необязательная проверка порядка)
                Вывод: --output-dir НОВЫЙ_КАТАЛОГ; по умолчанию results/вход/команда/режим/run-NNNNNN.
                Повторные запуски разделены; непустой явно заданный каталог отклоняется.
                По умолчанию GA использует [1/7,7], cosine — без дополнительной шкалы.
                Для Sayadi 4x4 явно задайте --min-comparison 0.1111111111111111 --max-comparison 9.
                Цель CI и цель K различны. Код 0 означает выполнение программы, а не достижение обоих порогов.
                Пример: java -jar dist/decision-helper.jar compare --input examples/input/inconsistent_3x3.csv --seed 42
                """;
    }
}
