package ru.znanie.next;

import org.junit.Test;
import static org.junit.Assert.*;

public class TatarCourseCatalogTest {
    @Test public void nativeTatarTrackHasThreeAuthoredLessonsInEveryGrade() {
        for (int grade = 1; grade <= 11; grade++) {
            String[] language = TatarCourseCatalog.topicTitles(grade, "Татарский язык");
            String[] literature = TatarCourseCatalog.topicTitles(grade, "Татарская литература");
            assertEquals("language grade " + grade, 3, language.length);
            assertEquals("literature grade " + grade, 3, literature.length);
            for (String topic : language) {
                LessonContentCatalog.Lesson lesson = TatarCourseCatalog.get(grade, "Татарский язык", topic);
                assertNotNull("grade " + grade + " • " + topic, lesson);
                assertFalse(lesson.explanation.trim().isEmpty());
                assertFalse(lesson.practice.trim().isEmpty());
                assertFalse(lesson.answer.trim().isEmpty());
            }
            for (String topic : literature) {
                LessonContentCatalog.Lesson lesson = TatarCourseCatalog.get(grade, "Татарская литература", topic);
                assertNotNull("grade " + grade + " • " + topic, lesson);
                assertFalse(lesson.explanation.trim().isEmpty());
                assertFalse(lesson.practice.trim().isEmpty());
                assertFalse(lesson.answer.trim().isEmpty());
            }
        }
    }

    @Test public void nativeTatarLessonMetadataDoesNotLeakRussianTemplateLabels() {
        for (int grade = 1; grade <= 11; grade++) {
            for (String subject : new String[]{"Татарский язык", "Татарская литература"}) {
                for (String topic : TatarCourseCatalog.topicTitles(grade, subject)) {
                    LessonContentCatalog.Lesson lesson = TatarCourseCatalog.get(grade, subject, topic);
                    assertNotNull(lesson);
                    assertTrue(lesson.objective.startsWith("Дәрес темасы:"));
                    assertTrue(lesson.keyIdea.startsWith("Төп материал һәм мисаллар:"));
                    assertTrue(lesson.check.contains("темасы буенча"));
                    assertFalse(lesson.objective.contains("Тема урока"));
                    assertFalse(lesson.keyIdea.contains("Ключевой материал"));
                    assertFalse(lesson.answer.contains("допустимые варианты"));
                }
            }
        }
    }

    @Test public void fullyTatarPathwayUsesTatarSubjectLabels() {
        assertTrue(TatarProgramProfile.displaySubject("Татарский язык", TatarProgramProfile.NATIVE_TATAR).startsWith("Татар теле"));
        assertTrue(TatarProgramProfile.displaySubject("Татарская литература", TatarProgramProfile.NATIVE_TATAR).startsWith("Татар әдәбияты"));
        assertTrue(TatarProgramProfile.displaySubject("Татарский язык", TatarProgramProfile.NATIVE_RUSSIAN).startsWith("Татарский язык"));
    }

    @Test public void russianAndStatePathwaysDoNotSilentlyUseNativeTatarTrack() {
        String title = TatarCourseCatalog.topicTitles(11, "Татарский язык")[0];
        assertNull(TatarLessonCatalog.get(11, "Татарский язык", title, TatarProgramProfile.NATIVE_RUSSIAN));
        assertNull(TatarLessonCatalog.get(11, "Татарский язык", title, TatarProgramProfile.STATE_LANGUAGE));
        assertNotNull(TatarLessonCatalog.get(11, "Татарский язык", title, TatarProgramProfile.NATIVE_TATAR));
    }
}
