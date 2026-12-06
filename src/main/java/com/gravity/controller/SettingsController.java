package com.gravity.controller;

import com.gravity.model.Player;
import com.gravity.repository.PlayerRepository;
import com.gravity.util.AppSession;
import com.gravity.util.Navigator;
import com.gravity.util.UiHelper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;

import java.sql.SQLException;

public class SettingsController {
    @FXML private BorderPane rootPane;
    @FXML private ComboBox<String> themeBox;
    @FXML private CheckBox animCheck;
    @FXML private Button backBtn, saveBtn;

    private final PlayerRepository playerRepo = new PlayerRepository();

    @FXML
    public void initialize() {
        UiHelper.pulseOnHover(backBtn);
        UiHelper.pulseOnHover(saveBtn);

        themeBox.getItems().addAll("Тёмная (Космос)", "Светлая");
        themeBox.setValue("light".equals(AppSession.get().getTheme()) ? "Светлая" : "Тёмная (Космос)");
        animCheck.setSelected(AppSession.get().isAnimationsEnabled());

        //горячая клавиша Ctrl + S для сохранения настроек
        rootPane.setOnKeyPressed(e -> {
            if (e.isControlDown() && e.getCode() == KeyCode.S) onSave();
        });
    }

    @FXML
    private void onSave() {
        String theme = "Светлая".equals(themeBox.getValue()) ? "light" : "dark";
        boolean anim = animCheck.isSelected();

        AppSession.get().setTheme(theme);
        AppSession.get().setAnimationsEnabled(anim);
        Navigator.applyTheme();

        Player p = AppSession.get().getCurrentPlayer();
        if (p != null) {
            try {
                playerRepo.update(p);
                UiHelper.showInfo("Сохранено", "Настройки сохранены в профиль «" + p.getUsername() + "»!");
            } catch (SQLException e) {
                e.printStackTrace();
                UiHelper.showError("Ошибка БД", "Не удалось сохранить настройки: " + e.getMessage());
            }
        } else {
            UiHelper.showInfo("Применено", "Настройки применены (чтобы сохранить в БД, выберите профиль).");
        }
    }

    @FXML private void onBack() { Navigator.goBack(); }
}