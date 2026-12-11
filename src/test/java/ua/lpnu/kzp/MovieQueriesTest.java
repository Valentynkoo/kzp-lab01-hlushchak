package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Перевіряє п'ять потокових запитів і Optional-пошук на контрольному наборі
 * data/input-queries.csv та на малих наборах для крайових випадків.
 */
class MovieQueriesTest {

    private static final double DELTA = 0.0001;

    /** Контрольний набір: 8 записів, дублікат ключа, межа 8.0, рівні оцінки, обидва підтипи. */
    private static List<Movie> controlSet() throws IOException {
        List<String> lines = FileReport.readLines(Path.of("data", "input-queries.csv"));
        return MovieCatalogProcessor.processLines(lines).movies();
    }

    private static Movie film(String title, String director, int year, int minutes, double rating) {
        return new FeatureFilm(title, director, year, minutes, rating);
    }

    // ---------- запит 1: filter ----------

    @Test
    void highlyRatedKeepsMoviesFromThresholdInOriginalOrder() throws IOException {
        List<Movie> result = MovieQueries.highlyRated(controlSet());

        assertEquals(List.of("Тіні забутих предків", "Арсенал", "Хроніка нескорених",
                "Хроніка нескорених", "Довга сага"),
                result.stream().map(Movie::getTitle).toList());
    }

    @Test
    void highlyRatedIncludesBoundaryRatingAndExcludesJustBelow() {
        Movie boundary = film("Межа", "А", 2000, 90, 8.0);
        Movie below = film("Нижче", "Б", 2001, 90, 7.99);

        assertEquals(List.of(boundary), MovieQueries.highlyRated(List.of(boundary, below)));
    }

    @Test
    void highlyRatedOfEmptyOrAllLowGivesEmptyList() {
        assertTrue(MovieQueries.highlyRated(List.of()).isEmpty());
        assertTrue(MovieQueries.highlyRated(List.of(film("А", "Б", 2000, 90, 5.0))).isEmpty());
    }

    // ---------- запит 2: map ----------

    @Test
    void titlesKeepDuplicatesAndOrder() throws IOException {
        List<String> titles = MovieQueries.titles(controlSet());

        assertEquals(8, titles.size());
        assertEquals("Тіні забутих предків", titles.get(0));
        assertEquals(2, titles.stream().filter("Хроніка нескорених"::equals).count());
    }

    @Test
    void titlesOfEmptyListIsEmpty() {
        assertTrue(MovieQueries.titles(List.of()).isEmpty());
    }

    // ---------- запит 3: groupingBy ----------

    @Test
    void averageRatingByDirectorGroupsAndAverages() throws IOException {
        Map<String, Double> averages = MovieQueries.averageRatingByDirector(controlSet());

        assertEquals(6, averages.size());
        assertEquals(7.95, averages.get("Олександр Довженко"), DELTA);
        assertEquals(8.1, averages.get("Автор Перший"), DELTA);
        assertEquals(9.0, averages.get("Автор Другий"), DELTA);
    }

    @Test
    void averageRatingByDirectorHasKeysInAscendingOrder() throws IOException {
        List<String> keys = List.copyOf(MovieQueries.averageRatingByDirector(controlSet()).keySet());

        assertEquals(List.of("Автор Другий", "Автор Перший", "Ахтем Сеітаблаєв",
                "Мирослав Слабошпицький", "Олександр Довженко", "Сергій Параджанов"), keys);
    }

    @Test
    void averageRatingByDirectorMixesSubtypesOfSameDirector() {
        Map<String, Double> averages = MovieQueries.averageRatingByDirector(List.of(
                new FeatureFilm("А", "Режисер", 2000, 90, 6.0),
                new Documentary("Б", "Режисер", 2001, 60, 8.0)));

        assertEquals(7.0, averages.get("Режисер"), DELTA);
    }

    @Test
    void averageRatingByDirectorOfEmptyListIsEmptyMap() {
        assertTrue(MovieQueries.averageRatingByDirector(List.of()).isEmpty());
    }

    // ---------- запит 4: statistics ----------

    @Test
    void durationStatisticsHasAllAggregates() throws IOException {
        IntSummaryStatistics stats = MovieQueries.durationStatistics(controlSet());

        assertEquals(8, stats.getCount());
        assertEquals(871, stats.getSum());
        assertEquals(60, stats.getMin());
        assertEquals(250, stats.getMax());
        assertEquals(108.875, stats.getAverage(), DELTA);
    }

    @Test
    void durationStatisticsOfEmptyListHasDocumentedDefaults() {
        IntSummaryStatistics stats = MovieQueries.durationStatistics(List.of());

        assertEquals(0, stats.getCount());
        assertEquals(0, stats.getSum());
        assertEquals(0.0, stats.getAverage(), DELTA);
        assertEquals(Integer.MAX_VALUE, stats.getMin());
        assertEquals(Integer.MIN_VALUE, stats.getMax());
    }

