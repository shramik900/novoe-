package ru.znanie.next;

import org.junit.Test;
import static org.junit.Assert.*;

public class TatarGradeTwoCatalogTest {
    @Test public void gradeTwoNativeRussianAndStateLanguageHaveIndividualLessons() {
        for (String subject : new String[]{"Татарский язык", "Татарская литература"}) {
            String[] topics = CurriculumCatalog.topics(2, subject);
            assertEquals(6, topics.length);
            for (String variant : new String[]{
                    TatarProgramProfile.NATIVE_RUSSIAN,
                    TatarProgramProfile.STATE_LANGUAGE}) {
                for (String topic : topics) {
                    LessonContentCatalog.Lesson lesson =
                        TatarLessonCatalog.get(2, subject, topic, variant);
                    assertNotNull(variant + " • " + subject + " • " + topic, lesson);
                    assertFalse(lesson.explanation.trim().isEmpty());
                    assertFalse(lesson.practice.trim().isEmpty());
                    assertFalse(lesson.answer.trim().isEmpty());
                }
            }
        }
    }

    @Test public void gradeTwoPathwaysAreNotSilentlyCopiedFromEachOther() {
        String topic = CurriculumCatalog.topics(2, "Татарский язык")[0];
        LessonContentCatalog.Lesson nativeLesson =
            TatarLessonCatalog.get(2, "Татарский язык", topic, TatarProgramProfile.NATIVE_RUSSIAN);
        LessonContentCatalog.Lesson stateLesson =
            TatarLessonCatalog.get(2, "Татарский язык", topic, TatarProgramProfile.STATE_LANGUAGE);
        assertNotNull(nativeLesson);
        assertNotNull(stateLesson);
        assertNotEquals(nativeLesson.objective, stateLesson.objective);
        assertNotEquals(nativeLesson.explanation, stateLesson.explanation);
    }
}
