package com.gravity.controller;

import com.gravity.model.*;
import com.gravity.repository.RunRepository;
import com.gravity.repository.UpgradeRepository;
import com.gravity.util.AppSession;
import com.gravity.util.Navigator;
import com.gravity.util.UiHelper;
import javafx.animation.AnimationTimer;
import javafx.animation.ScaleTransition;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.paint.Color;
import javafx.util.Duration;

import java.sql.SQLException;
import java.util.List;
import java.util.Random;

public class GameController {
    @FXML private BorderPane rootPane;
    @FXML private Button backBtn, restartBtn;
    @FXML private ToggleButton pauseBtn, tPlanet, tStar, tBH, tAnti;
    @FXML private ComboBox<String> levelBox, diffBox;
    @FXML private Label statusLabel, massLabel, missionInfoLabel, upgradeInfoLabel;
    @FXML private Slider massSlider;
    @FXML private ColorPicker colorPicker;
    @FXML private CheckBox gridCheck, mergeCheck, trailCheck;
    @FXML private Canvas canvas;

    private final PhysicsEngine engine = new PhysicsEngine();
    private final RunRepository runRepo = new RunRepository();
    private final UpgradeRepository upgradeRepo = new UpgradeRepository();
    private final ToggleGroup toolGroup = new ToggleGroup();
    private final double[][] stars = new double[90][3];

    private Body.Type activeTool = Body.Type.PLANET;
    private AnimationTimer timer;
    private boolean paused = false, isDragging = false, runSaved = false;
    private double dragStartX, dragStartY, dragCurrX, dragCurrY, animPhase = 0;
    private double slingMultiplier = 1.0;

    @FXML
    public void initialize() {
        Random r = new Random(7);
        for (int i = 0; i < stars.length; i++) {
            stars[i] = new double[]{r.nextDouble() * 640, r.nextDouble() * 480, 0.7 + r.nextDouble() * 1.5};
        }

        UiHelper.pulseOnHover(backBtn);
        UiHelper.pulseOnHover(restartBtn);
        colorPicker.setValue(Color.CYAN);
        massSlider.valueProperty().addListener((o, ov, nv) -> massLabel.setText("Масса объекта: " + nv.intValue()));

        for (ToggleButton tb : new ToggleButton[]{tPlanet, tStar, tBH, tAnti}) tb.setToggleGroup(toolGroup);
        tPlanet.setSelected(true);

        levelBox.getItems().addAll("Миссия 1: Грави-гольф", "Миссия 2: На орбиту", "Миссия 3: Спаси Землю");
        diffBox.getItems().addAll("Лёгкий", "Нормальный", "Хардкор");
        levelBox.setValue("Миссия 1: Грави-гольф");
        diffBox.setValue("Нормальный");

        loadPlayerUpgrades();
        setupCanvasInput();
        setupHotkeys();
        startLevel();

        timer = new AnimationTimer() {
            long lastNano = 0;
            @Override
            public void handle(long now) {
                if (lastNano == 0) { lastNano = now; return; }
                double realDt = Math.min((now - lastNano) / 1e9, 0.05);
                lastNano = now;
                animPhase += realDt * 2.5;

                if (!paused) engine.update(realDt * 15.0, realDt);
                checkEndOfRun();
                render();
            }
        };
        timer.start();

        //останавливаем игровой цикл, когда уходим с экрана игры
        canvas.sceneProperty().addListener((obs, oldS, newS) -> {
            if (newS == null && timer != null) timer.stop();
        });
    }

