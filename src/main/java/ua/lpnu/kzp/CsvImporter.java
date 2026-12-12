package ua.lpnu.kzp;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Універсальний імпортер CSV: читає файл, перевіряє заголовок, розбирає записи
 * та передає значення полів предметній фабриці.
 *
 * <p>Контракт порожніх даних: файл без жодного рядка (немає навіть заголовка) —
 * помилка, бо це ознака пошкодженого файла; файл лише із заголовком — коректний
 * порожній набір, який повертає порожній список.</p>
 */
public final class CsvImporter {

    private static final String BOM = "\uFEFF";

    private CsvImporter() {
    }

    /**
     * Читає записи з файла в кодуванні UTF-8.
     *
     * @param path    шлях до CSV-файла
     * @param type    тип запису, за яким перевіряється заголовок
     * @param factory предметна фабрика запису
     * @param <T>     тип запису
     * @return записи у порядку файла
     * @throws DataStorageException якщо файл недоступний, заголовок чи запис хибні
     */
    public static <T> List<T> read(Path path, Class<T> type, CsvRecordFactory<? extends T> factory)
            throws DataStorageException {
        String text;
        try {
            text = Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new DataStorageException("Не вдалося прочитати CSV з " + path, exception);
        }
        return parse(text, type, factory);
    }

    /**
     * Розбирає готовий CSV-текст.
     *
     * @param text    вміст CSV
     * @param type    тип запису, за яким перевіряється заголовок
     * @param factory предметна фабрика запису
     * @param <T>     тип запису
     * @return записи у порядку документа
     * @throws DataStorageException якщо структура, заголовок чи запис хибні
     */
    public static <T> List<T> parse(String text, Class<T> type, CsvRecordFactory<? extends T> factory)
            throws DataStorageException {
        Objects.requireNonNull(factory, "Фабрика не може бути null");
        String content = text.startsWith(BOM) ? text.substring(BOM.length()) : text;

        List<List<String>> rows = CsvParser.parse(content);
        if (rows.isEmpty()) {
            throw new DataStorageException("CSV порожній: немає рядка заголовка");
        }

        List<String> expectedHeader = CsvExporter.header(type);
        if (!rows.get(0).equals(expectedHeader)) {
            throw new DataStorageException("Заголовок CSV не збігається: очікувалось "
                    + expectedHeader + ", знайдено " + rows.get(0));
        }

        List<T> records = new ArrayList<>();
        for (int index = 1; index < rows.size(); index++) {
            List<String> fields = rows.get(index);
            if (fields.size() != expectedHeader.size()) {
                throw new DataStorageException("Запис №" + index + ": очікується "
                        + expectedHeader.size() + " полів, отримано " + fields.size());
            }
            try {
                records.add(factory.create(fields));
            } catch (DataStorageException exception) {
                // Додаємо номер запису й зберігаємо початкову причину в ланцюжку.
                throw new DataStorageException(
                        "Запис №" + index + ": " + exception.getMessage(), exception);
            }
        }
        return records;
    }
}
