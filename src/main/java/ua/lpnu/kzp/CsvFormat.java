package ua.lpnu.kzp;

import java.util.List;
import java.util.stream.Collectors;

/** Правила запису CSV (RFC 4180 у спрощеному вигляді): коми, лапки та переноси рядків. */
public final class CsvFormat {

    /** Роздільник записів у створюваних файлах: однаковий на Windows, macOS і Ubuntu. */
    public static final String LINE_SEPARATOR = "\n";

    private CsvFormat() {
    }

    /**
     * Екранує значення для запису в одне CSV-поле.
     * Поле, що містить кому, лапку або перенос рядка, береться в лапки, а кожна
     * лапка всередині подвоюється. {@code null} записується як порожнє поле.
     *
     * @param value значення поля
     * @return безпечне для CSV подання
     */
    public static String escape(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.indexOf(',') >= 0 || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0;
        if (!needsQuotes) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    /**
     * Формує один запис CSV без завершального роздільника.
     *
     * @param fields значення полів
     * @return запис, у якому кожне поле екрановано
     */
    public static String joinRow(List<String> fields) {
        return fields.stream().map(CsvFormat::escape).collect(Collectors.joining(","));
    }
}
