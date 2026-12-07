//вся физика гравитации, логика 3 миссий, сетка пространства и тд//
package com.gravity.model;

import java.util.*;

public class PhysicsEngine {
    public enum MissionState { PLAYING, WON, FAILED }

    public static class Particle {
        public double x, y, vx, vy, life = 1.0;
        public String colorHex;
        public Particle(double x, double y, double vx, double vy, String colorHex) {
            this.x = x; this.y = y; this.vx = vx; this.vy = vy; this.colorHex = colorHex;
        }
    }

    private static final Random RND = new Random();
    private final List<Body> bodies = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();
    private CollisionStrategy collisionStrategy = new CollisionStrategy.Merge();

    private double gravityG = 1.0;
    private String levelName = "Миссия 1: Грави-гольф";
    private String difficulty = "Нормальный";
    private MissionState missionState = MissionState.PLAYING;
    private String missionHint = "";

    private double missionTimer = 0, totalElapsed = 0, requiredOrbitTime = 6.0;
    private int shotsUsed = 0;
    private double launchPadX, launchPadY, portalX, portalY, portalR;
    private double minOrbitR, maxOrbitR;
    private boolean useLaunchPad, hasPortal, hasOrbitZone;

    public void loadLevel(String levelName, String difficulty) {
        this.levelName = levelName;
        this.difficulty = difficulty;
        bodies.clear();
        particles.clear();
        missionState = MissionState.PLAYING;
        missionTimer = 0; totalElapsed = 0; shotsUsed = 0;
        useLaunchPad = false; hasPortal = false; hasOrbitZone = false;

        this.gravityG = switch (difficulty) {
            case "Лёгкий" -> 0.85;
            case "Хардкор" -> 1.35;
            default -> 1.0;
        };

        switch (levelName) {
            case "Миссия 1: Грави-гольф" -> {
                missionHint = "Запусти зонд мимо звезды в зелёный Портал!";
                useLaunchPad = true; launchPadX = 100; launchPadY = 270;
                hasPortal = true; portalX = 540; portalY = 270;
                portalR = "Лёгкий".equals(difficulty) ? 32 : 25;
                bodies.add(new Body("Маяк-Звезда", Body.Type.STAR, 320, 210, 0, 0, 4500, 22, "#FFD700"));
            }
            case "Миссия 2: На орбиту" -> {
                missionHint = "Удержи спутник в зелёном кольце орбиты!";
                useLaunchPad = true; launchPadX = 205; launchPadY = 240;
                hasOrbitZone = true; minOrbitR = 55;
                maxOrbitR = "Лёгкий".equals(difficulty) ? 185 : 165;
                bodies.add(new Body("Земля", Body.Type.PLANET, 320, 240, 0, 0, 5000, 20, "#38BDF8"));
            }
            default -> { // Миссия 3: Спаси Землю
                missionHint = "Отклони красный астероид и спаси Землю (8 сек)!";
                bodies.add(new Body("Земля", Body.Type.PLANET, 490, 240, 0, 0, 400, 18, "#38BDF8"));
                double astSpeed = "Хардкор".equals(difficulty) ? 6.0 : 5.1;
                bodies.add(new Body("Астероид", Body.Type.PLANET, 70, 228, astSpeed, 0.2, 120, 12, "#F43F5E"));
            }
        }
    }

