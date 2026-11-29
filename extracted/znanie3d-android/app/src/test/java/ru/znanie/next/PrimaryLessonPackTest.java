package ru.znanie.next;

import org.junit.Test;
import static org.junit.Assert.*;

public class PrimaryLessonPackTest {
    @Test
    public void geometryLessonExplainsRayAndQuantities() {
        LessonContentCatalog.Lesson lesson = PrimaryLessonPack.get(
            1, "Математика", "Отрезок, луч, многоугольник и величины");
        assertNotNull(lesson);
        String content = lesson.objective + " " + lesson.explanation + " "
            + lesson.keyIdea + " " + lesson.workedExample + " "
            + lesson.practice + " " + lesson.answer;
        assertTrue("The lesson must explain a ray", content.toLowerCase().contains("луч"));
        assertTrue("The lesson must cover quantities or measurement units",
            content.toLowerCase().contains("величин") || content.contains("см"));
        assertTrue("Practice must have a concrete measurement answer",
            lesson.answer.contains("см"));
    }

    @Test
    public void russianOrthographyLessonExplainsCapitalization() {
        LessonContentCatalog.Lesson lesson = PrimaryLessonPack.get(
            1, "Русский язык", "ЖИ–ШИ, ЧА–ЩА, ЧУ–ЩУ; заглавная буква");
        assertNotNull(lesson);
        String content = lesson.objective + " " + lesson.explanation + " "
            + lesson.keyIdea + " " + lesson.workedExample + " "
            + lesson.practice + " " + lesson.answer;
        assertTrue("The lesson title requires capitalization content",
            content.toLowerCase().contains("заглав"));
        assertTrue("The lesson must show a proper-name or sentence-start example",
            content.contains("Москва") || content.contains("Имя") || content.contains("предложения"));
    }

    @Test
    public void genericMathFallbackDoesNotInventUnrelatedWorkedExample() {
        LessonContentCatalog.Lesson lesson = LessonContentCatalog.get(
            1, "Математика", "Основные понятия и безопасная работа");
        assertNotNull(lesson);
        assertFalse("Fallback must not show an unrelated a=6, b=3 example",
            lesson.workedExample.contains("a=6") || lesson.workedExample.contains("6+3=9"));
        assertTrue("Fallback must disclose that topic-specific content is not ready",
            (lesson.objective + " " + lesson.explanation + " " + lesson.workedExample)
                .toLowerCase().contains("не подготов"));
    }
}
