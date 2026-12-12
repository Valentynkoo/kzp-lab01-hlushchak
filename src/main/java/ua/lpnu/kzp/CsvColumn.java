package ua.lpnu.kzp;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Позначає поле, яке потрапляє до CSV, і задає назву стовпця.
 *
 * <p>{@code RUNTIME} потрібен, щоб рефлексія бачила анотацію під час виконання
 * програми; {@code FIELD} дозволяє ставити її лише на поля.</p>
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface CsvColumn {

    /**
     * Назва стовпця в заголовку CSV.
     *
     * @return непорожня назва стовпця
     */
    String value();
}
