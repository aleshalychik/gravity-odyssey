package com.gravity.model;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class PhysicsEngineTest {

    @Test
    void factoryCreatesBlackHoleWithHeavyMass() {
        Body bh = BodyFactory.create(Body.Type.BLACK_HOLE, 100, 100, 0, 0, 500, "#000000");
        assertEquals(Body.Type.BLACK_HOLE, bh.getType());
        assertTrue(bh.getMass() >= 4500);
    }

    @Test
    void gravityAttractsTwoBodies() {
        PhysicsEngine engine = new PhysicsEngine();
        Body star = BodyFactory.create(Body.Type.STAR, 200, 240, 0, 0, 3000, "#FFD700");
        Body planet = BodyFactory.create(Body.Type.PLANET, 350, 240, 0, 0, 50, "#38BDF8");
        engine.getBodies().addAll(List.of(star, planet));

        double before = Math.hypot(planet.getX() - star.getX(), planet.getY() - star.getY());
        engine.update(0.5, 0.03);
        double after = Math.hypot(planet.getX() - star.getX(), planet.getY() - star.getY());

        assertTrue(after < before, "Гравитация должна притягивать планету к звезде");
    }

    @Test
    void antiGravityRepelsPlanet() {
        PhysicsEngine engine = new PhysicsEngine();
        Body anti = BodyFactory.create(Body.Type.ANTI_GRAV, 200, 240, 0, 0, 2000, "#FFFFFF");
        Body planet = BodyFactory.create(Body.Type.PLANET, 300, 240, 0, 0, 50, "#38BDF8");
        engine.getBodies().addAll(List.of(anti, planet));

        double before = Math.hypot(planet.getX() - anti.getX(), planet.getY() - anti.getY());
        engine.update(0.5, 0.03);
        double after = Math.hypot(planet.getX() - anti.getX(), planet.getY() - anti.getY());

        assertTrue(after > before, "Антигравитация должна отталкивать планету");
    }

    @Test
    void mergeStrategyCombinesCollidingBodies() {
        PhysicsEngine engine = new PhysicsEngine();
        engine.setMergeMode(true);
        Body p1 = BodyFactory.create(Body.Type.PLANET, 100, 100, 1, 0, 100, "#38BDF8");
        Body p2 = BodyFactory.create(Body.Type.PLANET, 105, 100, -1, 0, 150, "#F43F5E");
        engine.getBodies().addAll(List.of(p1, p2));

        engine.update(0.2, 0.016);

        assertEquals(1, engine.getBodies().size());
        assertEquals(250.0, engine.getBodies().get(0).getMass(), 0.01);
    }

    @Test
    void mission1WinsWhenProbeHitsPortal() {
        PhysicsEngine engine = new PhysicsEngine();
        engine.loadLevel("Миссия 1: Грави-гольф", "Нормальный");
        Body probe = BodyFactory.create(Body.Type.PROBE, engine.getPortalX(), engine.getPortalY(), 0, 0, 8, "#22C55E");
        engine.getBodies().add(probe);

        engine.update(0.1, 0.016);

        assertEquals(PhysicsEngine.MissionState.WON, engine.getMissionState());
        assertTrue(engine.calculateScore() > 0);
    }
}