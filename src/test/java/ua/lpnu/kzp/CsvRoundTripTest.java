package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Round-trip: запис → файл → читання → порівняння початкових і відновлених записів.
 * Окремо перевіряються спеціальні символи, помилки структури та вміст порожніх файлів.
 */
class CsvRoundTripTest {

    private static final String HEADER = "режисер,тривалість,вид,оцінка,назва,рік\n";

    private static List<MovieRecord> records() {
        // Порядок аргументів конструктора: назва, режисер, рік, тривалість, оцінка, вид.
        return List.of(
                new MovieRecord("Тіні забутих предків", "Сергій Параджанов", 1965, 97, 8.1, MovieKind.FEATURE),
                new MovieRecord("Карти, що говорять", "Автор, Другий", 2015, 60, 8.0, MovieKind.DOCUMENTARY),
                new MovieRecord("Фільм \"Лапки\"", "Автор \"Лапки\"", 2001, 90, 7.5, MovieKind.FEATURE),
                new MovieRecord("Перший\nДругий", "Автор", 1999, 120, 6.5, MovieKind.FEATURE),
                new MovieRecord("Плем'я", "Автор", 2014, 45, 9.0, MovieKind.DOCUMENTARY),
                new MovieRecord("Дуже мала оцінка", "Автор", 1930, 80, 0.1, MovieKind.FEATURE));
    }

    private static Path write(Path dir, String content) throws IOException {
        Path file = dir.resolve("data.csv");
        Files.writeString(file, content, StandardCharsets.UTF_8);
        return file;
    }

    // ---------- успішний round-trip ----------

    @Test
    void roundTripRestoresAllFieldsIncludingSpecialCharacters(@TempDir Path dir)
            throws DataStorageException {
        Repository<MovieRecord> repository = new Repository<>();
        repository.addAll(records());
        Path file = dir.resolve("movies.csv");

        CsvExporter.write(file, MovieRecord.class, repository.all());
        List<MovieRecord> restored = CsvImporter.read(file, MovieRecord.class, MovieRecord::fromCsvFields);

        assertEquals(repository.all(), restored);
    }

    @Test
    void multilineFieldMakesPhysicalLinesMoreThanRecords(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("movies.csv");

        CsvExporter.write(file, MovieRecord.class, records());

        long physicalLines = Files.readString(file, StandardCharsets.UTF_8).lines().count();
        // Заголовок + 6 записів = 7, але один запис займає два рядки файла.
        assertEquals(8L, physicalLines);
        assertEquals(6, CsvImporter.read(file, MovieRecord.class, MovieRecord::fromCsvFields).size());
    }

    @Test
    void restoredRecordsGiveEqualModelObjects(@TempDir Path dir) throws DataStorageException {
        List<Movie> original = new ArrayList<>();
        for (MovieRecord record : records()) {
            original.add(record.toMovie());
        }
        Path file = dir.resolve("movies.csv");

        List<MovieRecord> exported = new ArrayList<>();
        for (Movie movie : original) {
            exported.add(MovieRecord.from(movie));
        }
        CsvExporter.write(file, MovieRecord.class, exported);
        List<Movie> restored = new ArrayList<>();
        for (MovieRecord record : CsvImporter.read(file, MovieRecord.class, MovieRecord::fromCsvFields)) {
            restored.add(record.toMovie());
        }

        assertEquals(original, restored);
    }

    @Test
    void emptyRepositoryRoundTripsAsHeaderOnlyFile(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("movies.csv");

        CsvExporter.write(file, MovieRecord.class, List.of());

        assertEquals(HEADER, Files.readString(file, StandardCharsets.UTF_8));
        assertTrue(CsvImporter.read(file, MovieRecord.class, MovieRecord::fromCsvFields).isEmpty());
    }

    @Test
    void windowsLineSeparatorsAreAccepted(@TempDir Path dir) throws Exception {
        Path file = write(dir, HEADER.replace("\n", "\r\n")
                + "Автор,90,FEATURE,7.5,Фільм,2001\r\n");

        assertEquals(1, CsvImporter.read(file, MovieRecord.class, MovieRecord::fromCsvFields).size());
    }

