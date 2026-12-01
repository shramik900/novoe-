package ru.znanie.next;

import org.junit.Test;
import static org.junit.Assert.*;

public class TatarLessonCatalogTest {
    private static final String ALPHABET = "Әлифба: авазлар һәм хәрефләр";

    @Test public void allThreeProgramVariantsHaveDifferentFirstGradeLanguageLessons() {
        LessonContentCatalog.Lesson nativeRussian = TatarLessonCatalog.get(1,"Татарский язык",ALPHABET,TatarProgramProfile.NATIVE_RUSSIAN);
        LessonContentCatalog.Lesson state = TatarLessonCatalog.get(1,"Татарский язык",ALPHABET,TatarProgramProfile.STATE_LANGUAGE);
        LessonContentCatalog.Lesson nativeTatar = TatarLessonCatalog.get(1,"Татарский язык",ALPHABET,TatarProgramProfile.NATIVE_TATAR);
        assertNotNull(nativeRussian); assertNotNull(state); assertNotNull(nativeTatar);
        assertNotEquals(nativeRussian.explanation,state.explanation);
        assertNotEquals(state.explanation,nativeTatar.explanation);
    }

    @Test public void literatureLessonsAreSpecificToTheSelectedPathway() {
        String topic = "Татар халык әкиятләре һәм авыз иҗаты";
        assertNotNull(TatarLessonCatalog.get(1,"Татарская литература",topic,TatarProgramProfile.NATIVE_RUSSIAN));
        assertNotNull(TatarLessonCatalog.get(1,"Татарская литература",topic,TatarProgramProfile.STATE_LANGUAGE));
        assertNotNull(TatarLessonCatalog.get(1,"Татарская литература",topic,TatarProgramProfile.NATIVE_TATAR));
    }

    @Test public void unsupportedGradeAndTopicDoNotReceiveGenericText() {
        assertNull(TatarLessonCatalog.get(7,"Татарский язык","Сложные синтаксические конструкции",TatarProgramProfile.NATIVE_RUSSIAN));
        assertNull(TatarLessonCatalog.get(1,"Татарский язык","Несуществующая тема",TatarProgramProfile.NATIVE_RUSSIAN));
    }

    @Test public void unknownGeneralLessonDoesNotFallBackToTemplate() {
        assertNull(LessonContentCatalog.get(10,"Музыка","Неавторизованная тема"));
    }
}