    @Test
    void durationStatisticsOfSingleMovieHasEqualMinAndMax() {
        IntSummaryStatistics stats = MovieQueries.durationStatistics(
                List.of(film("А", "Б", 2000, 90, 7.0)));

        assertEquals(90, stats.getMin());
        assertEquals(90, stats.getMax());
    }

    // ---------- запит 5: sorted + limit з компаратором ----------

    @Test
    void topRatedUsesRatingDescendingThenTitleAscending() throws IOException {
        List<Movie> top = MovieQueries.topRated(controlSet(), 5);

        // Рівні оцінки 8.0: «Арсенал» перед «Хроніка нескорених» за другим критерієм.
        assertEquals(List.of("Довга сага", "Хроніка нескорених", "Тіні забутих предків",
                "Арсенал", "Хроніка нескорених"),
                top.stream().map(Movie::getTitle).toList());
        assertEquals(List.of(9.0, 8.2, 8.1, 8.0, 8.0),
                top.stream().map(Movie::getRating).toList());
    }

    @Test
    void topRatedTruncatesSixthAndLaterMovies() throws IOException {
        List<Movie> all = controlSet();

        List<String> top = MovieQueries.topRated(all, 5).stream().map(Movie::getTitle).toList();

        assertEquals(5, top.size());
        // «Земля» (7.9) була б шостою й відсікається.
        assertFalse(top.contains("Земля"));
    }

    @Test
    void topRatedWithZeroLimitIsEmptyAndOversizedLimitReturnsAll() throws IOException {
        List<Movie> all = controlSet();

        assertTrue(MovieQueries.topRated(all, 0).isEmpty());
        assertEquals(8, MovieQueries.topRated(all, 8).size());
        assertEquals(8, MovieQueries.topRated(all, 100).size());
    }

    @Test
    void topRatedRejectsNegativeLimit() {
        assertThrows(IllegalArgumentException.class,
                () -> MovieQueries.topRated(List.of(film("А", "Б", 2000, 90, 7.0)), -1));
    }

    @Test
    void topRatedOfEmptyListIsEmpty() {
        assertTrue(MovieQueries.topRated(List.of(), 5).isEmpty());
    }

    @Test
    void topRatedKeepsInputOrderWhenRatingAndTitleAreEqual() {
        Movie first = film("Однакова", "Перший режисер", 2000, 90, 7.0);
        Movie second = film("Однакова", "Другий режисер", 2001, 80, 7.0);

        assertEquals(List.of(first, second), MovieQueries.topRated(List.of(first, second), 2));
        assertSame(first, MovieQueries.topRated(List.of(first, second), 2).get(0));
    }

    // ---------- Optional-пошук ----------

    @Test
    void findByTitleReturnsFoundMovie() throws IOException {
        Optional<Movie> found = MovieQueries.findByTitle(controlSet(), "Довга сага");

        assertTrue(found.isPresent());
        assertEquals(250, found.get().getMinutes());
    }

    @Test
    void findByTitleReturnsEmptyOptionalForMissingTitle() throws IOException {
        assertTrue(MovieQueries.findByTitle(controlSet(), "Немає такого").isEmpty());
        assertTrue(MovieQueries.findByTitle(List.of(), "Довга сага").isEmpty());
    }

    @Test
    void findByTitleReturnsFirstOfDuplicateKeys() throws IOException {
        Movie found = MovieQueries.findByTitle(controlSet(), "Хроніка нескорених").orElseThrow();

        // Перший із двох записів у файлі має 60 хвилин і оцінку 8.0.
        assertEquals(60, found.getMinutes());
    }

    @Test
    void findByTitleIsCaseSensitive() throws IOException {
        assertTrue(MovieQueries.findByTitle(controlSet(), "довга сага").isEmpty());
    }

    @Test
    void findByTitleRejectsNullTitle() {
        assertThrows(NullPointerException.class, () -> MovieQueries.findByTitle(List.of(), null));
    }

    // ---------- контракт: без побічних ефектів ----------

    @Test
    void queriesDoNotChangeInputCollection() throws IOException {
        List<Movie> input = List.copyOf(controlSet());
        List<Movie> before = List.copyOf(input);

        // Незмінний список кинув би виняток за будь-якої спроби змінити його на місці.
        MovieQueries.highlyRated(input);
        MovieQueries.titles(input);
        MovieQueries.averageRatingByDirector(input);
        MovieQueries.durationStatistics(input);
        MovieQueries.topRated(input, 5);
        MovieQueries.findByTitle(input, "Земля");

        assertEquals(before, input);
    }

    @Test
    void listResultsAreUnmodifiableCopies() throws IOException {
        List<Movie> input = controlSet();

        assertThrows(UnsupportedOperationException.class,
                () -> MovieQueries.highlyRated(input).add(input.get(0)));
        assertThrows(UnsupportedOperationException.class,
                () -> MovieQueries.topRated(input, 5).clear());
        assertThrows(UnsupportedOperationException.class,
                () -> MovieQueries.titles(input).add("зайве"));
    }
}