    @Test
    void utf8ByteOrderMarkIsIgnored(@TempDir Path dir) throws Exception {
        Path file = write(dir, "\uFEFF" + HEADER + "Автор,90,FEATURE,7.5,Фільм,2001\n");

        assertEquals(1, CsvImporter.read(file, MovieRecord.class, MovieRecord::fromCsvFields).size());
    }

    // ---------- помилки ----------

    @Test
    void zeroByteFileIsRejectedBecauseItHasNoHeader(@TempDir Path dir) throws Exception {
        Path file = write(dir, "");

        DataStorageException error = assertThrows(DataStorageException.class,
                () -> CsvImporter.read(file, MovieRecord.class, MovieRecord::fromCsvFields));

        assertTrue(error.getMessage().contains("порожній"));
    }

    @Test
    void headerMismatchIsRejected(@TempDir Path dir) throws Exception {
        Path file = write(dir, "а,б,в\n1,2,3\n");

        DataStorageException error = assertThrows(DataStorageException.class,
                () -> CsvImporter.read(file, MovieRecord.class, MovieRecord::fromCsvFields));

        assertTrue(error.getMessage().contains("Заголовок"));
    }

    @Test
    void wrongFieldCountReportsRecordNumber(@TempDir Path dir) throws Exception {
        Path file = write(dir, HEADER
                + "Автор,90,FEATURE,7.5,Фільм,2001\n"
                + "Автор,90,FEATURE\n");

        DataStorageException error = assertThrows(DataStorageException.class,
                () -> CsvImporter.read(file, MovieRecord.class, MovieRecord::fromCsvFields));

        assertTrue(error.getMessage().contains("Запис №2"));
    }

    @Test
    void badNumberReportsRecordNumberAndKeepsFullCauseChain(@TempDir Path dir) throws Exception {
        Path file = write(dir, HEADER + "Автор,дев'яносто,FEATURE,7.5,Фільм,2001\n");

        DataStorageException error = assertThrows(DataStorageException.class,
                () -> CsvImporter.read(file, MovieRecord.class, MovieRecord::fromCsvFields));

        assertTrue(error.getMessage().startsWith("Запис №1"));
        assertInstanceOf(DataStorageException.class, error.getCause());
        assertInstanceOf(NumberFormatException.class, error.getCause().getCause());
    }

    @Test
    void unknownKindIsRejectedWithRecordNumber(@TempDir Path dir) throws Exception {
        Path file = write(dir, HEADER + "Автор,90,CARTOON,7.5,Фільм,2001\n");

        DataStorageException error = assertThrows(DataStorageException.class,
                () -> CsvImporter.read(file, MovieRecord.class, MovieRecord::fromCsvFields));

        assertTrue(error.getMessage().contains("Запис №1"));
    }

    @Test
    void brokenQuotingIsRejected(@TempDir Path dir) throws Exception {
        Path file = write(dir, HEADER + "Автор,90,FEATURE,7.5,\"Не закрито,2001\n");

        assertThrows(DataStorageException.class,
                () -> CsvImporter.read(file, MovieRecord.class, MovieRecord::fromCsvFields));
    }

    @Test
    void missingFileKeepsNoSuchFileExceptionAsCause(@TempDir Path dir) {
        Path missing = dir.resolve("missing.csv");

        DataStorageException error = assertThrows(DataStorageException.class,
                () -> CsvImporter.read(missing, MovieRecord.class, MovieRecord::fromCsvFields));

        assertInstanceOf(NoSuchFileException.class, error.getCause());
    }

    @Test
    void invalidUtf8BytesAreRejectedWithIoCause(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("broken.csv");
        Files.write(file, new byte[] {(byte) 0xC3, 0x28});

        DataStorageException error = assertThrows(DataStorageException.class,
                () -> CsvImporter.read(file, MovieRecord.class, MovieRecord::fromCsvFields));

        assertInstanceOf(IOException.class, error.getCause());
    }
}
