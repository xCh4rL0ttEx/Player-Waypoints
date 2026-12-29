package info.xcharlottex.playerwaypoints.mod;

/** The colours the button goes through. Any hex colour works in the file. */
enum Colours {
    RED("Red", "#ff3b3b"),
    ORANGE("Orange", "#ff9500"),
    YELLOW("Yellow", "#ffd83d"),
    GREEN("Green", "#3dff6e"),
    CYAN("Cyan", "#00e5ff"),
    BLUE("Blue", "#4d8dff"),
    PURPLE("Purple", "#d62bff"),
    PINK("Pink", "#ff7ac6"),
    WHITE("White", "#ffffff");

    final String label;
    final String hex;

    Colours(String label, String hex) {
        this.label = label;
        this.hex = hex;
    }

    /** White if it isn't a hex colour. */
    static int read(String hex) {
        if (hex == null || !hex.trim().matches("#?[0-9a-fA-F]{6}")) return 0xFFFFFFFF;
        return 0xFF000000 | Integer.parseInt(hex.trim().replace("#", ""), 16);
    }

    static String hex(int colour) {
        return String.format("#%06x", colour & 0xFFFFFF);
    }

    static String name(String hex) {
        for (Colours colour : values()) {
            if (read(colour.hex) == read(hex)) return colour.label;
        }
        return hex;
    }

    /** The one after this. A colour of their own goes to the first one. */
    static String after(String hex) {
        for (Colours colour : values()) {
            if (read(colour.hex) == read(hex)) return values()[(colour.ordinal() + 1) % values().length].hex;
        }
        return RED.hex;
    }

    /** Black on light colours and white on dark ones. */
    static int textOn(int colour) {
        int light = ((colour >> 16) & 0xFF) * 299 + ((colour >> 8) & 0xFF) * 587 + (colour & 0xFF) * 114;
        return light > 140_000 ? 0xFF000000 : 0xFFFFFFFF;
    }
}
