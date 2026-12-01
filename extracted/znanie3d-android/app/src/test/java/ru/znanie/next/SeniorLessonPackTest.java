package ru.znanie.next;

import org.junit.Test;
import static org.junit.Assert.*;

public class SeniorLessonPackTest {
    @Test public void authorsGradeSevenMotionLesson() {
        assertNotNull(LessonContentCatalog.get(7, "Физика", "Механическое движение"));
    }
    @Test public void authorsGradeEightNewtonLesson() {
        assertNotNull(LessonContentCatalog.get(8, "Физика", "Законы Ньютона и силы"));
    }
    @Test public void authorsGradeNineReactionLesson() {
        assertNotNull(LessonContentCatalog.get(9, "Химия", "Химические реакции и уравнения"));
    }
    @Test public void authorsGradeTenGeneticsLesson() {
        assertNotNull(LessonContentCatalog.get(10, "Биология", "Основы генетики"));
    }
    @Test public void authorsGradeElevenDerivativeLesson() {
        assertNotNull(LessonContentCatalog.get(11, "Алгебра", "Производная и исследование функций"));
    }
    @Test public void unsupportedSeniorTopicIsNotFilledWithGenericText() {
        assertNull(SeniorLessonPack.get(11, "Музыка", "История музыкальных жанров"));
    }
    @Test public void packDoesNotLeakIntoPrimaryGrades() {
        assertNull(SeniorLessonPack.get(6, "Физика", "Механическое движение"));
    }
}
