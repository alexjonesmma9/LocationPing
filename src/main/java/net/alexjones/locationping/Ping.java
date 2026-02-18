package net.alexjones.locationping;

public class Ping {
    public String id;
    public double x;
    public double y;
    public double z;
    public String label;
    public String dimension;
    public long expiresAt;
    public String type; // LOCATION or COORD
    public String author; // Need author for display logic

    public Ping(String id, double x, double y, double z, String label, String dimension, long expiresAt, String type, String author) {
        this.id = id;
        this.x = x;
        this.y = y;
        this.z = z;
        this.label = label;
        this.dimension = dimension;
        this.expiresAt = expiresAt;
        this.type = type;
        this.author = author;
    }
}
