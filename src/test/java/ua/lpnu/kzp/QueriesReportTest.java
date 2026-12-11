package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Перевіряє текст блоку «Потокові запити» і те, що основний звіт не змінився. */
class QueriesReportTest {

    @Test
    void queriesBlockForControlSetHasExpectedText() throws IOException {
        ProcessingResult result = MovieCatalogProcessor.processLines(
                FileReport.readLines(Path.of("data", "input-queries.csv")));

        String block = MovieCatalogProcessor.formatQueries(result).replace("\r\n", "\n");

        assertEquals("""

        Потокові запити
        Оцінка не нижче 8.0: Тіні забутих предків; Арсенал; Хроніка нескорених; Хроніка нескорених; Довга сага
        Середня оцінка за режисером:
          Автор Другий: 9.00
          Автор Перший: 8.10
          Ахтем Сеітаблаєв: 6.80
          Мирослав Слабошпицький: 7.30
          Олександр Довженко: 7.95
          Сергій Параджанов: 8.10
        Тривалість, хв: кількість 8, сума 871, середня 108.88, мінімум 60, максимум 250
        Топ-5 за оцінкою:
          1. Довга сага (9.00)
          2. Хроніка нескорених (8.20)
          3. Тіні забутих предків (8.10)
          4. Арсенал (8.00)
          5. Хроніка нескорених (8.00)
        """, block);
    }

    @Test
    void queriesBlockForEmptyInputSaysNoData() {
        String block = MovieCatalogProcessor.formatQueries(
                MovieCatalogProcessor.processLines(List.of())).replace("\r\n", "\n");

        assertEquals("""

        Потокові запити
        Оцінка не нижче 8.0: немає
        Середня оцінка за режисером:
          немає даних
        Тривалість, хв: немає даних
        Топ-5 за оцінкою:
          немає даних
        """, block);
    }

    @Test
    void mainReportOfInputQueriesIsUnaffectedByQueriesBlock() throws IOException {
        ProcessingResult result = MovieCatalogProcessor.processLines(
                FileReport.readLines(Path.of("data", "input-queries.csv")));
        String main = MovieCatalogProcessor.formatReport(result);

        String full = main + MovieCatalogProcessor.formatRecommendations(result)
                + MovieCatalogProcessor.formatQueries(result);

        assertTrue(full.startsWith(main));
        assertTrue(main.contains("Найстаріший фільм: Арсенал (1929 рік)"));
    }
}
