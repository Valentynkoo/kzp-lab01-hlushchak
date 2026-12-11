package ua.lpnu.kzp;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Обробляє записи каталогу фільмів (варіант 8).
 *
 * <p>Розбір і перевірку одного рядка виконує {@link Movie#fromCsv(String)},
 * а цей клас збирає список об'єктів, обчислює показники та формує звіт.
 * Хибний рядок не змінює показники, а лише додає повідомлення до списку
 * помилок.</p>
 */
public final class MovieCatalogProcessor {

    /** Роздільник рядків поточної ОС, той самий, що дає {@code %n}. */
    private static final String LINE = String.format("%n");

    private MovieCatalogProcessor() {
    }

    /**
     * Обробляє всі рядки файла й обчислює чотири показники варіанта.
     *
     * <p>Кожен рядок перетворюється на об'єкт {@link Movie} через
     * {@link Movie#fromCsv(String)}. Хибний рядок додає повідомлення з
     * номером рядка до списку помилок і не потрапляє в обчислення.</p>
     *
     * @param lines рядки вхідного файла
     * @return агрегований результат разом зі списком помилок
     */
    public static ProcessingResult processLines(List<String> lines) {
        List<Movie> movies = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        for (int index = 0; index < lines.size(); index++) {
            try {
                movies.add(Movie.fromCsv(lines.get(index)));
            } catch (IllegalArgumentException exception) {
                errors.add("Рядок %d: %s".formatted(index + 1, exception.getMessage()));
            }
        }
        return summarize(movies, errors);
    }

    /**
     * Обчислює показники потоковими запитами замість ручних циклів.
     *
     * <p>Лабораторна № 4: цикл із накопиченням суми та пошуком крайніх значень
     * замінено на {@code average}, {@code max} і {@code min}. Збережено правило
     * «за рівних значень лишається перший запис»: {@code Stream.max} і
     * {@code Stream.min} за рівних елементів повертають перший. Порожній набір
     * дає середнє 0.0 через {@code orElse}.</p>
     */
    private static ProcessingResult summarize(List<Movie> movies, List<String> errors) {
        double averageRating = movies.stream()
                .mapToDouble(Movie::getRating)
                .average()
                .orElse(0.0);
        Optional<Movie> longest = movies.stream()
                .max(Comparator.comparingInt(Movie::getMinutes));
        Optional<Movie> oldest = movies.stream()
                .min(Comparator.comparingInt(Movie::getYear));

        return new ProcessingResult(
                movies.size(),
                averageRating,
                longest.map(Movie::getTitle).orElse(null),
                longest.map(Movie::getMinutes).orElse(0),
                oldest.map(Movie::getTitle).orElse(null),
                oldest.map(Movie::getYear).orElse(0),
                errors,
                movies);
    }

    /**
     * Знаходить фільм із найбільшим рекомендаційним балом.
     *
     * <p>Метод працює зі спільним типом {@link Movie} і викликає
     * {@link Movie#recommendationScore()}: формулу вибирає фактичний підтип.
     * За рівних балів лишається перший фільм зі списку.</p>
     *
     * @param movies фільми для порівняння
     * @return найкращий фільм або порожній {@code Optional}, якщо список порожній
     */
    public static Optional<Movie> bestRecommended(List<Movie> movies) {
        return movies.stream()
                .max(Comparator.comparingDouble(Movie::recommendationScore));
    }

    /**
     * Рахує фільми за видом; усі види присутні в результаті, навіть із нулем.
     *
     * @param movies фільми для підрахунку
     * @return кількість фільмів за видом у порядку оголошення enum
     */
    public static Map<MovieKind, Integer> countByKind(List<Movie> movies) {
        Map<MovieKind, Long> grouped = movies.stream()
                .collect(Collectors.groupingBy(Movie::getKind, Collectors.counting()));
        // Усі види присутні в результаті: відсутній вид отримує 0.
        return Arrays.stream(MovieKind.values())
                .collect(Collectors.toMap(
                        Function.identity(),
                        kind -> grouped.getOrDefault(kind, 0L).intValue(),
                        (first, second) -> first,
                        () -> new EnumMap<>(MovieKind.class)));
    }

    /**
     * Формує додатковий блок «Рекомендації». Основний звіт
     * {@link #formatReport(ProcessingResult)} не змінюється, а цей блок
     * дописується після нього.
     *
     * @param result результат {@link #processLines(List)}
     * @return текст блоку, що починається з порожнього рядка
     */
    public static String formatRecommendations(ProcessingResult result) {
        StringBuilder block = new StringBuilder();
        block.append(String.format(Locale.ROOT, "%nРекомендації%n"));

        Optional<Movie> best = bestRecommended(result.movies());
        if (best.isEmpty()) {
            block.append(String.format(Locale.ROOT,
                    "Найкращий за рекомендаційним балом: немає коректних даних%n"));
        } else {
            block.append(String.format(Locale.ROOT,
                    "Найкращий за рекомендаційним балом: %s (%.2f)%n",
                    best.get().getTitle(), best.get().recommendationScore()));
        }

        String kinds = countByKind(result.movies()).entrySet().stream()
                .map(entry -> entry.getKey().label() + ": " + entry.getValue())
                .collect(Collectors.joining(", "));
        block.append(String.format(Locale.ROOT, "Фільмів за видом: %s%n", kinds));
        // HashSet скористається узгодженими equals і hashCode: дублікати не рахуються.
        block.append(String.format(Locale.ROOT, "Унікальних фільмів: %d%n",
                new HashSet<>(result.movies()).size()));
        return block.toString();
    }

    /**
     * Формує текст звіту. Той самий текст виводять і в консоль, і у файл,
     * тому логіка форматування не дублюється.
     *
     * @param result результат {@link #processLines(List)}
     * @return форматований звіт
     */
    public static String formatReport(ProcessingResult result) {
        StringBuilder report = new StringBuilder();

        report.append(String.format(Locale.ROOT, "%-28s %10s%n", "Показник", "Значення"));
        report.append(String.format(Locale.ROOT, "%-28s %10d%n",
                "Коректних записів", result.validCount()));
        report.append(String.format(Locale.ROOT, "%-28s %10.2f%n",
                "Середній рейтинг", result.averageRating()));

        if (result.validCount() == 0) {
            report.append(String.format(Locale.ROOT,
                    "Найдовший фільм: немає коректних даних%n"));
            report.append(String.format(Locale.ROOT,
                    "Найстаріший фільм: немає коректних даних%n"));
        } else {
            report.append(String.format(Locale.ROOT, "Найдовший фільм: %s (%d хв)%n",
                    result.longestFilmTitle(), result.longestFilmMinutes()));
            report.append(String.format(Locale.ROOT, "Найстаріший фільм: %s (%d рік)%n",
                    result.oldestFilmTitle(), result.oldestYear()));
        }

        report.append(String.format(Locale.ROOT, "%nПомилок: %d%n", result.errors().size()));
        for (String error : result.errors()) {
            report.append(String.format(Locale.ROOT, "%s%n", error));
        }

        return report.toString();
    }

    /**
     * Формує блок «Потокові запити» з результатами п'яти запитів
     * {@link MovieQueries}. Основний звіт і блок рекомендацій не змінюються: цей
     * блок дописується після них. Форматування виконується тут, а не всередині
     * колекторів.
     *
     * @param result результат {@link #processLines(List)}
     * @return текст блоку, що починається з порожнього рядка
     */
    public static String formatQueries(ProcessingResult result) {
        List<Movie> movies = result.movies();
        StringBuilder block = new StringBuilder();
        block.append(String.format(Locale.ROOT, "%nПотокові запити%n"));

        String high = MovieQueries.titles(MovieQueries.highlyRated(movies)).stream()
                .collect(Collectors.joining("; "));
        block.append(String.format(Locale.ROOT, "Оцінка не нижче %.1f: %s%n",
                MovieQueries.HIGH_RATING_THRESHOLD, high.isEmpty() ? "немає" : high));

        Map<String, Double> byDirector = MovieQueries.averageRatingByDirector(movies);
        // Рядки збираються через joining, без накопичення у зовнішній змінній у forEach.
        String directorLines = byDirector.entrySet().stream()
                .map(entry -> String.format(Locale.ROOT, "  %s: %.2f", entry.getKey(), entry.getValue()))
                .collect(Collectors.joining(LINE));
        block.append(String.format(Locale.ROOT, "Середня оцінка за режисером:%n%s%n",
                directorLines.isEmpty() ? "  немає даних" : directorLines));

        IntSummaryStatistics duration = MovieQueries.durationStatistics(movies);
        if (duration.getCount() == 0) {
            block.append(String.format(Locale.ROOT, "Тривалість, хв: немає даних%n"));
        } else {
            block.append(String.format(Locale.ROOT,
                    "Тривалість, хв: кількість %d, сума %d, середня %.2f, мінімум %d, максимум %d%n",
                    duration.getCount(), duration.getSum(), duration.getAverage(),
                    duration.getMin(), duration.getMax()));
        }

        List<Movie> top = MovieQueries.topRated(movies, MovieQueries.TOP_LIMIT);
        String topLines = IntStream.range(0, top.size())
                .mapToObj(index -> String.format(Locale.ROOT, "  %d. %s (%.2f)",
                        index + 1, top.get(index).getTitle(), top.get(index).getRating()))
                .collect(Collectors.joining(LINE));
        block.append(String.format(Locale.ROOT, "Топ-%d за оцінкою:%n%s%n",
                MovieQueries.TOP_LIMIT, topLines.isEmpty() ? "  немає даних" : topLines));
        return block.toString();
    }
}
