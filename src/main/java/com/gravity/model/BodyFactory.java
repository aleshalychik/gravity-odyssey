//создает объекты нужного типа с готовыми параметрами//
package com.gravity.model;

public class BodyFactory {

    public static Body create(Body.Type type, double x, double y, double vx, double vy,
                              double baseMass, String customColorHex) {
        return switch (type) {
            case PLANET -> new Body("Планета", Body.Type.PLANET, x, y, vx, vy,
                    baseMass, Math.max(5, Math.min(20, Math.cbrt(baseMass) * 1.1)), customColorHex);
            case STAR -> new Body("Звезда", Body.Type.STAR, x, y, vx, vy,
                    Math.max(2500, baseMass * 2), 19, "#FFD700");
            case BLACK_HOLE -> new Body("Чёрная дыра", Body.Type.BLACK_HOLE, x, y, vx, vy,
                    Math.max(4500, baseMass * 3), 15, "#A855F7");
            case ANTI_GRAV -> new Body("Антиграв", Body.Type.ANTI_GRAV, x, y, vx, vy,
                    Math.max(1500, baseMass * 1.5), 14, "#FFFFFF");
            case PROBE -> new Body("Зонд", Body.Type.PROBE, x, y, vx, vy,
                    8, 6, "#22C55E");
        };
    }
}
