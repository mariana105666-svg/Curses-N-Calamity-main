package radon.jujutsu_kaisen.client;

public class ClientBloodClotHandler {
    private static float clot;
    private static float max = 100.0F;

    public static void set(float value, float maximum) {
        clot = value;
        max = maximum <= 0.0F ? 100.0F : maximum;
    }

    public static float get() {
        return clot;
    }

    public static float getMax() {
        return max;
    }

    public static float ratio() {
        return max <= 0.0F ? 0.0F : clot / max;
    }
}
