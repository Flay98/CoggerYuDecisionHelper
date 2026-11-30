package MCD.demo;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;

/** New demonstration commands never reuse a nonempty directory or write into research data. */
public final class DemoOutputs {
    private DemoOutputs() { }
    public static Path create(Path requested, String stem, String command, String mode) throws IOException {
        Path cwd=Path.of("").toRealPath();
        Path target=requested==null?cwd.resolve("results").resolve(stem).resolve(command).resolve(mode):requested.toAbsolutePath().normalize();
        for(Path p=target;p!=null;p=p.getParent())
            if(Files.isSymbolicLink(p)) throw new IllegalArgumentException("Каталог результатов содержит символическую ссылку: "+p);
        Path parent=target;
        while(!Files.exists(parent)) parent=parent.getParent();
        Path physical=parent.toRealPath().resolve(parent.relativize(target)).normalize();
        for(String protectedName:List.of("examples","experiments","src","test","lib","dist","gradle","docs",".git",".idea")) {
            if(physical.startsWith(cwd.resolve(protectedName)))
                throw new IllegalArgumentException("Защищённый каталог: "+target+". Используйте results/ или новый внешний каталог.");
        }
        if(physical.equals(cwd)) throw new IllegalArgumentException("Корень проекта нельзя использовать для результатов");
        if(requested==null) {
            Files.createDirectories(target);
            for(int i=1;i<=999999;i++) {
                Path candidate=target.resolve(String.format(java.util.Locale.ROOT,"run-%06d",i));
                try { return Files.createDirectory(candidate); } catch(FileAlreadyExistsException ignored) { /* reserve next ID */ }
            }
            throw new IOException("Исчерпан диапазон номеров запусков");
        }
        if(Files.exists(target)) {
            if(!Files.isDirectory(target)) throw new IllegalArgumentException("Выходной путь не является каталогом: "+target);
            try(var files=Files.list(target)) {
                if(files.findAny().isPresent()) throw new IllegalArgumentException("Каталог результатов не пуст: "+target+". Укажите новый каталог.");
            }
        }
        Files.createDirectories(target);
        return target;
    }
    public static String stem(Path input) {
        String file=input.getFileName().toString(); int dot=file.lastIndexOf('.');
        return (dot>0?file.substring(0,dot):file).replaceAll("[^\\p{L}\\p{N}_-]","_");
    }
}
