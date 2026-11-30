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
    public void mapsLiteratureCompositionToInteractiveBookWorld() {
        LessonMechanicsCatalog.Profile p = LessonMechanicsCatalog.resolve(
            7, "Литература", "Сюжет и композиция произведения");
        assertNotNull(p);
        assertEquals("literature", p.mode);
        assertTrue(p.instruction.toLowerCase().contains("кульминация"));
    }

    @Test
    public void literatureWorldUsesCompositionPrompt() {
        assertTrue(GameMechanicsPanel.prompt("literature", 0).toLowerCase().contains("композицию"));
    }

    @Test
    public void mapsTatarLiteratureThemeToTextStructureWorld() {
        LessonMechanicsCatalog.Profile p = LessonMechanicsCatalog.resolve(
            5, "Татарская литература", "Татар халык әкиятләре һәм риваятьләр");
        assertNotNull(p);
        assertEquals("literature", p.mode);
    }

    @Test
    public void routesSolidGeometryTopicsOnlyToGeometryLab() {
        assertTrue(LessonMechanicsCatalog.supportsSolidGeometryPractice(
            "Геометрия", "Многогранники. Призма и пирамида"));
        assertTrue(LessonMechanicsCatalog.supportsSolidGeometryPractice(
            "Математика", "Объём тел"));
        assertFalse(LessonMechanicsCatalog.supportsSolidGeometryPractice(
            "Математика", "Сложение и вычитание"));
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
