package ua.lpnu.kzp;

import java.nio.file.Path;
import java.util.Objects;

/**
 * Розібрані параметри командного рядка.
 *
 * @param help    чи потрібно показати довідку
 * @param version чи потрібно показати версію
 * @param input   шлях до вхідного CSV
 * @param output  шлях до файла звіту
 * @param export  шлях для CSV-експорту записів або {@code null}, якщо експорт не потрібен
 */
public record CliOptions(boolean help, boolean version, Path input, Path output, Path export) {

    /** Забороняє порожні шляхи входу й виходу. */
    public CliOptions {
        Objects.requireNonNull(input, "Шлях входу не може бути null");
        Objects.requireNonNull(output, "Шлях виходу не може бути null");
    }

    /**
     * Створює параметри без експорту (сумісно з лабораторними № 2–4).
     *
     * @param help    чи потрібно показати довідку
     * @param version чи потрібно показати версію
     * @param input   шлях до вхідного CSV
     * @param output  шлях до файла звіту
     */
    public CliOptions(boolean help, boolean version, Path input, Path output) {
        this(help, version, input, output, null);
    }
}
