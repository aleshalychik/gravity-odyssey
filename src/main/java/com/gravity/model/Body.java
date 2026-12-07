//модель космического объекта координаты, скорость, масса//
package com.gravity.model;

import java.util.ArrayDeque;
import java.util.Deque;

public class Body {
    public enum Type { PLANET, STAR, BLACK_HOLE, ANTI_GRAV, PROBE }

    private String name;
    private Type type;
    private double x, y, vx, vy, mass, radius;
    private String colorHex;
    private final Deque<double[]> trail = new ArrayDeque<>();
    private double lastTrailX, lastTrailY;

    public Body(String name, Type type, double x, double y, double vx, double vy,
                double mass, double radius, String colorHex) {
        this.name = name;
        this.type = type;
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
        this.mass = mass;
        this.radius = radius;
        this.colorHex = colorHex;
        this.lastTrailX = x;
        this.lastTrailY = y;
    }

    // добавляем точку в шлейф, только если тело сдвинулось минимум на 5 пикселей
    public void recordTrailPoint() {
        if (Math.hypot(x - lastTrailX, y - lastTrailY) >= 5.0) {
            trail.addLast(new double[]{x, y});
            if (trail.size() > 22) trail.removeFirst();
            lastTrailX = x;
            lastTrailY = y;
        }
    }

    public double getSpeed() { return Math.hypot(vx, vy); }

    public String getName() { return name; }
    public Type getType() { return type; }
    public double getX() { return x; }
    public void setX(double x) { this.x = x; }
    public double getY() { return y; }
    public void setY(double y) { this.y = y; }
    public double getVx() { return vx; }
    public void setVx(double vx) { this.vx = vx; }
    public double getVy() { return vy; }
    public void setVy(double vy) { this.vy = vy; }
    public double getMass() { return mass; }
    public void setMass(double mass) { this.mass = mass; }
    public double getRadius() { return radius; }
    public void setRadius(double radius) { this.radius = radius; }
    public String getColorHex() { return colorHex; }
    public Deque<double[]> getTrail() { return trail; }
}
