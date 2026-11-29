package ru.znanie.next;

/** Persisted choice of the learner's Tatar-language curriculum model. */
public final class TatarProgramProfile {
    public static final String KEY = "tatar_program_variant";
    public static final String NATIVE_RUSSIAN = "native_ru";
    public static final String STATE_LANGUAGE = "state";
    public static final String NATIVE_TATAR = "native_tt";

    private TatarProgramProfile() {}

    public static String label(String value) {
        if (STATE_LANGUAGE.equals(value)) return "Государственный татарский язык РТ";
        if (NATIVE_TATAR.equals(value)) return "Родной татарский • обучение на татарском";
        return "Родной татарский • обучение преимущественно на русском";
    }


    public static String displaySubject(String subject, String variant) {
        boolean literature = subject != null &&
            (subject.toLowerCase(java.util.Locale.ROOT).contains("литератур") ||
             subject.toLowerCase(java.util.Locale.ROOT).contains("чтение"));
        if (literature) {
            if (STATE_LANGUAGE.equals(variant)) return "Татарская литература • государственный курс";
            if (NATIVE_TATAR.equals(variant)) return "Татарская литература • обучение на татарском";
            return "Литературное чтение на родном татарском";
        }
        if (STATE_LANGUAGE.equals(variant)) return "Государственный татарский язык РТ";
        if (NATIVE_TATAR.equals(variant)) return "Родной татарский язык • обучение на татарском";
        return "Родной татарский язык • обучение на русском";
    }

    public static String[] values() {
        return new String[]{NATIVE_RUSSIAN, STATE_LANGUAGE, NATIVE_TATAR};
    }

    public static String[] labels() {
        return new String[]{
            "Татарский как родной • обучение преимущественно на русском",
            "Татарский как государственный язык Республики Татарстан",
            "Обучение на татарском языке • татарский как родной"
        };
    }

    public static int indexOf(String value) {
        String[] all = values();
        for (int i = 0; i < all.length; i++) if (all[i].equals(value)) return i;
        return 0;
    }
}
