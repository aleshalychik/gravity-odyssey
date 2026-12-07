//переключает 5 экранов внутри одного окна с анимацией//
package com.gravity.util;

import javafx.animation.FadeTransition;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.util.Duration;

import java.util.ArrayDeque;
import java.util.Deque;

public class Navigator {
    private static Scene scene;
    private static final Deque<String> history = new ArrayDeque<>();
    private static String currentView = "menu";

    public static void init(Scene mainScene) {
        scene = mainScene;
    }

    public static void goTo(String viewName) {
        if (!viewName.equals(currentView)) {
            history.push(currentView);
        }
        loadView(viewName);
    }

    public static void goBack() {
        String prev = history.isEmpty() ? "menu" : history.pop();
        loadView(prev);
    }

    public static void goHome() {
        history.clear();
        loadView("menu");
    }

    private static void loadView(String viewName) {
        try {
            FXMLLoader loader = new FXMLLoader(Navigator.class.getResource("/view/" + viewName + ".fxml"));
            Parent root = loader.load();
            currentView = viewName;
            scene.setRoot(root);
            applyTheme();

            //анимация 4: плавное появление экрана (FadeTransition)
            if (AppSession.get().isAnimationsEnabled()) {
                FadeTransition fade = new FadeTransition(Duration.millis(280), root);
                fade.setFromValue(0.0);
                fade.setToValue(1.0);
                fade.play();
            }
        } catch (Exception e) {
            e.printStackTrace();
            UiHelper.showError("Ошибка навигации", "Не удалось открыть экран: " + viewName);
        }
    }

    public static void applyTheme() {
        if (scene == null || scene.getRoot() == null) return;
        scene.getRoot().getStyleClass().remove("light-theme");
        if ("light".equals(AppSession.get().getTheme())) {
            scene.getRoot().getStyleClass().add("light-theme");
        }
    }

    public static String getCurrentView() {
        return currentView;
    }
}
