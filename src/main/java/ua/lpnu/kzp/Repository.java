package ua.lpnu.kzp;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Параметризоване сховище записів у пам'яті.
 *
 * <p>Клас не знає нічого про предметну область: тип запису задає параметр
 * {@code T}. Зовнішній код отримує лише копії списку, тому змінити внутрішній
 * стан сховища повз методи неможливо.</p>
 *
 * @param <T> тип записів
 */
public final class Repository<T> {

    private final List<T> items = new ArrayList<>();

    /**
     * Додає запис.
     *
     * @param item запис, не {@code null}
     * @throws NullPointerException якщо запис дорівнює {@code null}
     */
    public void add(T item) {
        items.add(Objects.requireNonNull(item, "Запис не може бути null"));
    }

    /**
     * Додає всі записи з колекції. Колекція може містити підтипи {@code T}
     * (позначення {@code ? extends T}: з неї лише читаємо).
     *
     * @param newItems записи для додавання
     */
    public void addAll(Collection<? extends T> newItems) {
        for (T item : newItems) {
            add(item);
        }
    }

    /**
     * Повертає незмінну копію всіх записів у порядку додавання.
     *
     * @return знімок поточного стану; пізніші зміни сховища на нього не впливають
     */
    public List<T> all() {
        return List.copyOf(items);
    }

    /**
     * Повертає записи, що задовольняють умову. Умову можна задати для надтипу
     * ({@code ? super T}: умова лише споживає записи).
     *
     * @param condition умова відбору
     * @return новий незмінний список у порядку додавання
     */
    public List<T> find(Predicate<? super T> condition) {
        Objects.requireNonNull(condition, "Умова не може бути null");
        return items.stream().filter(condition).toList();
    }

    /**
     * Повертає кількість записів.
     *
     * @return кількість записів
     */
    public int size() {
        return items.size();
    }
}
