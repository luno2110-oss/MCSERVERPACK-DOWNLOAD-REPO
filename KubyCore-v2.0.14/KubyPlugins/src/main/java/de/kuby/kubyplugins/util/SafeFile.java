package de.kuby.kubyplugins.util;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Datei in einem Zug ersetzen: erst eine Nachbardatei schreiben, dann umbenennen. Bricht der Server mittendrin ab, liegt
 * immer noch der ganze alte oder schon der ganze neue Stand da, nie eine halbe Datei.
 */
public final class SafeFile {

    private SafeFile() {}

    /** sync = erst zurückkehren, wenn die Daten wirklich auf der Platte sind (für Geldbuchungen). */
    public static void write(File file, String text, boolean sync) throws IOException {
        Path target = file.getAbsoluteFile().toPath();
        Files.createDirectories(target.getParent());
        Path tmp = target.resolveSibling(target.getFileName() + ".neu");
        try (FileOutputStream out = new FileOutputStream(tmp.toFile())) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
            if (sync) out.getFD().sync();
        }
        try {
            Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
