package ua.lpnu.kzp;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Розбирає текст CSV на записи та поля скінченним автоматом за символами.
 *
 * <p>Метод {@code split(",")} тут непридатний: він не розрізняє кому в лапках і
 * не бачить переносу рядка всередині поля. Автомат підтримує лапки, подвоєні
 * лапки, коми та переноси рядків (LF і CRLF) усередині лапок.</p>
 */
public final class CsvParser {

    private CsvParser() {
    }

    /**
     * Розбирає весь текст документа.
     *
     * @param text вміст CSV-файла
     * @return список записів; кожен запис — список значень полів
     * @throws DataStorageException якщо лапка не закрита, стоїть у незаквоченому
     *                              полі або після закритої лапки йде зайвий символ
     */
    public static List<List<String>> parse(String text) throws DataStorageException {
        Objects.requireNonNull(text, "Текст не може бути null");

        List<List<String>> records = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;
        boolean afterClosingQuote = false;

        int length = text.length();
        for (int i = 0; i < length; i++) {
            char current = text.charAt(i);

            if (inQuotes) {
                if (current == '"') {
                    if (i + 1 < length && text.charAt(i + 1) == '"') {
                        field.append('"'); // подвоєна лапка означає одну лапку в значенні
                        i++;
                    } else {
                        inQuotes = false;
                        afterClosingQuote = true;
                    }
                } else {
                    field.append(current); // кома й перенос рядка в лапках — частина значення
                }
                continue;
            }

            if (current == ',') {
                row.add(field.toString());
                field.setLength(0);
                afterClosingQuote = false;
            } else if (current == '\r' || current == '\n') {
                if (current == '\r' && i + 1 < length && text.charAt(i + 1) == '\n') {
                    i++; // CRLF рахуємо за один роздільник
                }
                row.add(field.toString());
                field.setLength(0);
                records.add(row);
                row = new ArrayList<>();
                afterClosingQuote = false;
            } else if (afterClosingQuote) {
                throw new DataStorageException(
                        "Після закритої лапки очікувалась кома або кінець запису (позиція " + i + ")");
            } else if (current == '"') {
                if (field.length() != 0) {
                    throw new DataStorageException(
                            "Лапка всередині незаквоченого поля (позиція " + i + ")");
                }
                inQuotes = true;
            } else {
                field.append(current);
            }
        }

        if (inQuotes) {
            throw new DataStorageException("Незакрита лапка: текст обривається всередині поля");
        }
        // Останній запис без завершального переносу рядка.
        if (field.length() > 0 || !row.isEmpty() || afterClosingQuote) {
            row.add(field.toString());
            records.add(row);
        }
        return records;
    }
}