    private void loadPlayerUpgrades() {
        Player p = AppSession.get().getCurrentPlayer();
        if (p == null) return;
        statusLabel.setText(p.getUsername() + " | Кредиты: " + p.getCredits());

        int slingLvl = 0, shieldLvl = 0;
        boolean hasBH = false, hasAnti = false;
        try {
            for (Upgrade u : upgradeRepo.findForPlayer(p.getId())) {
                switch (u.code()) {
                    case "SLING_POWER" -> slingLvl = u.currentLevel();
                    case "SHIELD" -> shieldLvl = u.currentLevel();
                    case "UNLOCK_BH" -> hasBH = u.currentLevel() > 0;
                    case "UNLOCK_ANTI" -> hasAnti = u.currentLevel() > 0;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        slingMultiplier = 1.0 + slingLvl * 0.25;
        engine.setRequiredOrbitTime(Math.max(3.5, 6.0 - shieldLvl));
        tBH.setDisable(!hasBH);
        tAnti.setDisable(!hasAnti);
        upgradeInfoLabel.setText(String.format("Бонусы: Рогатка x%.2f | Удержание орбиты: %.1fс",
                slingMultiplier, engine.getRequiredOrbitTime()));
    }

    private void startLevel() {
        paused = false;
        pauseBtn.setSelected(false);
        pauseBtn.setText("⏸ Пауза");
        runSaved = false;
        AppSession.get().setUnsavedChanges(true);

        engine.loadLevel(levelBox.getValue(), diffBox.getValue());
        engine.setMergeMode(mergeCheck.isSelected());
        missionInfoLabel.setText(engine.getMissionHint());

        boolean padMode = engine.isUseLaunchPad();
        tPlanet.setDisable(padMode);
        tStar.setDisable(padMode);
        if (padMode) {
            tBH.setDisable(true);
            tAnti.setDisable(true);
        } else {
            loadPlayerUpgrades();
        }
    }

    private void checkEndOfRun() {
        if (runSaved || engine.getMissionState() == PhysicsEngine.MissionState.PLAYING) return;
        runSaved = true;
        AppSession.get().setUnsavedChanges(false);

        boolean won = engine.getMissionState() == PhysicsEngine.MissionState.WON;
        int score = engine.calculateScore();
        Player p = AppSession.get().getCurrentPlayer();
        if (p != null) {
            try {
                runRepo.saveRunAndReward(p, engine.getLevelName(), engine.getDifficulty(),
                        score, won, engine.getShotsUsed(), engine.getTotalElapsed());
                statusLabel.setText(p.getUsername() + " | Кредиты: " + p.getCredits());
                if (AppSession.get().isAnimationsEnabled()) {
                    ScaleTransition st = new ScaleTransition(Duration.millis(220), statusLabel);
                    st.setFromX(1.0); st.setFromY(1.0); st.setToX(1.18); st.setToY(1.18);
                    st.setAutoReverse(true); st.setCycleCount(2); st.play();
                }
            } catch (SQLException e) {
                e.printStackTrace();
                UiHelper.showError("Ошибка БД", "Не удалось сохранить партию: " + e.getMessage());
            }
        }
    }

    private void setupCanvasInput() {
        canvas.setOnMousePressed(e -> {
            dragStartX = e.getX(); dragStartY = e.getY();
            dragCurrX = e.getX(); dragCurrY = e.getY();
            isDragging = true;
        });
        canvas.setOnMouseDragged(e -> { dragCurrX = e.getX(); dragCurrY = e.getY(); });
        canvas.setOnMouseReleased(e -> {
            if (!isDragging) return;
            isDragging = false;
            if (Math.hypot(dragCurrX - dragStartX, dragCurrY - dragStartY) < 6) return;

            double vx = (dragStartX - dragCurrX) * 0.08 * slingMultiplier;
            double vy = (dragStartY - dragCurrY) * 0.08 * slingMultiplier;
            if (engine.isUseLaunchPad()) {
                engine.getBodies().add(BodyFactory.create(Body.Type.PROBE,
                        engine.getLaunchPadX(), engine.getLaunchPadY(), vx, vy, 8, "#22C55E"));
            } else {
                String hex = String.format("#%02X%02X%02X",
                        (int) (colorPicker.getValue().getRed() * 255),
                        (int) (colorPicker.getValue().getGreen() * 255),
                        (int) (colorPicker.getValue().getBlue() * 255));
                engine.getBodies().add(BodyFactory.create(activeTool, dragStartX, dragStartY,
                        vx, vy, massSlider.getValue(), hex));
            }
            engine.incrementShots();
        });
    }

    private void setupHotkeys() {
        rootPane.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.SPACE) { pauseBtn.fire(); e.consume(); }
            else if (e.getCode() == KeyCode.R) { startLevel(); e.consume(); }
        });
    }

