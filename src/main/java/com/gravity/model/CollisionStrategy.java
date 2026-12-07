//переключает поведение удара, слияние и отскок//
package com.gravity.model;

import java.util.List;
import java.util.Set;

public interface CollisionStrategy {
    void resolve(Body b1, Body b2, double dist, double minDist,
                 Set<Body> toRemove, List<PhysicsEngine.Particle> sparks);

    // слияние планет с сохранением импульса
    class Merge implements CollisionStrategy {
        @Override
        public void resolve(Body b1, Body b2, double dist, double minDist,
                            Set<Body> toRemove, List<PhysicsEngine.Particle> sparks) {
            Body main = b1.getMass() >= b2.getMass() ? b1 : b2;
            Body minor = (main == b1) ? b2 : b1;
            double totalM = main.getMass() + minor.getMass();

            main.setVx((b1.getVx() * b1.getMass() + b2.getVx() * b2.getMass()) / totalM);
            main.setVy((b1.getVy() * b1.getMass() + b2.getVy() * b2.getMass()) / totalM);
            main.setX((b1.getX() * b1.getMass() + b2.getX() * b2.getMass()) / totalM);
            main.setY((b1.getY() * b1.getMass() + b2.getY() * b2.getMass()) / totalM);
            main.setMass(totalM);
            main.setRadius(Math.min(35, Math.cbrt(Math.pow(b1.getRadius(), 3) + Math.pow(b2.getRadius(), 3))));

            PhysicsEngine.spawnSparks((b1.getX() + b2.getX()) / 2, (b1.getY() + b2.getY()) / 2, minor.getColorHex(), 12, sparks);
            toRemove.add(minor);
        }
    }

    // упругий отскок
    class Bounce implements CollisionStrategy {
        @Override
        public void resolve(Body b1, Body b2, double dist, double minDist,
                            Set<Body> toRemove, List<PhysicsEngine.Particle> sparks) {
            double dx = b2.getX() - b1.getX(), dy = b2.getY() - b1.getY();
            double nx = dx / dist, ny = dy / dist;
            double overlap = minDist - dist;

            b1.setX(b1.getX() - nx * overlap * 0.5);
            b1.setY(b1.getY() - ny * overlap * 0.5);
            b2.setX(b2.getX() + nx * overlap * 0.5);
            b2.setY(b2.getY() + ny * overlap * 0.5);

            double velN = (b2.getVx() - b1.getVx()) * nx + (b2.getVy() - b1.getVy()) * ny;
            if (velN < 0) {
                double jImp = -1.8 * Math.max(velN, -25.0) / (1 / b1.getMass() + 1 / b2.getMass());
                b1.setVx(b1.getVx() - (jImp / b1.getMass()) * nx);
                b1.setVy(b1.getVy() - (jImp / b1.getMass()) * ny);
                b2.setVx(b2.getVx() + (jImp / b2.getMass()) * nx);
                b2.setVy(b2.getVy() + (jImp / b2.getMass()) * ny);
                if (-velN > 2.2) {
                    PhysicsEngine.spawnSparks((b1.getX() + b2.getX()) / 2, (b1.getY() + b2.getY()) / 2, "#FFFFFF", 6, sparks);
                }
            }
        }
    }
}
