package ru.znanie.next;

import org.junit.Test;
import static org.junit.Assert.*;

public class TatarCurriculumSeparationTest {
    @Test public void gradeFiveAndSixLiteratureHaveLiteraryTopicsNotGrammarTopics() {
        for (int grade : new int[]{5, 6}) {
            String[] language = CurriculumCatalog.topics(grade, "Татарский язык");
            String[] literature = CurriculumCatalog.topics(grade, "Татарская литература");
            assertEquals(6, language.length);
            assertEquals(6, literature.length);
            assertNotEquals(language[0], literature[0]);
            assertFalse(literature[0].toLowerCase().contains("сүз төзелеше"));
            assertFalse(literature[0].toLowerCase().contains("грамматик"));
            for (String topic : literature) {
                assertFalse(topic.toLowerCase().contains("грамматик"));
                assertFalse(topic.toLowerCase().contains("фигыль"));
            }
        }
    }
}