    private void render() {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        double w = canvas.getWidth(), h = canvas.getHeight();

        gc.setFill(Color.web("#060812"));
        gc.fillRect(0, 0, w, h);

        gc.setFill(Color.rgb(255, 255, 255, 0.45));
        for (double[] s : stars) gc.fillOval(s[0], s[1], s[2], s[2]);

        //искривлённая сетка пространства-времени (13x10)
        if (gridCheck.isSelected()) {
            double[][][] pts = engine.computeWarpedGrid(13, 10, w, h);
            gc.setStroke(Color.rgb(56, 189, 248, 0.16));
            gc.setLineWidth(0.9);
            for (int c = 0; c < 13; c++) {
                for (int r = 0; r < 10; r++) {
                    if (c + 1 < 13) gc.strokeLine(pts[c][r][0], pts[c][r][1], pts[c + 1][r][0], pts[c + 1][r][1]);
                    if (r + 1 < 10) gc.strokeLine(pts[c][r][0], pts[c][r][1], pts[c][r + 1][0], pts[c][r + 1][1]);
                }
            }
        }

        //зоны миссий (Портал / Орбита / Пуск)
        if (engine.isHasPortal()) {
            double px = engine.getPortalX(), py = engine.getPortalY(), pr = engine.getPortalR();
            gc.setStroke(Color.LIME); gc.setLineWidth(2.5);
            gc.setLineDashes(6, 5); gc.setLineDashOffset(animPhase * 15);
            gc.strokeOval(px - pr, py - pr, pr * 2, pr * 2);
            gc.setLineDashes(null); gc.setLineDashOffset(0);
            gc.setGlobalAlpha(0.18); gc.setFill(Color.LIME);
            gc.fillOval(px - pr, py - pr, pr * 2, pr * 2);
            gc.setGlobalAlpha(1.0); gc.fillText("ПОРТАЛ", px - 22, py - pr - 6);
        }
        if (engine.isHasOrbitZone() && !engine.getBodies().isEmpty()) {
            Body earth = engine.getBodies().get(0);
            gc.setStroke(Color.rgb(34, 197, 94, 0.45)); gc.setLineWidth(1.5); gc.setLineDashes(6, 6);
            double r1 = engine.getMinOrbitR(), r2 = engine.getMaxOrbitR();
            gc.strokeOval(earth.getX() - r1, earth.getY() - r1, r1 * 2, r1 * 2);
            gc.strokeOval(earth.getX() - r2, earth.getY() - r2, r2 * 2, r2 * 2);
            gc.setLineDashes(null);
        }
        if (engine.isUseLaunchPad()) {
            gc.setStroke(Color.CYAN); gc.setLineWidth(1.5);
            gc.strokeOval(engine.getLaunchPadX() - 10, engine.getLaunchPadY() - 10, 20, 20);
            gc.setFill(Color.CYAN); gc.fillText("ПУСК", engine.getLaunchPadX() - 14, engine.getLaunchPadY() + 22);
        }

        //быстрые шлейфы через globalAlpha
        if (trailCheck.isSelected()) {
            for (Body b : engine.getBodies()) {
                gc.setStroke(Color.web(b.getColorHex()));
                int i = 0, n = b.getTrail().size();
                double[] prev = null;
                for (double[] pt : b.getTrail()) {
                    if (prev != null) {
                        gc.setGlobalAlpha(0.15 + 0.55 * i / n);
                        gc.setLineWidth(Math.max(1.0, b.getRadius() * 0.3 * i / n));
                        gc.strokeLine(prev[0], prev[1], pt[0], pt[1]);
                    }
                    prev = pt; i++;
                }
            }
            gc.setGlobalAlpha(1.0);
        }

        //быстрая отрисовка светящихся тел (2 круга вместо медленного градиента)
        for (Body b : engine.getBodies()) {
            double x = b.getX(), y = b.getY(), rad = b.getRadius();
            Color col = Color.web(b.getColorHex());

            if (b.getType() == Body.Type.BLACK_HOLE) {
                gc.setGlobalAlpha(0.45); gc.setFill(Color.MEDIUMPURPLE);
                gc.fillOval(x - rad * 1.7, y - rad * 1.7, rad * 3.4, rad * 3.4);
                gc.setGlobalAlpha(1.0); gc.setStroke(Color.ORANGE); gc.setLineWidth(2);
                gc.strokeOval(x - rad * 1.15, y - rad * 1.15, rad * 2.3, rad * 2.3);
                gc.setFill(Color.BLACK); gc.fillOval(x - rad, y - rad, rad * 2, rad * 2);
            } else if (b.getType() == Body.Type.ANTI_GRAV) {
                gc.setStroke(Color.WHITE); gc.setLineWidth(1.5); gc.setLineDashes(4, 4);
                double pr = rad * (1.35 + 0.2 * Math.sin(animPhase * 3));
                gc.strokeOval(x - pr, y - pr, pr * 2, pr * 2);
                gc.setLineDashes(null);
                gc.setFill(Color.WHITE); gc.fillOval(x - rad, y - rad, rad * 2, rad * 2);
            } else {
                gc.setGlobalAlpha(0.28); gc.setFill(col);
                gc.fillOval(x - rad * 1.7, y - rad * 1.7, rad * 3.4, rad * 3.4);
                gc.setGlobalAlpha(1.0);
                gc.fillOval(x - rad, y - rad, rad * 2, rad * 2);
            }
        }

        for (PhysicsEngine.Particle p : engine.getParticles()) {
            gc.setGlobalAlpha(Math.max(0, p.life));
            gc.setFill(Color.web(p.colorHex));
            gc.fillOval(p.x, p.y, 3, 3);
        }
        gc.setGlobalAlpha(1.0);

        //рогатка и прогноз траектории
        if (isDragging && Math.hypot(dragCurrX - dragStartX, dragCurrY - dragStartY) >= 6) {
            gc.setStroke(Color.YELLOW); gc.setLineWidth(1.5);
            gc.strokeLine(dragStartX, dragStartY, dragCurrX, dragCurrY);

            double sx = engine.isUseLaunchPad() ? engine.getLaunchPadX() : dragStartX;
            double sy = engine.isUseLaunchPad() ? engine.getLaunchPadY() : dragStartY;
            double vx = (dragStartX - dragCurrX) * 0.08 * slingMultiplier;
            double vy = (dragStartY - dragCurrY) * 0.08 * slingMultiplier;
            List<double[]> traj = engine.predictTrajectory(sx, sy, vx, vy, 50);

            gc.setStroke(Color.rgb(56, 189, 248, 0.8)); gc.setLineDashes(5, 5);
            double px = sx, py = sy;
            for (double[] pt : traj) {
                gc.strokeLine(px, py, pt[0], pt[1]);
                px = pt[0]; py = pt[1];
            }
            gc.setLineDashes(null);
        }

        //HUD и плашка победы/поражения
        gc.setFill(Color.GOLD);
        String timerInfo = "Миссия 2: На орбиту".equals(engine.getLevelName())
                ? String.format("Орбита: %.1f / %.1f с", engine.getMissionTimer(), engine.getRequiredOrbitTime())
                : ("Миссия 3: Спаси Землю".equals(engine.getLevelName())
                ? String.format("Выживание: %.1f / 8.0 с", engine.getMissionTimer())
                : "Выстрелов: " + engine.getShotsUsed());
        gc.fillText(timerInfo + "  |  Пробел — Пауза, R — Рестарт", 12, 22);

        if (engine.getMissionState() != PhysicsEngine.MissionState.PLAYING) {
            boolean won = engine.getMissionState() == PhysicsEngine.MissionState.WON;
            gc.setFill(Color.rgb(10, 15, 30, 0.88));
            gc.fillRoundRect(w / 2 - 140, h / 2 - 42, 280, 84, 14, 14);
            gc.setStroke(won ? Color.LIME : Color.CRIMSON); gc.setLineWidth(2);
            gc.strokeRoundRect(w / 2 - 140, h / 2 - 42, 280, 84, 14, 14);
            gc.setFill(won ? Color.LIME : Color.CRIMSON);
            gc.fillText(won ? "🏆 ПОБЕДА! Счёт: " + engine.calculateScore() : "💥 ЗЕМЛЯ ПОГИБЛА!", w / 2 - 75, h / 2 - 8);
            gc.setFill(Color.WHITE);
            gc.fillText("Нажми «↻ Рестарт» или смени уровень", w / 2 - 115, h / 2 + 18);
        }
    }

    @FXML private void onLevelOrDiffChanged() { startLevel(); }
    @FXML private void onRestart() { startLevel(); }
    @FXML private void onMergeToggle() { engine.setMergeMode(mergeCheck.isSelected()); }

    @FXML
    private void onTogglePause() {
        paused = pauseBtn.isSelected();
        pauseBtn.setText(paused ? "▶ Пуск" : "⏸ Пауза");
    }

    @FXML
    private void onToolSelected() {
        if (toolGroup.getSelectedToggle() == null) tPlanet.setSelected(true);
        if (tStar.isSelected()) activeTool = Body.Type.STAR;
        else if (tBH.isSelected()) activeTool = Body.Type.BLACK_HOLE;
        else if (tAnti.isSelected()) activeTool = Body.Type.ANTI_GRAV;
        else activeTool = Body.Type.PLANET;
    }

    @FXML
    private void onBack() {
        if (!AppSession.get().hasUnsavedChanges()
                || UiHelper.confirm("Выход в меню", "Прервать текущую миссию и вернуться в меню?")) {
            AppSession.get().setUnsavedChanges(false);
            if (timer != null) timer.stop();
            Navigator.goHome();
        }
    }
}