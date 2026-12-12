package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

/** Перевіряє параметризоване сховище: порядок, знімки, null, умови відбору. */
class RepositoryTest {

    @Test
    void addKeepsOrderAndAllReturnsAllRecords() {
        Repository<String> repository = new Repository<>();
        repository.add("б");
        repository.add("а");

        assertEquals(List.of("б", "а"), repository.all());
        assertEquals(2, repository.size());
    }

    @Test
    void allReturnsUnmodifiableSnapshot() {
        Repository<String> repository = new Repository<>();
        repository.add("а");

        List<String> snapshot = repository.all();
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add("б"));

        repository.add("б");
        // Раніше отриманий знімок не змінюється після додавання нового запису.
        assertEquals(List.of("а"), snapshot);
        assertEquals(List.of("а", "б"), repository.all());
    }

    @Test
    void nullRecordIsRejected() {
        Repository<String> repository = new Repository<>();

        assertThrows(NullPointerException.class, () -> repository.add(null));
    }

    @Test
    void findReturnsMatchingRecordsInOrder() {
        Repository<Integer> repository = new Repository<>();
        repository.addAll(List.of(5, 2, 8, 1));

        assertEquals(List.of(5, 8), repository.find(number -> number > 3));
    }

    @Test
    void findOnEmptyRepositoryReturnsEmptyList() {
        assertTrue(new Repository<String>().find(text -> true).isEmpty());
    }

    @Test
    void findAcceptsPredicateOfSupertype() {
        Repository<String> repository = new Repository<>();
        repository.addAll(List.of("а", "бб"));
        // Умова для Object споживає String: це допускає позначення ? super T.
        Predicate<Object> notNull = value -> value != null;

        assertEquals(List.of("а", "бб"), repository.find(notNull));
    }

    @Test
    void addAllAcceptsCollectionOfSubtype() {
        Repository<Movie> repository = new Repository<>();
        List<FeatureFilm> films = List.of(new FeatureFilm("Земля", "Довженко", 1930, 75, 7.9));

        repository.addAll(films);

        assertEquals(1, repository.size());
    }

    @Test
    void nullConditionIsRejected() {
        assertThrows(NullPointerException.class, () -> new Repository<String>().find(null));
    }
}
