package info.xcharlottex.playerwaypoints.mod;

/** The sums behind the markers. No Minecraft code in here, so it can be tested. */
final class Sums {

    /** Beams further than this are drawn this far away instead, so they don't get cut off. */
    static final double FAR = 100;

    private Sums() {
    }

    /** Like 84 m or 2.3 km. */
    static String distance(double blocks) {
        if (blocks < 1000) return Math.round(blocks) + " m";
        return String.format(java.util.Locale.ROOT, "%.1f km", blocks / 1000);
    }

    /** 0 when you're next to it, going up to 1. */
    static float fade(double blocks) {
        return (float) Math.min(1, Math.max(0, (blocks - 4) / 20));
    }

    /** How much closer to draw something so it's never past FAR. */
    static double closer(double blocks) {
        return blocks > FAR ? FAR / blocks : 1;
    }

    /** The same spot in the other dimension, 8 blocks in the Overworld for each one in the Nether. */
    static int convert(int at, boolean toNether) {
        return toNether ? Math.floorDiv(at, 8) : at * 8;
    }

    /** Where a point lands on the screen from -1 to 1, or null if it's behind you. */
    static float[] onScreen(float x, float y, float w) {
        if (w <= 0.05f) return null;
        return new float[]{x / w, y / w};
    }

    /** Null if it isn't a whole number the world goes up to. */
    static Integer number(String text) {
        try {
            int number = Integer.parseInt(text.trim());
            return Math.abs((long) number) <= 30_000_000 ? number : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
