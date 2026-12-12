package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Перевіряє предметний запис: перевірку значень, рівність, перетворення та розбір рядка CSV. */
class MovieRecordTest {

    private static final double DELTA = 0.0001;

    /** Значення полів у порядку стовпців експорту. */
    private static List<String> fields(String director, String minutes, String kind,
            String rating, String title, String year) {
        return List.of(director, minutes, kind, rating, title, year);
    }

    private static MovieRecord sample() {
        return new MovieRecord("Земля", "Олександр Довженко", 1930, 75, 7.9, MovieKind.FEATURE);
    }

    // ---------- конструктор ----------

    @Test
    void constructorStoresAllFields() {
        MovieRecord record = sample();

        assertEquals("Земля", record.getTitle());
        assertEquals("Олександр Довженко", record.getDirector());
        assertEquals(1930, record.getYear());
        assertEquals(75, record.getDurationMinutes());
        assertEquals(7.9, record.getRating(), DELTA);
        assertEquals(MovieKind.FEATURE, record.getKind());
    }

    @Test
    void constructorRejectsInvalidValues() {
        assertThrows(IllegalArgumentException.class,
                () -> new MovieRecord("  ", "Б", 2000, 90, 7.0, MovieKind.FEATURE));
        assertThrows(IllegalArgumentException.class,
                () -> new MovieRecord("А", "Б", 0, 90, 7.0, MovieKind.FEATURE));
        assertThrows(IllegalArgumentException.class,
                () -> new MovieRecord("А", "Б", 2000, 0, 7.0, MovieKind.FEATURE));
        assertThrows(IllegalArgumentException.class,
                () -> new MovieRecord("А", "Б", 2000, 90, 10.5, MovieKind.FEATURE));
        assertThrows(NullPointerException.class,
                () -> new MovieRecord("А", "Б", 2000, 90, 7.0, null));
    }

    // ---------- рівність ----------

    @Test
    void recordsWithSameFieldsAreEqual() {
        assertEquals(sample(), sample());
        assertEquals(sample().hashCode(), sample().hashCode());
    }

    @Test
    void recordsDifferInAnyField() {
        MovieRecord base = sample();

        assertNotEquals(base, new MovieRecord("Земля", "Олександр Довженко", 1930, 75, 7.8, MovieKind.FEATURE));
        assertNotEquals(base, new MovieRecord("Земля", "Олександр Довженко", 1930, 75, 7.9, MovieKind.DOCUMENTARY));
        assertNotEquals(base, new MovieRecord("Земля", "Олександр Довженко", 1931, 75, 7.9, MovieKind.FEATURE));
    }

    // ---------- перетворення на модель ----------

    @Test
    void toMovieKeepsSubtype() {
        MovieRecord documentary = new MovieRecord("Хроніка", "Автор", 2015, 60, 8.0, MovieKind.DOCUMENTARY);

        assertInstanceOf(Documentary.class, documentary.toMovie());
        assertInstanceOf(FeatureFilm.class, sample().toMovie());
    }

    @Test
    void fromMovieAndBackGivesEqualModelObject() {
        Movie original = new Documentary("Хроніка", "Автор", 2015, 60, 8.0);

        assertEquals(original, MovieRecord.from(original).toMovie());
        assertEquals(MovieKind.DOCUMENTARY, MovieRecord.from(original).getKind());
    }

    // ---------- розбір рядка CSV ----------

    @Test
    void headerOrderMatchesFieldPositionsUsedByFromCsvFields() throws DataStorageException {
        assertEquals(List.of("режисер", "тривалість", "вид", "оцінка", "назва", "рік"),
                CsvExporter.header(MovieRecord.class));
    }

    @Test
    void fromCsvFieldsParsesValidRow() throws DataStorageException {
        MovieRecord record = MovieRecord.fromCsvFields(
                fields("Олександр Довженко", "75", "FEATURE", "7.9", "Земля", "1930"));

        assertEquals(sample(), record);
    }

    @Test
    void kindIsCaseInsensitive() throws DataStorageException {
        MovieRecord record = MovieRecord.fromCsvFields(
                fields("Автор", "60", "documentary", "8.0", "Хроніка", "2015"));

        assertEquals(MovieKind.DOCUMENTARY, record.getKind());
    }

    @Test
    void wrongFieldCountIsRejected() {
        DataStorageException error = assertThrows(DataStorageException.class,
                () -> MovieRecord.fromCsvFields(List.of("а", "б")));

        assertTrue(error.getMessage().contains("6 полів"));
    }

    @Test
    void badIntegerKeepsNumberFormatExceptionAsCause() {
        DataStorageException error = assertThrows(DataStorageException.class,
                () -> MovieRecord.fromCsvFields(fields("А", "75", "FEATURE", "7.9", "Б", "19XX")));

        assertInstanceOf(NumberFormatException.class, error.getCause());
        assertTrue(error.getMessage().contains("рік"));
    }

    @Test
    void badDecimalKeepsNumberFormatExceptionAsCause() {
        DataStorageException error = assertThrows(DataStorageException.class,
                () -> MovieRecord.fromCsvFields(fields("А", "75", "FEATURE", "вісім", "Б", "2000")));

        assertInstanceOf(NumberFormatException.class, error.getCause());
    }

    @Test
    void unknownKindKeepsIllegalArgumentExceptionAsCause() {
        DataStorageException error = assertThrows(DataStorageException.class,
                () -> MovieRecord.fromCsvFields(fields("А", "75", "CARTOON", "7.9", "Б", "2000")));

        assertInstanceOf(IllegalArgumentException.class, error.getCause());
        assertTrue(error.getMessage().contains("вид"));
    }

    @Test
    void modelViolationIsWrappedWithOriginalCause() {
        DataStorageException error = assertThrows(DataStorageException.class,
                () -> MovieRecord.fromCsvFields(fields("А", "75", "FEATURE", "7.9", "Б", "0")));

        assertInstanceOf(IllegalArgumentException.class, error.getCause());
    }
}
