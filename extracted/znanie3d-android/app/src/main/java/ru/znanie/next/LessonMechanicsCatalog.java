package ru.znanie.next;

import java.util.Locale;

/**
 * Explicit allow-list connecting curriculum topics to existing interactive mechanics.
 * A null result means no topic-faithful mechanic is available yet.
 */
public final class LessonMechanicsCatalog {
    private LessonMechanicsCatalog() {}

    public static final class Profile {
        public final String mode;
        public final int mechanicRound;
        public final String title;
        public final String instruction;

        private Profile(String mode, int mechanicRound, String title, String instruction) {
            this.mode = mode;
            this.mechanicRound = mechanicRound;
            this.title = title;
            this.instruction = instruction;
        }
    }

    public static boolean supportsSolidGeometryPractice(String subject, String topic) {
        if (subject == null || topic == null) return false;
        String s = subject.toLowerCase(Locale.ROOT);
        String t = topic.toLowerCase(Locale.ROOT);
        return (s.contains("геометр") || s.contains("математ")) &&
                (t.contains("многогран") || t.contains("параллелепипед") || t.contains("призм") ||
                 t.contains("пирамид") || t.contains("объём тел") || t.contains("объем тел") ||
                 t.contains("сфер") || t.contains("цилиндр") || t.contains("конус"));
    }

    public static Profile resolve(int grade, String subject, String topic) {
        if (grade < 1 || grade > 11 || subject == null || topic == null) return null;
        String s = subject.toLowerCase(Locale.ROOT);
        String t = topic.toLowerCase(Locale.ROOT);

        if (s.equals("русский язык") &&
                (t.contains("корень") || t.contains("состав слова") || t.contains("словообраз"))) {
            return new Profile("language", 2,
                    "3D-практика • корень слова",
                    "Собери корень из букв и проверь, какие части образуют слово. Объясни, почему выбранная часть является корнем.");
        }
        if (s.contains("литератур") &&
                (t.contains("сюжет") || t.contains("компози") || t.contains("геро") ||
                 t.contains("тема") || t.contains("идея") || t.contains("жанр") ||
                 t.contains("әсәр") || t.contains("әкият") || t.contains("хикәя"))) {
            return new Profile("literature", 0,
                    "Книжная лаборатория • композиция произведения",
                    "Восстанови последовательность композиции: экспозиция, завязка, развитие действия, кульминация и развязка. Затем примени эту схему к изучаемому произведению.");
        }
        if (s.contains("хими")) {
            if (t.contains("атом") || t.contains("строение вещества") ||
                    t.contains("электрон") || t.contains("протон") ||
                    t.contains("периодическ")) {
                return new Profile("chemistry", 0,
                        "Химическая лаборатория • строение атома",
                        "Собери модель атома: выставь правильное число протонов и электронов. Проверь порядковый номер элемента и электрический заряд атома.");
            }
        }
        if (s.contains("физика")) {
            if (t.contains("колеб") || t.contains("маят")) {
                return new Profile("science", 0,
                        "Физический опыт • колебания и период",
                        "Настрой длину нити маятника, запусти колебания и сравни период. В выводе укажи, как длина влияет на период.");
            }
            if (t.contains("электрическ") && (t.contains("ток") || t.contains("цеп"))) {
                return new Profile("science", 1,
                        "Физический опыт • электрическая цепь",
                        "Измени напряжение и замкни цепь. Проследи, при каких условиях загорается лампа.");
            }
            if (t.contains("наклонн") || t.contains("плоскост")) {
                return new Profile("science", 2,
                        "Физический опыт • наклонная плоскость",
                        "Измени угол наклона и наблюдай движение тела. Объясни, почему составляющая силы вдоль плоскости меняется.");
            }
        }
        if (s.contains("биолог")) {
            if (t.contains("клетк") || t.contains("органоид")) {
                return new Profile("biology", 0,
                        "3D-лаборатория • строение клетки",
                        "Перетащи ядро, митохондрию и рибосому к соответствующим зонам клетки и назови функцию каждой структуры.");
            }
            if (t.contains("фотосинтез") || t.contains("хлоропласт")) {
                return new Profile("biology", 1,
                        "3D-лаборатория • растительная клетка",
                        "Найди клеточную стенку, вакуоль и хлоропласт. Объясни роль хлоропласта в фотосинтезе.");
            }
        }
        if (s.contains("географ")) {
            if (t.contains("координат") || t.contains("земля как планета") || t.contains("экватор")) {
                return new Profile("geography", 0,
                        "Глобус • экватор и полушария",
                        "Найди экватор на модели Земли. Покажи, как он разделяет планету на Северное и Южное полушария.");
            }
            if (t.contains("материк") || t.contains("африк")) {
                return new Profile("geography", 1,
                        "Глобус • материки",
                        "Найди Африку на схематической карте и определи её положение относительно экватора.");
            }
            if (t.contains("океан") || t.contains("гидросфер")) {
                return new Profile("geography", 2,
                        "Глобус • Мировой океан",
                        "Найди Тихий океан на модели и сравни его положение с материками.");
            }
        }
        if (s.contains("истор")) {
            if (t.contains("древний восток") || t.contains("древний египет") || t.contains("хронолог") || t.contains("временная шкала")) {
                return new Profile("history", 0,
                        "Машина времени • древняя история",
                        "Расставь исторические эпохи от древнейших к более поздним и объясни порядок по датам.");
            }
            if (t.contains("росси") || t.contains("средневек")) {
                return new Profile("history", 1,
                        "Машина времени • история России",
                        "Восстанови хронологию ключевых событий истории России, сравнивая даты.");
            }
            if (t.contains("xx век") || t.contains("вторая мировая") || t.contains("совет")) {
                return new Profile("history", 2,
                        "Машина времени • XX век",
                        "Расположи события XX века по времени и объясни, какие события произошли раньше.");
            }
        }
        if (s.contains("информ")) {
            if (t.contains("алгоритм") || t.contains("исполнител") ||
                    t.contains("программирован") || t.contains("цикл")) {
                return new Profile("informatics", 0,
                        "Робот • алгоритм и маршрут",
                        "Составь последовательность команд, запусти робота и проверь, достиг ли он цели без столкновения с препятствием.");
            }
        }
        return null;
    }
}
