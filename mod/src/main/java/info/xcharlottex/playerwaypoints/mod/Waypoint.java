package info.xcharlottex.playerwaypoints.mod;

/** One of your own waypoints, saved as it is. */
final class Waypoint {

    String name = "";
    String colour = "#ffffff";
    String dimension = "minecraft:overworld";
    int x;
    int y;
    int z;
    boolean shown = true;
    // where you last died, there's only ever one
    boolean death;

    // used when loading
    Waypoint() {
    }

    Waypoint(String name, String colour, String dimension, int x, int y, int z) {
        this.name = name;
        this.colour = colour;
        this.dimension = dimension;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    Place place() {
        return new Place(death ? Place.DEATH : Place.OWN, name, "", Colours.read(colour), dimension, x, y, z);
    }
}
