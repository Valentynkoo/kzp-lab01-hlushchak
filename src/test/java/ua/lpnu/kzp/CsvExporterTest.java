package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Перевіряє, що експортер універсальний: працює з будь-яким класом, позначеним
 * анотацією, а не лише з предметним записом. Тестові класи оголошено нижче.
 */
class CsvExporterTest {

    enum Kind { A, B }

    static class Base {
        @CsvColumn("ідентифікатор")
        private final int id;

        Base(int id) {
            this.id = id;
        }
    }

    static final class Sample extends Base {
        @CsvColumn("назва")
        private final String title;

        @CsvColumn("вага")
        private final double weight;

        @CsvColumn("тип")
        private final Kind kind;

        private final String hidden = "не експортується";

        Sample(int id, String title, double weight, Kind kind) {
            super(id);
            this.title = title;
            this.weight = weight;
            this.kind = kind;
        }
    }

    static final class Plain {
        private int value;
    }

    static final class Duplicates {
        @CsvColumn("а")
        private int first;

        @CsvColumn("а")
        private int second;
    }

    static final class BlankTitle {
        @CsvColumn("  ")
        private int first;
    }

    @Test
    void columnsAreSortedByJavaFieldNameIncludingInheritedAndSkippingUnannotated()
            throws DataStorageException {
        // Імена полів: id (предок), kind, title, weight; hidden без анотації не береться.
        assertEquals(List.of("ідентифікатор", "тип", "назва", "вага"),
                CsvExporter.header(Sample.class));
    }

    @Test
    void valuesAreWrittenInHeaderOrderWithEscaping() throws DataStorageException {
        String csv = CsvExporter.toCsv(Sample.class,
                List.of(new Sample(7, "Яблуко, червоне", 2.5, Kind.B)));

        assertEquals("ідентифікатор,тип,назва,вага\n7,B,\"Яблуко, червоне\",2.5\n", csv);
    }

    @Test
    void nullFieldBecomesEmptyCell() throws DataStorageException {
        String csv = CsvExporter.toCsv(Sample.class, List.of(new Sample(1, null, 1.0, Kind.A)));

        assertEquals("ідентифікатор,тип,назва,вага\n1,A,,1.0\n", csv);
    }

    @Test
    void emptyListGivesHeaderOnly() throws DataStorageException {
        assertEquals("ідентифікатор,тип,назва,вага\n", CsvExporter.toCsv(Sample.class, List.of()));
    }

    @Test
    void outputUsesOnlyLfAsLineSeparator() throws DataStorageException {
        String csv = CsvExporter.toCsv(Sample.class,
                List.of(new Sample(1, "а", 1.0, Kind.A), new Sample(2, "б", 2.0, Kind.B)));

        assertFalse(csv.contains("\r"));
    }

    @Test
    void sameExporterWorksForAnotherClass() throws DataStorageException {
        MovieRecord record = new MovieRecord("Земля", "Олександр Довженко", 1930, 75, 7.9,
                MovieKind.FEATURE);

        assertEquals("режисер,тривалість,вид,оцінка,назва,рік\n"
                + "Олександр Довженко,75,FEATURE,7.9,Земля,1930\n",
                CsvExporter.toCsv(MovieRecord.class, List.of(record)));
    }

    @Test
    void classWithoutAnnotatedFieldsIsRejected() {
        assertThrows(DataStorageException.class, () -> CsvExporter.header(Plain.class));
    }

    @Test
    void duplicateColumnTitlesAreRejected() {
        DataStorageException error = assertThrows(DataStorageException.class,
                () -> CsvExporter.header(Duplicates.class));

        assertTrue(error.getMessage().contains("повторюється"));
    }

    @Test
    void blankColumnTitleIsRejected() {
        assertThrows(DataStorageException.class, () -> CsvExporter.header(BlankTitle.class));
    }

    @Test
    void exporterDoesNotModifyInputRecords() throws DataStorageException {
        List<Sample> records = new ArrayList<>(List.of(
                new Sample(2, "б", 2.0, Kind.B), new Sample(1, "а", 1.0, Kind.A)));
        List<Sample> snapshot = List.copyOf(records);

        CsvExporter.toCsv(Sample.class, records);

        // Склад і порядок не змінились, хоча стовпці впорядковуються за іменами.
        assertEquals(snapshot, records);
    }

    @Test
    void writeCreatesDirectoriesAndUsesUtf8(@TempDir Path dir) throws Exception {
        Path target = dir.resolve("subdir").resolve("data.csv");
        List<Sample> records = List.of(new Sample(1, "Земля", 1.5, Kind.A));

        CsvExporter.write(target, Sample.class, records);

        String content = new String(Files.readAllBytes(target), StandardCharsets.UTF_8);
        assertEquals(CsvExporter.toCsv(Sample.class, records), content);
    }

    @Test
    void writeReplacesPreviousContent(@TempDir Path dir) throws Exception {
        Path target = dir.resolve("data.csv");
        CsvExporter.write(target, Sample.class, List.of(
                new Sample(1, "а", 1.0, Kind.A), new Sample(2, "б", 2.0, Kind.B)));

        CsvExporter.write(target, Sample.class, List.of(new Sample(3, "в", 3.0, Kind.A)));

        assertEquals("ідентифікатор,тип,назва,вага\n3,A,в,3.0\n",
                Files.readString(target, StandardCharsets.UTF_8));
    }

    @Test
    void writeFailureKeepsOriginalIoExceptionAsCause(@TempDir Path dir) throws IOException {
        Path blocker = dir.resolve("blocker");
        Files.writeString(blocker, "x", StandardCharsets.UTF_8);
        Path target = blocker.resolve("data.csv"); // звичайний файл не може бути каталогом

        DataStorageException error = assertThrows(DataStorageException.class,
                () -> CsvExporter.write(target, Sample.class, List.of()));

        assertInstanceOf(IOException.class, error.getCause());
    }
}
