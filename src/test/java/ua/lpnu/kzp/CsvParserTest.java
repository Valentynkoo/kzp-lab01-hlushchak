package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Перевіряє автомат розбору CSV: лапки, коми, переноси рядків і хибна структура. */
class CsvParserTest {

    @Test
    void simpleRecordsAreSplitByCommaAndNewline() throws DataStorageException {
        List<List<String>> rows = CsvParser.parse("а,б\nв,г\n");

        assertEquals(List.of(List.of("а", "б"), List.of("в", "г")), rows);
    }

    @Test
    void commaInsideQuotesBelongsToValue() throws DataStorageException {
        assertEquals(List.of(List.of("Карти, що говорять", "1")),
                CsvParser.parse("\"Карти, що говорять\",1\n"));
    }

    @Test
    void doubledQuotesBecomeSingleQuote() throws DataStorageException {
        assertEquals(List.of(List.of("Фільм \"Лапки\"")),
                CsvParser.parse("\"Фільм \"\"Лапки\"\"\"\n"));
    }

    @Test
    void newlineInsideQuotesStaysInsideOneRecord() throws DataStorageException {
        List<List<String>> rows = CsvParser.parse("\"Перший\nДругий\",1\nтекст,2\n");

        assertEquals(2, rows.size());
        assertEquals("Перший\nДругий", rows.get(0).get(0));
    }

    @Test
    void crlfAndLfAreBothRecordSeparators() throws DataStorageException {
        assertEquals(List.of(List.of("а"), List.of("б"), List.of("в")),
                CsvParser.parse("а\r\nб\nв\r\n"));
    }

    @Test
    void lastRecordWithoutTrailingNewlineIsKept() throws DataStorageException {
        assertEquals(List.of(List.of("а", "б")), CsvParser.parse("а,б"));
    }

    @Test
    void trailingNewlineDoesNotCreateExtraRecord() throws DataStorageException {
        assertEquals(1, CsvParser.parse("а,б\n").size());
    }

    @Test
    void emptyFieldsArePreserved() throws DataStorageException {
        assertEquals(List.of(List.of("", "б", "")), CsvParser.parse(",б,\n"));
    }

    @Test
    void emptyTextGivesNoRecords() throws DataStorageException {
        assertTrue(CsvParser.parse("").isEmpty());
    }

    @Test
    void unterminatedQuoteIsRejected() {
        assertThrows(DataStorageException.class, () -> CsvParser.parse("\"не закрито,1\n"));
    }

    @Test
    void quoteInsideUnquotedFieldIsRejected() {
        assertThrows(DataStorageException.class, () -> CsvParser.parse("аб\"в,1\n"));
    }

    @Test
    void textAfterClosingQuoteIsRejected() {
        assertThrows(DataStorageException.class, () -> CsvParser.parse("\"аб\"в,1\n"));
    }
}
