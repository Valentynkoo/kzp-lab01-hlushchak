package ua.lpnu.kzp;

import java.util.List;

/**
 * Створює предметний запис зі значень полів одного CSV-запису.
 * Імпортер універсальний, а правила перетворення й перевірки лишаються в предметному класі.
 *
 * @param <T> тип запису
 */
@FunctionalInterface
public interface CsvRecordFactory<T> {

    /**
     * Створює запис.
     *
     * @param fields значення полів у порядку стовпців заголовка
     * @return створений запис
     * @throws DataStorageException якщо поля хибні
     */
    T create(List<String> fields) throws DataStorageException;
}
