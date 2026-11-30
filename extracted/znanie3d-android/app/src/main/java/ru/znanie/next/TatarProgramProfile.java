package ru.znanie.next;

/** Persisted choice of the learner's Tatar-language teaching language. */
public final class TatarProgramProfile {
    public static final String KEY = "tatar_program_variant";
    public static final String NATIVE_RUSSIAN = "native_ru";
    /** Kept for reading profiles created by older app versions. */
    public static final String STATE_LANGUAGE = "state";
    public static final String NATIVE_TATAR = "native_tt";

    private TatarProgramProfile() {}

    public static String label(String value) {
        if (NATIVE_TATAR.equals(value)) return "Обучение полностью на татарском языке";
        return "Объяснения и обучение на русском языке";
    }

    public static String displaySubject(String subject, String variant) {
        boolean literature = subject != null &&
            (subject.toLowerCase(java.util.Locale.ROOT).contains("литератур") ||
             subject.toLowerCase(java.util.Locale.ROOT).contains("чтение"));
        if (literature) {
            if (NATIVE_TATAR.equals(variant)) return "Татарская литература • обучение на татарском";
            return "Литературное чтение на родном татарском";
        }
        if (NATIVE_TATAR.equals(variant)) return "Татарский язык • обучение полностью на татарском";
        return "Татарский язык • объяснения на русском";
    }

    public static String[] values() {
        return new String[]{NATIVE_RUSSIAN, NATIVE_TATAR};
    }

    public static String[] labels() {
        return new String[]{
            "Русский вариант — объяснения и обучение на русском",
            "Татарский вариант — полностью на татарском"
        };
    }

    public static int indexOf(String value) {
        String[] all = values();
        for (int i = 0; i < all.length; i++) if (all[i].equals(value) || (STATE_LANGUAGE.equals(value) && NATIVE_TATAR.equals(all[i]))) return i;
        return 0;
    }
}
