package ru.znanie.next;

import org.junit.Test;
import static org.junit.Assert.*;

public class TatarGradeThreeCatalogTest {
    @Test public void gradeThreeNativeRussianAndStateLanguageHaveIndividualLessons() {
        for (String subject : new String[]{"Татарский язык", "Татарская литература"}) {
            String[] topics = CurriculumCatalog.topics(3, subject);
            assertEquals(6, topics.length);
            for (String variant : new String[]{
                    TatarProgramProfile.NATIVE_RUSSIAN,
                    TatarProgramProfile.STATE_LANGUAGE}) {
                for (String topic : topics) {
                    LessonContentCatalog.Lesson lesson =
                        TatarLessonCatalog.get(3, subject, topic, variant);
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

    @Test public void gradeThreeNativeTatarUsesItsOwnImportedTopicSequence() {
        for (String subject : new String[]{"Татарский язык", "Татарская литература"}) {
            String[] topics = TatarCourseCatalog.topicTitles(3, subject);
            assertEquals(3, topics.length);
            for (String topic : topics) {
                assertNotNull(TatarLessonCatalog.get(
                    3, subject, topic, TatarProgramProfile.NATIVE_TATAR));
            }
        }
    }

    @Test public void gradeThreeStateLanguageIsNotACloneOfNativeTatar() {
        String topic = CurriculumCatalog.topics(3, "Татарский язык")[0];
        LessonContentCatalog.Lesson nativeLesson =
            TatarLessonCatalog.get(3, "Татарский язык", topic, TatarProgramProfile.NATIVE_RUSSIAN);
        LessonContentCatalog.Lesson stateLesson =
            TatarLessonCatalog.get(3, "Татарский язык", topic, TatarProgramProfile.STATE_LANGUAGE);
        assertNotNull(nativeLesson);
        assertNotNull(stateLesson);
        assertNotEquals(nativeLesson.objective, stateLesson.objective);
        assertNotEquals(nativeLesson.explanation, stateLesson.explanation);
    }
}
