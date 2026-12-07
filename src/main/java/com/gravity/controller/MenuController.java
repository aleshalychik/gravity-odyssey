//связывают кнопки из fxml с моделью и базой данных//
package com.gravity.controller;

import com.gravity.model.Player;
import com.gravity.util.AppSession;
import com.gravity.util.Navigator;
import com.gravity.util.UiHelper;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

public class MenuController {
    @FXML private StackPane logoPane;
    @FXML private Label playerStatusLabel;
    @FXML private Button playBtn, profileBtn, statsBtn, settingsBtn, exitBtn;

    @FXML
    public void initialize() {
        UiHelper.spinSlowly(logoPane);
        for (Button b : new Button[]{playBtn, profileBtn, statsBtn, settingsBtn, exitBtn}) {
            UiHelper.pulseOnHover(b);
        }
        Player p = AppSession.get().getCurrentPlayer();
        if (p != null) {
            playerStatusLabel.setText("Пилот: " + p.getUsername() + " | Кредиты: " + p.getCredits() + " | XP: " + p.getXp());
        } else {
            playerStatusLabel.setText("Пилот не выбран — нажмите «Профиль» или «Играть»");
        }
    }

    @FXML
    private void onPlay() {
        if (AppSession.get().getCurrentPlayer() == null) {
            UiHelper.showInfo("Выбор профиля", "Сначала создайте или выберите профиль пилота!");
            Navigator.goTo("profile");
        } else {
            Navigator.goTo("game");
        }
    }

    @FXML private void onProfile() { Navigator.goTo("profile"); }
    @FXML private void onStats() { Navigator.goTo("stats"); }
    @FXML private void onSettings() { Navigator.goTo("settings"); }

    @FXML
    private void onExit() {
        if (!AppSession.get().hasUnsavedChanges() || UiHelper.confirm("Выход", "Закрыть игру?")) {
            Platform.exit();
        }
    }
}
