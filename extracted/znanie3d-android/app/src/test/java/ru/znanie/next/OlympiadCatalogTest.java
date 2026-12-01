package ru.znanie.next;

import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class OlympiadCatalogTest {
    @Test public void everestIsListedOnceAndHasTheTenSpecSubjects() {
        int count = 0;
        for (String[] item : NativeContent.OLYMPIADS) {
            if (NativeContent.isEverest(item[0])) count++;
        }
        assertEquals(1, count);
        assertArrayEquals(new String[]{
                "Математика", "Русский язык", "Химия", "Физика", "История",
                "Информатика", "Татарский язык", "Татарская литература",
                "Обществознание", "Геометрия", "Окружающий мир"
        }, NativeContent.subjectsForOlympiad("Олимпиада «Эверест»"));
    }

    @Test public void subjectsAreSpecificToTheSelectedOlympiad() {
        assertArrayEquals(new String[]{"Логика и эрудиция"},
                NativeContent.subjectsForOlympiad("Олимпиада «Мудрая Сова»"));
        assertArrayEquals(new String[]{"Межпредметные задания"},
                NativeContent.subjectsForOlympiad("Олимпиада «Юный Эрудит»"));
        assertArrayEquals(new String[]{
                "Математика", "Физика", "Химия", "Информатика", "Геометрия"
        }, NativeContent.subjectsForOlympiad("Олимпиада «Формула Успеха»"));
        assertArrayEquals(new String[]{
                "Математика", "Русский язык", "Физика", "Химия", "Информатика"
        }, NativeContent.subjectsForOlympiad("ВсОШ"));
        assertArrayEquals(new String[]{"Математика", "Информатика"},
                NativeContent.subjectsForOlympiad("Иннополис"));
        assertArrayEquals(new String[]{"Физика"},
                NativeContent.subjectsForOlympiad("Олимпиада Максвелла"));
        assertArrayEquals(new String[]{"Математика"},
                NativeContent.subjectsForOlympiad("Олимпиада им. Эйлера"));
        assertArrayEquals(new String[]{"Химия"},
                NativeContent.subjectsForOlympiad("Будущее химии"));
        assertArrayEquals(new String[]{"Татарский язык", "История Татарстана", "Геология"},
                NativeContent.subjectsForOlympiad("РОЦ РТ"));
        assertArrayEquals(new String[]{"Татарский язык"},
                NativeContent.subjectsForOlympiad("Международная олимпиада по татарскому языку"));
    }

    @Test public void unknownOrUnverifiedOlympiadHasNoInventedSubjects() {
        assertArrayEquals(new String[0], NativeContent.subjectsForOlympiad(null));
        assertArrayEquals(new String[0], NativeContent.subjectsForOlympiad("Неизвестная олимпиада"));
        assertArrayEquals(new String[]{"Межпредметные задания"}, NativeContent.subjectsForOlympiad("Олимпиады КФУ"));
    }

    @Test public void newAndExistingOlympiadNamesArePresentInTheSingleCatalogue() {
        String[] expected = {
                "Олимпиада «Эверест»", "Олимпиада «Мудрая Сова»",
                "Олимпиада «Юный Эрудит»", "Олимпиада «Формула Успеха»",
                "Олимпиада Максвелла", "РОЦ РТ",
                "Международная олимпиада по татарскому языку"
        };
        for (String name : expected) {
            boolean found = false;
            for (String[] item : NativeContent.OLYMPIADS) {
                if (item[0].equals(name)) found = true;
            }
            assertTrue("Missing olympiad: " + name, found);
        }
    }

    @Test public void subjectListsAreDefensiveCopies() {
        String[] first = NativeContent.subjectsForOlympiad("Иннополис");
        first[0] = "Подмена";
        assertArrayEquals(new String[]{"Математика", "Информатика"},
                NativeContent.subjectsForOlympiad("Иннополис"));
    }

    @Test public void olympiadNameMatchingIgnoresCaseAndQuoteStyle() {
        assertTrue(NativeContent.isEverest("ОЛИМПИАДА ЭВЕРЕСТ"));
        assertFalse(NativeContent.isEverest("Олимпиада Максвелла"));
        assertArrayEquals(new String[]{"Математика", "Информатика"},
                NativeContent.subjectsForOlympiad("  ИННОПОЛИС  "));
    }
}
