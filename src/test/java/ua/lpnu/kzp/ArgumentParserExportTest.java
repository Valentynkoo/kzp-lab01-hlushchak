package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Перевіряє параметр {@code --export <файл>}. */
class ArgumentParserExportTest {

    @Test
    void exportPathIsRead() {
        CliOptions options = ArgumentParser.parse(new String[] {"--export", "out/movies.csv"});

        assertEquals(Path.of("out", "movies.csv"), options.export());
    }

    @Test
    void exportIsAbsentByDefault() {
        assertNull(ArgumentParser.parse(new String[] {}).export());
    }

    @Test
    void exportWithoutValueIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> ArgumentParser.parse(new String[] {"--export"}));
    }

    @Test
    void shorterConstructorsMeanNoExport() {
        assertNull(new CliOptions(false, false, Path.of("a"), Path.of("b")).export());
    }
}
