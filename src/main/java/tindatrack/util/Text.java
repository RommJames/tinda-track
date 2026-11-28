package tindatrack.util;

/** Small text helpers (kept here so the app also runs on Java 8). */
public final class Text {

    private Text() {
    }

    public static String repeat(String s, int times) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < times; i++) {
            sb.append(s);
        }
        return sb.toString();
    }
}
