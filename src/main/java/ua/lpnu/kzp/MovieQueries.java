package ua.lpnu.kzp;

import java.util.Comparator;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Потокові запити до колекції фільмів (варіант 8, лабораторна робота № 4).
 *
 * <p>Кожен метод відповідає одному запиту й повертає один зрозумілий результат.
 * Вхідний список не змінюється: потік створюється заново для кожного незалежного
 * запиту, а результати збираються в нові колекції. Усі запити працюють зі
 * спільним типом {@link Movie} і не перевіряють конкретний підтип. Форматування
 * тексту винесено в {@link MovieCatalogProcessor}, тому тут немає виводу.</p>
 */
public final class MovieQueries {

    /** Нижня межа оцінки (включно) для запиту {@link #highlyRated(List)}. */
    public static final double HIGH_RATING_THRESHOLD = 8.0;

    /** Типова кількість елементів у запиті {@link #topRated(List, int)}. */
    public static final int TOP_LIMIT = 5;

    /**
     * Складений компаратор: основний критерій — оцінка за спаданням, додатковий —
     * назва за зростанням. {@code reversed()} застосовано лише до оцінки, до
     * {@code thenComparing}; інакше обернувся б і другий критерій. Назви
     * порівнюються через {@code String.compareTo}, тобто незалежно від локалі.
     */
    private static final Comparator<Movie> TOP_ORDER =
            Comparator.comparingDouble(Movie::getRating).reversed()
                    .thenComparing(Movie::getTitle);

    private MovieQueries() {
    }

    /**
     * Запит 1 (filter): фільми з оцінкою не нижче {@value #HIGH_RATING_THRESHOLD}.
     * Умова нестрога, тому фільм із оцінкою рівно 8.0 потрапляє до результату.
     *
     * @param movies фільми для відбору
     * @return незмінний список відібраних фільмів у порядку вхідного списку
     */
    public static List<Movie> highlyRated(List<Movie> movies) {
        return movies.stream()
                .filter(movie -> movie.getRating() >= HIGH_RATING_THRESHOLD)
                .toList();
    }

    /**
     * Запит 2 (map): назви фільмів у порядку вхідного списку. Дублікати
     * зберігаються: {@code distinct} не застосовується, бо кількість назв має
     * збігатися з кількістю фільмів.
     *
     * @param movies фільми
     * @return незмінний список назв
     */
    public static List<String> titles(List<Movie> movies) {
        return movies.stream()
                .map(Movie::getTitle)
                .toList();
    }

    /**
     * Запит 3 (groupingBy): середня оцінка за режисером. Ключ — ім'я режисера
     * ({@code String}), значення — середнє {@code Double}. Карта відсортована за
     * ключем, тому порядок у звіті не залежить від порядку рядків у файлі.
     * Порожній вхід дає порожню карту.
     *
     * @param movies фільми
     * @return карта «режисер → середня оцінка» у порядку зростання імені
     */
    public static Map<String, Double> averageRatingByDirector(List<Movie> movies) {
        return movies.stream()
                .collect(Collectors.groupingBy(
                        Movie::getDirector,
                        TreeMap::new,
                        Collectors.averagingDouble(Movie::getRating)));
    }

    /**
     * Запит 4 (summarizingInt): зведена статистика за тривалістю у хвилинах:
     * кількість, сума, середнє, мінімум і максимум. Для порожнього входу кількість
     * і сума дорівнюють 0, середнє — 0.0, мінімум — {@code Integer.MAX_VALUE},
     * максимум — {@code Integer.MIN_VALUE}; тому перед використанням мінімуму й
     * максимуму перевіряють {@code getCount() > 0}.
     *
     * @param movies фільми
     * @return зведена статистика тривалості
     */
    public static IntSummaryStatistics durationStatistics(List<Movie> movies) {
        return movies.stream()
                .collect(Collectors.summarizingInt(Movie::getMinutes));
    }

    /**
     * Запит 5 (sorted + limit): перші {@code limit} фільмів за оцінкою
     * (спадання), а за рівних оцінок — за назвою (зростання). Порядок операцій:
     * {@code sorted} з компаратором, потім {@code limit}. Якщо оцінка й назва
     * збігаються, лишається порядок вхідного списку, бо {@code sorted} стабільний.
     *
     * @param movies фільми
     * @param limit  скільки фільмів повернути (0 дає порожній список, завеликий
     *               {@code limit} повертає всі фільми)
     * @return новий незмінний список
     * @throws IllegalArgumentException якщо {@code limit} від'ємний
     */
    public static List<Movie> topRated(List<Movie> movies, int limit) {
        if (limit < 0) {
            throw new IllegalArgumentException("N не може бути від'ємним: " + limit);
        }
        return movies.stream()
                .sorted(TOP_ORDER)
                .limit(limit)
                .toList();
    }

    /**
     * Пошук (Optional): перший фільм із точно такою назвою (з урахуванням регістру).
     * Якщо в списку кілька фільмів з однією назвою, повертається перший. Відсутній
     * фільм дає порожній {@code Optional}, а не {@code null}.
     *
     * @param movies фільми
     * @param title  назва для пошуку (не null)
     * @return знайдений фільм або порожній {@code Optional}
     * @throws NullPointerException якщо назва дорівнює null
     */
    public static Optional<Movie> findByTitle(List<Movie> movies, String title) {
        Objects.requireNonNull(title, "Назва для пошуку не може бути null");
        return movies.stream()
                .filter(movie -> movie.getTitle().equals(title))
                .findFirst();
    }
}
