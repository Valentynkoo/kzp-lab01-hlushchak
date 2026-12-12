package ua.lpnu.kzp;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Універсальний CSV-експортер на рефлексії.
 *
 * <p>Експортер не містить умов за назвою класу чи підтипом: він бере поля, позначені
 * {@link CsvColumn}, зі самого класу та його предків і сортує їх за Java-іменем.
 * Порядок стовпців у файлі визначається саме цим сортуванням, а не порядком, у
 * якому JVM повертає поля, бо цей порядок не гарантований.</p>
 */
public final class CsvExporter {

    private CsvExporter() {
    }

    /**
     * Повертає поля з {@link CsvColumn} у детермінованому порядку (за Java-іменем).
     *
     * @param type тип запису
     * @param <T>  тип запису
     * @return список полів зі знятою рефлексивною перепоною доступу
     * @throws DataStorageException якщо немає позначених полів, поле недоступне
     *                              або назви стовпців повторюються
     */
    public static <T> List<Field> annotatedFields(Class<T> type) throws DataStorageException {
        Objects.requireNonNull(type, "Тип не може бути null");

        List<Field> fields = new ArrayList<>();
        // Приватні поля предків не повертає getDeclaredFields() підкласу, тому обходимо ієрархію.
        for (Class<?> current = type; current != null && current != Object.class;
                current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                if (field.isAnnotationPresent(CsvColumn.class)) {
                    fields.add(field);
                }
            }
        }
        if (fields.isEmpty()) {
            throw new DataStorageException(
                    "Клас " + type.getSimpleName() + " не має полів, позначених @CsvColumn");
        }
        fields.sort(Comparator.comparing(Field::getName));

        Set<String> titles = new HashSet<>();
        for (Field field : fields) {
            String title = field.getAnnotation(CsvColumn.class).value();
            if (title.isBlank()) {
                throw new DataStorageException(
                        "Порожня назва стовпця для поля " + field.getName());
            }
            if (!titles.add(title)) {
                throw new DataStorageException("Назва стовпця повторюється: " + title);
            }
            if (!field.trySetAccessible()) {
                throw new DataStorageException(
                        "Немає доступу до поля " + field.getName() + " класу " + type.getSimpleName());
            }
        }
        return fields;
    }

    /**
     * Повертає назви стовпців у порядку експорту.
     *
     * @param type тип запису
     * @param <T>  тип запису
     * @return назви стовпців
     * @throws DataStorageException якщо поля не вдалося визначити
     */
    public static <T> List<String> header(Class<T> type) throws DataStorageException {
        List<String> titles = new ArrayList<>();
        for (Field field : annotatedFields(type)) {
            titles.add(field.getAnnotation(CsvColumn.class).value());
        }
        return titles;
    }

    /**
     * Формує CSV-текст: заголовок і по одному запису на кожен елемент.
     * Вхідні записи не змінюються. Для порожнього списку повертається лише заголовок.
     *
     * @param type    тип запису
     * @param records записи для експорту
     * @param <T>     тип запису
     * @return текст CSV із завершальним роздільником після кожного запису
     * @throws DataStorageException якщо значення поля не вдалося прочитати
     */
    public static <T> String toCsv(Class<T> type, List<? extends T> records)
            throws DataStorageException {
        List<Field> fields = annotatedFields(type);

        StringBuilder csv = new StringBuilder();
        csv.append(CsvFormat.joinRow(header(type))).append(CsvFormat.LINE_SEPARATOR);
        for (T record : records) {
            List<String> cells = new ArrayList<>();
            for (Field field : fields) {
                cells.add(cell(field, record));
            }
            csv.append(CsvFormat.joinRow(cells)).append(CsvFormat.LINE_SEPARATOR);
        }
        return csv.toString();
    }

    /**
     * Записує CSV у файл у кодуванні UTF-8 (старий вміст файла замінюється).
     *
     * @param path    шлях до файла; відсутні каталоги створюються
     * @param type    тип запису
     * @param records записи для експорту
     * @param <T>     тип запису
     * @throws DataStorageException якщо файл не вдалося записати або значення прочитати
     */
    public static <T> void write(Path path, Class<T> type, List<? extends T> records)
            throws DataStorageException {
        String csv = toCsv(type, records);
        try {
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(path, csv, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE);
        } catch (IOException exception) {
            throw new DataStorageException("Не вдалося записати CSV у " + path, exception);
        }
    }

    private static String cell(Field field, Object record) throws DataStorageException {
        try {
            Object value = field.get(record);
            if (value == null) {
                return "";
            }
            if (value instanceof Enum<?> constant) {
                return constant.name(); // не залежить від можливого перевизначення toString
            }
            return String.valueOf(value); // для double дає крапку незалежно від локалі
        } catch (IllegalAccessException exception) {
            throw new DataStorageException("Не вдалося прочитати поле " + field.getName(), exception);
        }
    }
}
