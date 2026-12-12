package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Перевіряє експорт у CSV із програми: успіх із round-trip та коди помилок. */
class ApplicationControllerExportTest {

    private final ApplicationController controller = new ApplicationController();

    private static Path input(Path dir, String content) throws IOException {
        Path input = dir.resolve("input.csv");
        Files.writeString(input, content, StandardCharsets.UTF_8);
        return input;
    }

    @Test
    void exportWritesCsvAndPassesRoundTrip(@TempDir Path dir) throws IOException {
        Path input = input(dir, "Земля;Олександр Довженко;1930;75;7.9\n"
                + "Тіні забутих предків;Сергій Параджанов;1965;97;8.1\n");
        Path export = dir.resolve("out").resolve("movies.csv");

        int code = controller.execute(new CliOptions(false, false, input,
                dir.resolve("report.txt"), export));

        assertEquals(ApplicationController.EXIT_OK, code);
        String csv = Files.readString(export, StandardCharsets.UTF_8);
        assertTrue(csv.startsWith("режисер,тривалість,вид,оцінка,назва,рік\n"));
        assertTrue(csv.contains("Земля"));
    }

    @Test
    void specialCharactersSurviveExportFromTheApplication(@TempDir Path dir) throws IOException {
        Path input = input(dir, "Карти, що говорять;Автор;2000;90;7.5\n"
                + "Фільм \"Лапки\";Автор;2001;80;6.5\n");
        Path export = dir.resolve("movies.csv");

        int code = controller.execute(new CliOptions(false, false, input,
                dir.resolve("report.txt"), export));

        assertEquals(ApplicationController.EXIT_OK, code);
        String csv = Files.readString(export, StandardCharsets.UTF_8);
        assertTrue(csv.contains("\"Карти, що говорять\""));
        assertTrue(csv.contains("\"Фільм \"\"Лапки\"\"\""));
    }

    @Test
    void exportFailureReturnsIoErrorCode(@TempDir Path dir) throws IOException {
        Path input = input(dir, "Земля;Олександр Довженко;1930;75;7.9\n");
        Path blocker = dir.resolve("blocker");
        Files.writeString(blocker, "x", StandardCharsets.UTF_8);

        int code = controller.execute(new CliOptions(false, false, input,
                dir.resolve("report.txt"), blocker.resolve("movies.csv")));

        assertEquals(ApplicationController.EXIT_IO_ERROR, code);
    }

    @Test
    void withoutExportNoCsvFileIsCreated(@TempDir Path dir) throws IOException {
        Path input = input(dir, "Земля;Олександр Довженко;1930;75;7.9\n");
        Path export = dir.resolve("movies.csv");

        controller.execute(new CliOptions(false, false, input, dir.resolve("report.txt")));

        assertFalse(Files.exists(export));
    }

    @Test
    void emptyCatalogExportsHeaderOnlyFile(@TempDir Path dir) throws IOException {
        Path input = input(dir, "сміття\n");
        Path export = dir.resolve("movies.csv");

        int code = controller.execute(new CliOptions(false, false, input,
                dir.resolve("report.txt"), export));

        assertEquals(ApplicationController.EXIT_OK, code);
        assertEquals("режисер,тривалість,вид,оцінка,назва,рік\n",
                Files.readString(export, StandardCharsets.UTF_8));
    }
}
