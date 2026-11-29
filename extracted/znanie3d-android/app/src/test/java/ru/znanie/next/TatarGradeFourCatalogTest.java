package ru.znanie.next;

import org.junit.Test;
import static org.junit.Assert.*;

public class TatarGradeFourCatalogTest {
    @Test public void gradeFourHasSixLessonsPerSubjectAndRussianMediumPathway() {
        for (String subject : new String[]{"Татарский язык", "Татарская литература"}) {
            String[] topics = CurriculumCatalog.topics(4, subject);
            assertEquals(6, topics.length);
            for (String variant : new String[]{
                    TatarProgramProfile.NATIVE_RUSSIAN,
                    TatarProgramProfile.STATE_LANGUAGE}) {
                for (String topic : topics) {
                    LessonContentCatalog.Lesson lesson =
                        TatarLessonCatalog.get(4, subject, topic, variant);
                    assertNotNull(variant + " • " + subject + " • " + topic, lesson);
                    assertFalse(lesson.objective.trim().isEmpty());
                    assertFalse(lesson.explanation.trim().isEmpty());
                    assertFalse(lesson.workedExample.trim().isEmpty());
                    assertFalse(lesson.practice.trim().isEmpty());
                    assertFalse(lesson.answer.trim().isEmpty());
                    assertFalse(lesson.check.trim().isEmpty());
                }
            }
        }
    }

    @Test public void gradeFourNativeTatarUsesItsOwnImportedSequence() {
        for (String subject : new String[]{"Татарский язык", "Татарская литература"}) {
            for (String topic : TatarCourseCatalog.topicTitles(4, subject)) {
                assertNotNull(TatarLessonCatalog.get(
                    4, subject, topic, TatarProgramProfile.NATIVE_TATAR));
            }
        }
    }

    @Test public void gradeFourTracksHaveDifferentInstructionalDepth() {
        String topic = CurriculumCatalog.topics(4, "Татарский язык")[0];
        LessonContentCatalog.Lesson nativeLesson =
            TatarLessonCatalog.get(4, "Татарский язык", topic, TatarProgramProfile.NATIVE_RUSSIAN);
        LessonContentCatalog.Lesson stateLesson =
            TatarLessonCatalog.get(4, "Татарский язык", topic, TatarProgramProfile.STATE_LANGUAGE);
        assertNotNull(nativeLesson);
        assertNotNull(stateLesson);
        assertNotEquals(nativeLesson.explanation, stateLesson.explanation);
    }
}
