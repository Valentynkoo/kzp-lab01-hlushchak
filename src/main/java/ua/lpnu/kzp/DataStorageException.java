package ua.lpnu.kzp;

/**
 * Помилка збереження або відновлення даних (CSV-експорт, імпорт, розбір запису).
 *
 * <p>Перевіряваний виняток: викликальний код мусить явно вирішити, що робити
 * з недоступним файлом чи пошкодженим записом. Причина (наприклад,
 * {@code IOException} або {@code NumberFormatException}) зберігається в ланцюжку
 * {@link #getCause()}, щоб її не втратити під час обгортання.</p>
 */
public class DataStorageException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * Створює виняток із поясненням.
     *
     * @param message опис проблеми для користувача
     */
    public DataStorageException(String message) {
        super(message);
    }

    /**
     * Створює виняток із поясненням і початковою причиною.
     *
     * @param message опис проблеми для користувача
     * @param cause   початкова причина, яку не можна губити
     */
    public DataStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
