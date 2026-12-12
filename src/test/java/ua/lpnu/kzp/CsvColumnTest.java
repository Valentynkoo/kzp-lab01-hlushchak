package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Field;
import org.junit.jupiter.api.Test;

/** Перевіряє налаштування анотації та її розстановку в предметному класі. */
class CsvColumnTest {

    @Test
    void annotationIsAvailableAtRuntimeAndOnlyOnFields() {
        Retention retention = CsvColumn.class.getAnnotation(Retention.class);
        Target target = CsvColumn.class.getAnnotation(Target.class);

        assertEquals(RetentionPolicy.RUNTIME, retention.value());
        assertEquals(1, target.value().length);
        assertEquals(ElementType.FIELD, target.value()[0]);
    }

    @Test
    void movieRecordMarksAllSixExportedFields() {
        long annotated = java.util.Arrays.stream(MovieRecord.class.getDeclaredFields())
                .filter(field -> field.isAnnotationPresent(CsvColumn.class))
                .count();

        assertEquals(6L, annotated);
    }

    @Test
    void columnTitleIsReadFromAnnotation() throws NoSuchFieldException {
        Field field = MovieRecord.class.getDeclaredField("title");

        assertEquals("назва", field.getAnnotation(CsvColumn.class).value());
        assertTrue(field.isAnnotationPresent(CsvColumn.class));
    }
}
