//всплывающие окна и 3 анимации//
package com.gravity.util;

import javafx.animation.*;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ButtonType;
import javafx.util.Duration;

public class UiHelper {

    public static void showError(String title, String message) {
        Alert a = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        a.setTitle(title);
        a.setHeaderText(null);
        a.showAndWait();
    }

    public static void showInfo(String title, String message) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        a.setTitle(title);
        a.setHeaderText(null);
        a.showAndWait();
    }

    public static boolean confirm(String title, String message) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES, ButtonType.NO);
        a.setTitle(title);
        a.setHeaderText(null);
        return a.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    //анимация 1: плавное увеличение кнопок при наведении
    public static void pulseOnHover(ButtonBase btn) {
        btn.setOnMouseEntered(e -> {
            if (!AppSession.get().isAnimationsEnabled()) return;
            ScaleTransition st = new ScaleTransition(Duration.millis(120), btn);
            st.setToX(1.04); st.setToY(1.04); st.play();
        });
        btn.setOnMouseExited(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(120), btn);
            st.setToX(1.0); st.setToY(1.0); st.play();
        });
    }

    //анимация 2: «встряхивание» поля при ошибке ввода
    public static void shake(Node node) {
        if (!AppSession.get().isAnimationsEnabled()) return;
        TranslateTransition tt = new TranslateTransition(Duration.millis(55), node);
        tt.setFromX(0);
        tt.setByX(8);
        tt.setCycleCount(4);
        tt.setAutoReverse(true);
        tt.setOnFinished(e -> node.setTranslateX(0));
        tt.play();
    }

    //анимация 3: плавное вращение логотипа-планеты
    public static void spinSlowly(Node node) {
        if (!AppSession.get().isAnimationsEnabled()) return;
        RotateTransition rt = new RotateTransition(Duration.seconds(18), node);
        rt.setByAngle(360);
        rt.setCycleCount(Animation.INDEFINITE);
        rt.setInterpolator(Interpolator.LINEAR);
        rt.play();
    }
}