    public void update(double dt, double realDt) {
        int n = bodies.size();
        double[] ax = new double[n], ay = new double[n];

        for (int i = 0; i < n; i++) {
            Body b1 = bodies.get(i);
            for (int j = i + 1; j < n; j++) {
                Body b2 = bodies.get(j);
                double dx = b2.getX() - b1.getX(), dy = b2.getY() - b1.getY();
                double distSq = dx * dx + dy * dy + 25.0;
                double dist = Math.sqrt(distSq);
                double sign2 = (b2.getType() == Body.Type.ANTI_GRAV) ? -1.0 : 1.0;
                double sign1 = (b1.getType() == Body.Type.ANTI_GRAV) ? -1.0 : 1.0;

                double f = gravityG / distSq;
                ax[i] += sign2 * f * b2.getMass() * (dx / dist);
                ay[i] += sign2 * f * b2.getMass() * (dy / dist);
                ax[j] -= sign1 * f * b1.getMass() * (dx / dist);
                ay[j] -= sign1 * f * b1.getMass() * (dy / dist);
            }
        }

        for (int i = 0; i < n; i++) {
            Body b = bodies.get(i);
            b.setVx(b.getVx() + ax[i] * dt);
            b.setVy(b.getVy() + ay[i] * dt);
            b.setX(b.getX() + b.getVx() * dt);
            b.setY(b.getY() + b.getVy() + ay[i] * 0); // исправим на чистую формулу ниже
            b.setY(b.getY() + b.getVy() * dt);
            b.recordTrailPoint();
        }

        handleCollisions();
        updateParticles(dt);
        if (missionState == MissionState.PLAYING) {
            totalElapsed += realDt;
            checkMission(realDt);
        }
    }

    private void handleCollisions() {
        Set<Body> toRemove = new HashSet<>();
        for (int i = 0; i < bodies.size(); i++) {
            Body b1 = bodies.get(i);
            if (toRemove.contains(b1)) continue;
            for (int j = i + 1; j < bodies.size(); j++) {
                Body b2 = bodies.get(j);
                if (toRemove.contains(b2)) continue;
                double dist = Math.hypot(b2.getX() - b1.getX(), b2.getY() - b1.getY());
                double minDist = b1.getRadius() + b2.getRadius();
                if (dist < minDist && dist > 0.001) {
                    if (b1.getType() == Body.Type.BLACK_HOLE || b2.getType() == Body.Type.BLACK_HOLE) {
                        new CollisionStrategy.Merge().resolve(b1, b2, dist, minDist, toRemove, particles);
                    } else {
                        collisionStrategy.resolve(b1, b2, dist, minDist, toRemove, particles);
                    }
                }
            }
        }
        bodies.removeAll(toRemove);
    }

    private void updateParticles(double dt) {
        Iterator<Particle> it = particles.iterator();
        while (it.hasNext()) {
            Particle p = it.next();
            p.x += p.vx * dt; p.y += p.vy * dt;
            p.life -= 0.04 * dt;
            if (p.life <= 0) it.remove();
        }
    }

    private void checkMission(double realDt) {
        if ("Миссия 1: Грави-гольф".equals(levelName)) {
            for (Body b : bodies) {
                if (b.getType() == Body.Type.PROBE && Math.hypot(b.getX() - portalX, b.getY() - portalY) <= portalR + b.getRadius()) {
                    missionState = MissionState.WON;
                    spawnSparks(portalX, portalY, "#22C55E", 25, particles);
                    return;
                }
            }
        } else if ("Миссия 2: На орбиту".equals(levelName)) {
            Body earth = bodies.isEmpty() ? null : bodies.get(0);
            boolean inZone = earth != null && bodies.stream().anyMatch(b ->
                    b.getType() == Body.Type.PROBE &&
                            Math.hypot(b.getX() - earth.getX(), b.getY() - earth.getY()) >= minOrbitR &&
                            Math.hypot(b.getX() - earth.getX(), b.getY() - earth.getY()) <= maxOrbitR);
            missionTimer = inZone ? missionTimer + realDt : Math.max(0, missionTimer - realDt * 0.5);
            if (missionTimer >= requiredOrbitTime) missionState = MissionState.WON;
        } else {
            boolean earthAlive = bodies.stream().anyMatch(b -> "Земля".equals(b.getName()));
            if (!earthAlive) missionState = MissionState.FAILED;
            else if ((missionTimer += realDt) >= 8.0) missionState = MissionState.WON;
        }
    }

