package ua.lpnu.kzp;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Плоский запис фільму для CSV-обміну (варіант 8).
 *
 * <p>Клас відповідає лише за власну перевірку та розбір рядка CSV, а читання файла,
 * екранування й розбір лапок виконують універсальні {@link CsvExporter} і
 * {@link CsvImporter}. Модель {@link Movie} лишається без змін: запис перетворюється
 * на неї й назад методами {@link #toMovie()} та {@link #from(Movie)}.</p>
 *
 * <p>Порядок стовпців у файлі — за Java-іменами полів: {@code director},
 * {@code durationMinutes}, {@code kind}, {@code rating}, {@code title}, {@code year}.
 * Стовпець «вид» додано до п'яти стовпців варіанта, інакше після відновлення втрачався б
 * підтип ({@code FeatureFilm} чи {@code Documentary}).</p>
 */
public final class MovieRecord {

    @CsvColumn("назва")
    private final String title;

    @CsvColumn("режисер")
    private final String director;

    @CsvColumn("рік")
    private final int year;

    @CsvColumn("тривалість")
    private final int durationMinutes;

    @CsvColumn("оцінка")
    private final double rating;

    @CsvColumn("вид")
    private final MovieKind kind;

    /**
     * Створює коректний запис. Правила перевірки взято з моделі {@link Movie},
     * щоб вони не дублювалися.
     *
     * @param title           назва
     * @param director        режисер
     * @param year            рік випуску
     * @param durationMinutes тривалість у хвилинах
     * @param rating          оцінка
     * @param kind            вид фільму
     * @throws NullPointerException     якщо назва, режисер чи вид дорівнюють null
     * @throws IllegalArgumentException якщо значення недопустимі
     */
    public MovieRecord(String title, String director, int year, int durationMinutes,
            double rating, MovieKind kind) {
        Objects.requireNonNull(kind, "Вид не може бути null");
        // Створення моделі виконує всі перевірки й кидає виняток для хибних значень.
        kind.create(title, director, year, durationMinutes, rating);
        this.title = title;
        this.director = director;
        this.year = year;
        this.durationMinutes = durationMinutes;
        this.rating = rating;
        this.kind = kind;
    }

    /**
     * Створює запис із моделі.
     *
     * @param movie фільм
     * @return плоский запис
     */
    public static MovieRecord from(Movie movie) {
        return new MovieRecord(movie.getTitle(), movie.getDirector(), movie.getYear(),
                movie.getMinutes(), movie.getRating(), movie.getKind());
    }

    /**
     * Створює запис зі значень полів одного CSV-запису. Поля йдуть у порядку
     * стовпців експорту (див. опис класу).
     *
     * @param fields шість значень полів
     * @return створений запис
     * @throws DataStorageException якщо кількість полів, число чи вид хибні
     *                              або значення порушують правила моделі
     */
    public static MovieRecord fromCsvFields(List<String> fields) throws DataStorageException {
        if (fields.size() != 6) {
            throw new DataStorageException("очікується 6 полів, отримано " + fields.size());
        }
        String director = fields.get(0);
        int durationMinutes = parseInt(fields.get(1), "тривалість");
        MovieKind kind = parseKind(fields.get(2));
        double rating = parseDouble(fields.get(3), "оцінка");
        String title = fields.get(4);
        int year = parseInt(fields.get(5), "рік");
        try {
            return new MovieRecord(title, director, year, durationMinutes, rating, kind);
        } catch (IllegalArgumentException exception) {
            throw new DataStorageException(
                    "значення порушують правила запису: " + exception.getMessage(), exception);
        }
    }

    private static int parseInt(String text, String column) throws DataStorageException {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException exception) {
            throw new DataStorageException(
                    "поле «" + column + "»: хибне ціле число «" + text + "»", exception);
        }
    }

    private static double parseDouble(String text, String column) throws DataStorageException {
        try {
            return Double.parseDouble(text.trim());
        } catch (NumberFormatException exception) {
            throw new DataStorageException(
                    "поле «" + column + "»: хибне число «" + text + "»", exception);
        }
    }

    private static MovieKind parseKind(String text) throws DataStorageException {
        try {
            return MovieKind.fromCode(text.trim());
        } catch (IllegalArgumentException exception) {
            throw new DataStorageException("поле «вид»: " + exception.getMessage(), exception);
        }
    }

    /**
     * Перетворює запис на модель потрібного підтипу.
     *
     * @return фільм
     */
    public Movie toMovie() {
        return kind.create(title, director, year, durationMinutes, rating);
    }

    /** Повертає назву. */
    public String getTitle() {
        return title;
    }

    /** Повертає режисера. */
    public String getDirector() {
        return director;
    }

    /** Повертає рік випуску. */
    public int getYear() {
        return year;
    }

    /** Повертає тривалість у хвилинах. */
    public int getDurationMinutes() {
        return durationMinutes;
    }

    /** Повертає оцінку. */
    public double getRating() {
        return rating;
    }

    /** Повертає вид фільму. */
    public MovieKind getKind() {
        return kind;
    }

    /** Порівнює записи за всіма полями: так перевіряється точність round-trip. */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof MovieRecord that)) {
            return false;
        }
        return year == that.year && durationMinutes == that.durationMinutes
                && Double.compare(rating, that.rating) == 0
                && kind == that.kind && title.equals(that.title) && director.equals(that.director);
    }

    @Override
    public int hashCode() {
        return Objects.hash(title, director, year, durationMinutes, rating, kind);
    }

    @Override
    public String toString() {
        return String.format(Locale.ROOT, "%s (%s, %d): %d хв, оцінка %.2f, %s",
                title, director, year, durationMinutes, rating, kind);
    }
}
