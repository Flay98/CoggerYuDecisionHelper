package MCD.demo;

import MCD.consistency.reproduction.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Small pinned inputs/references are embedded; generated research results stay in a fresh user workspace. */
public final class DemoReproduction {
    private DemoReproduction() { }
    public static void run(Path output,PrintStream out) throws IOException {
        Set<String> files=new TreeSet<>(PublishedReferences.pinnedHashes().keySet());
        for(var own:ReproductionPlan.OWN_CASES)files.add(own.input());
        for(String file:files) {
            Path target=output.resolve(file);Files.createDirectories(target.getParent());
            try(InputStream in=DemoReproduction.class.getResourceAsStream("/demo-reproduction/"+file)) {
                if(in==null)throw new IOException("В JAR отсутствует ресурс: "+file);
                Files.copy(in,target);
            }
        }
        var result=ArticleReproduction.run(output);
        out.println("ВОСПРОИЗВЕДЕНИЕ ДОСТУПНЫХ ПРИМЕРОВ ПУБЛИКАЦИЙ");
        for(var s:result.summaries())out.printf(java.util.Locale.ROOT,"%s: цель достигнута %d/%d, среднее число поколений %.3f, средний K %.12g%n",s.mutationMode(),s.successes(),s.runs(),s.meanGenerations(),s.meanFinalK());
        out.println("Независимые контрольные примеры косинусного метода: "+result.ownCosineRuns().size());
        out.println("Матрицы и индексы повторно проверены. Это не точное воспроизведение массовых опытов авторов.");
        out.println("Результаты: "+output);
    }
}
