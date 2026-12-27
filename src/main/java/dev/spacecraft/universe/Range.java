package dev.spacecraft.universe;

public record Range(double min, double max) {
    public double lerp(double t) {
        return min + (max - min) * t;
    }

    public boolean contains(double v) {
        return v >= min && v <= max;
    }

    public double clamp(double v) {
        return Math.max(min, Math.min(max, v));
    }
}
