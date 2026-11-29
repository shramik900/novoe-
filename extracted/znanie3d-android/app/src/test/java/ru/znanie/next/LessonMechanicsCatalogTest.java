package ru.znanie.next;

import org.junit.Test;
import static org.junit.Assert.*;

public class LessonMechanicsCatalogTest {
    @Test
    public void mapsRussianRootLessonToWordBuildingMechanic() {
        LessonMechanicsCatalog.Profile p = LessonMechanicsCatalog.resolve(
            2, "Русский язык", "Корень и однокоренные слова");
        assertNotNull(p);
        assertEquals("language", p.mode);
        assertEquals(2, p.mechanicRound);
        assertTrue(p.title.toLowerCase().contains("кор"));
    }

    @Test
    public void mapsPhysicsOscillationsToPendulumExperiment() {
        LessonMechanicsCatalog.Profile p = LessonMechanicsCatalog.resolve(
            9, "Физика", "Механические колебания и волны");
        assertNotNull(p);
        assertEquals("science", p.mode);
        assertEquals(0, p.mechanicRound);
        assertTrue(p.instruction.toLowerCase().contains("маят"));
    }

    @Test
    public void mapsGeographyOceanTopicToOceanFindingMechanic() {
        LessonMechanicsCatalog.Profile p = LessonMechanicsCatalog.resolve(
            5, "География", "Гидросфера и Мировой океан");
        assertNotNull(p);
        assertEquals("geography", p.mode);
        assertEquals(2, p.mechanicRound);
    }

    @Test
    public void doesNotMapTatarLanguageToRussianWordPuzzle() {
        assertNull(LessonMechanicsCatalog.resolve(
            2, "Татарский язык", "Исем һәм фигыль"));
    }

    @Test
    public void doesNotMapUnsupportedSubjectTopicToRandomWorld() {
        assertNull(LessonMechanicsCatalog.resolve(
            1, "Музыка", "Пение и ритм"));
    }

    @Test
    public void mapsChemistryAtomicStructureToAtomBuilder() {
        LessonMechanicsCatalog.Profile p = LessonMechanicsCatalog.resolve(
            8, "Химия", "Строение атома. Протоны и электроны");
        assertNotNull(p);
        assertEquals("chemistry", p.mode);
        assertEquals(0, p.mechanicRound);
        assertTrue(p.instruction.toLowerCase().contains("протон"));
    }
}
