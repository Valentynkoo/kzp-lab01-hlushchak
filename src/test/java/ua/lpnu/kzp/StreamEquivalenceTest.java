package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Доводить еквівалентність: потокові запити дають ті самі результати, що й
 * еталонні цикли, на трьох контрольних наборах. Цикли збережено лише тут, у
 * тестах, як еталон попередньої реалізації.
 */
class StreamEquivalenceTest {

    private static final double DELTA = 1e-9;

    private static List<Movie> load(String file) throws IOException {
        return MovieCatalogProcessor.processLines(
                FileReport.readLines(Path.of("data", file))).movies();
    }

    // ---------- еталонні цикли (реалізація до лабораторної № 4) ----------

    private static double loopAverage(List<Movie> movies) {
        double sum = 0.0;
        for (Movie movie : movies) {
            sum += movie.getRating();
        }
        return movies.isEmpty() ? 0.0 : sum / movies.size();
    }

    private static Movie loopLongest(List<Movie> movies) {
        Movie longest = null;
        for (Movie movie : movies) {
            if (longest == null || movie.getMinutes() > longest.getMinutes()) {
                longest = movie;
            }
        }
        return longest;
    }

    private static Movie loopOldest(List<Movie> movies) {
        Movie oldest = null;
        for (Movie movie : movies) {
            if (oldest == null || movie.getYear() < oldest.getYear()) {
                oldest = movie;
            }
        }
        return oldest;
    }

    private static List<Movie> loopHighlyRated(List<Movie> movies) {
        List<Movie> result = new ArrayList<>();
        for (Movie movie : movies) {
            if (movie.getRating() >= 8.0) {
                result.add(movie);
            }
        }
        return result;
    }

    private static List<String> loopTitles(List<Movie> movies) {
        List<String> titles = new ArrayList<>();
        for (Movie movie : movies) {
            titles.add(movie.getTitle());
        }
        return titles;
    }

    private static Map<String, Double> loopAverageByDirector(List<Movie> movies) {
        Map<String, Double> sums = new TreeMap<>();
        Map<String, Integer> counts = new TreeMap<>();
        for (Movie movie : movies) {
            sums.merge(movie.getDirector(), movie.getRating(), Double::sum);
            counts.merge(movie.getDirector(), 1, Integer::sum);
        }
        Map<String, Double> averages = new TreeMap<>();
        for (Map.Entry<String, Double> entry : sums.entrySet()) {
            averages.put(entry.getKey(), entry.getValue() / counts.get(entry.getKey()));
        }
        return averages;
    }

    private static List<Movie> loopTop(List<Movie> movies, int limit) {
        List<Movie> copy = new ArrayList<>(movies);
        Collections.sort(copy, (a, b) -> {
            int byRating = Double.compare(b.getRating(), a.getRating());
            return byRating != 0 ? byRating : a.getTitle().compareTo(b.getTitle());
        });
        return new ArrayList<>(copy.subList(0, Math.min(limit, copy.size())));
    }

    private static Optional<Movie> loopFind(List<Movie> movies, String title) {
        for (Movie movie : movies) {
            if (movie.getTitle().equals(title)) {
                return Optional.of(movie);
            }
        }
        return Optional.empty();
    }

    // ---------- порівняння ----------

    @ParameterizedTest
    @ValueSource(strings = {"input.csv", "input-mixed.csv", "input-queries.csv"})
    void lab1IndicatorsMatchLoops(String file) throws IOException {
        List<Movie> movies = load(file);
        ProcessingResult result = MovieCatalogProcessor.processLines(
                FileReport.readLines(Path.of("data", file)));

        assertEquals(movies.size(), result.validCount());
        assertEquals(loopAverage(movies), result.averageRating(), DELTA);
        assertEquals(loopLongest(movies).getTitle(), result.longestFilmTitle());
        assertEquals(loopLongest(movies).getMinutes(), result.longestFilmMinutes());
        assertEquals(loopOldest(movies).getTitle(), result.oldestFilmTitle());
        assertEquals(loopOldest(movies).getYear(), result.oldestYear());
    }

    @ParameterizedTest
    @ValueSource(strings = {"input.csv", "input-mixed.csv", "input-queries.csv"})
    void streamQueriesMatchLoops(String file) throws IOException {
        List<Movie> movies = load(file);

        assertEquals(loopHighlyRated(movies), MovieQueries.highlyRated(movies));
        assertEquals(loopTitles(movies), MovieQueries.titles(movies));
        assertEquals(loopTop(movies, 5), MovieQueries.topRated(movies, 5));
        assertEquals(loopFind(movies, "Земля"), MovieQueries.findByTitle(movies, "Земля"));
        assertEquals(loopFind(movies, "Немає"), MovieQueries.findByTitle(movies, "Немає"));

        Map<String, Double> expected = loopAverageByDirector(movies);
        Map<String, Double> actual = MovieQueries.averageRatingByDirector(movies);
        assertEquals(expected.keySet(), actual.keySet());
        expected.forEach((director, average) ->
                assertEquals(average, actual.get(director), DELTA));

        IntSummaryStatistics stats = MovieQueries.durationStatistics(movies);
        int sum = 0;
        for (Movie movie : movies) {
            sum += movie.getMinutes();
        }
        assertEquals(sum, stats.getSum());
        assertEquals(movies.size(), stats.getCount());
        assertEquals(loopLongest(movies).getMinutes(), stats.getMax());
    }

    @ParameterizedTest
    @ValueSource(strings = {"input.csv", "input-mixed.csv", "input-queries.csv"})
    void recommendationQueriesMatchLoops(String file) throws IOException {
        List<Movie> movies = load(file);

        Movie best = null;
        for (Movie movie : movies) {
            if (best == null || movie.recommendationScore() > best.recommendationScore()) {
                best = movie;
            }
        }

        assertEquals(Optional.ofNullable(best), MovieCatalogProcessor.bestRecommended(movies));
    }
}