    //прогноз траектории рогатки, считается в модели, а не в контроллере
    public List<double[]> predictTrajectory(double startX, double startY, double vx, double vy, int steps) {
        List<double[]> pts = new ArrayList<>();
        double px = startX, py = startY, pvx = vx, pvy = vy;
        for (int s = 0; s < steps; s++) {
            double ax = 0, ay = 0;
            for (Body b : bodies) {
                double dx = b.getX() - px, dy = b.getY() - py;
                double dSq = dx * dx + dy * dy + 25.0;
                double sign = (b.getType() == Body.Type.ANTI_GRAV) ? -1.0 : 1.0;
                double f = sign * gravityG * b.getMass() / dSq;
                ax += f * dx / Math.sqrt(dSq); ay += f * dy / Math.sqrt(dSq);
            }
            pvx += ax * 0.25; pvy += ay * 0.25;
            px += pvx * 0.25; py += pvy * 0.25;
            pts.add(new double[]{px, py});
        }
        return pts;
    }

    //расчёт искривлённой сетки пространства-времени (13x10 ячеек)
    public double[][][] computeWarpedGrid(int cols, int rows, double w, double h) {
        double[][][] pts = new double[cols][rows][2];
        double stepX = w / (cols - 1), stepY = h / (rows - 1);
        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < rows; r++) {
                double ox = c * stepX, oy = r * stepY, wx = ox, wy = oy;
                for (Body b : bodies) {
                    if (b.getMass() < 120 && b.getType() != Body.Type.ANTI_GRAV) continue;
                    double dx = b.getX() - ox, dy = b.getY() - oy;
                    double d = Math.hypot(dx, dy) + 22.0;
                    double pull = Math.min(26.0, (b.getMass() * 0.05) / d);
                    if (b.getType() == Body.Type.ANTI_GRAV) pull = -pull;
                    wx += (dx / d) * pull; wy += (dy / d) * pull;
                }
                pts[c][r][0] = wx; pts[c][r][1] = wy;
            }
        }
        return pts;
    }

    public int calculateScore() {
        if (missionState != MissionState.WON) return 0;
        double mult = "Хардкор".equals(difficulty) ? 2.0 : ("Лёгкий".equals(difficulty) ? 1.0 : 1.5);
        int base = Math.max(200, 1000 - shotsUsed * 80);
        return (int) (base * mult);
    }

    public static void spawnSparks(double x, double y, String colorHex, int count, List<Particle> out) {
        for (int i = 0; i < count; i++) {
            double ang = RND.nextDouble() * Math.PI * 2, spd = 2.0 + RND.nextDouble() * 5.5;
            out.add(new Particle(x, y, Math.cos(ang) * spd, Math.sin(ang) * spd, colorHex));
        }
    }

    public void setMergeMode(boolean merge) {
        this.collisionStrategy = merge ? new CollisionStrategy.Merge() : new CollisionStrategy.Bounce();
    }

    public List<Body> getBodies() { return bodies; }
    public List<Particle> getParticles() { return particles; }
    public MissionState getMissionState() { return missionState; }
    public String getLevelName() { return levelName; }
    public String getDifficulty() { return difficulty; }
    public String getMissionHint() { return missionHint; }
    public double getMissionTimer() { return missionTimer; }
    public double getTotalElapsed() { return totalElapsed; }
    public double getRequiredOrbitTime() { return requiredOrbitTime; }
    public void setRequiredOrbitTime(double t) { this.requiredOrbitTime = t; }
    public int getShotsUsed() { return shotsUsed; }
    public void incrementShots() { shotsUsed++; }
    public boolean isUseLaunchPad() { return useLaunchPad; }
    public double getLaunchPadX() { return launchPadX; }
    public double getLaunchPadY() { return launchPadY; }
    public boolean isHasPortal() { return hasPortal; }
    public double getPortalX() { return portalX; }
    public double getPortalY() { return portalY; }
    public double getPortalR() { return portalR; }
    public boolean isHasOrbitZone() { return hasOrbitZone; }
    public double getMinOrbitR() { return minOrbitR; }
    public double getMaxOrbitR() { return maxOrbitR; }
    public void setGravityG(double g) { this.gravityG = g; }
}
