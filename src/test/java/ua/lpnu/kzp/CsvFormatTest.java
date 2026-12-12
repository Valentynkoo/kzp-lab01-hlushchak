package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** Перевіряє екранування коми, лапок і переносів рядків. */
class CsvFormatTest {

    @Test
    void plainTextIsNotQuoted() {
        assertEquals("Земля", CsvFormat.escape("Земля"));
    }

    @Test
    void commaForcesQuotes() {
        assertEquals("\"Карти, що говорять\"", CsvFormat.escape("Карти, що говорять"));
    }

    @Test
    void quotesAreDoubledInsideQuotedField() {
        assertEquals("\"Фільм \"\"Лапки\"\"\"", CsvFormat.escape("Фільм \"Лапки\""));
    }

    @Test
    void lineBreaksForceQuotes() {
        assertEquals("\"Перший\nДругий\"", CsvFormat.escape("Перший\nДругий"));
        assertEquals("\"Перший\r\nДругий\"", CsvFormat.escape("Перший\r\nДругий"));
    }

    @Test
    void nullAndEmptyBecomeEmptyField() {
        assertEquals("", CsvFormat.escape(null));
        assertEquals("", CsvFormat.escape(""));
    }

    @Test
    void joinRowEscapesEachFieldSeparately() {
        assertEquals("а,\"б,в\",г", CsvFormat.joinRow(Arrays.asList("а", "б,в", "г")));
    }
}
