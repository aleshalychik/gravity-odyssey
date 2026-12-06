package com.gravity.controller;

import com.gravity.model.Player;
import com.gravity.model.Upgrade;
import com.gravity.repository.PlayerRepository;
import com.gravity.repository.UpgradeRepository;
import com.gravity.util.AppSession;
import com.gravity.util.Navigator;
import com.gravity.util.UiHelper;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.sql.SQLException;

public class ProfileController {
    @FXML private ListView<Player> playerList;
    @FXML private ListView<Upgrade> upgradeList;
    @FXML private TextField nameField;
    @FXML private Label errorLabel, selectedInfoLabel;
    @FXML private Button backBtn, toGameBtn, createBtn, selectBtn, renameBtn, deleteBtn, buyBtn;

    private final PlayerRepository playerRepo = new PlayerRepository();
    private final UpgradeRepository upgradeRepo = new UpgradeRepository();

    @FXML
    public void initialize() {
        for (Button b : new Button[]{backBtn, toGameBtn, createBtn, selectBtn, renameBtn, deleteBtn, buyBtn}) {
            UiHelper.pulseOnHover(b);
        }

        upgradeList.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Upgrade u, boolean empty) {
                super.updateItem(u, empty);
                if (empty || u == null) setText(null);
                else setText(String.format("%s [Ур. %d/%d] — %d кр.\n%s",
                        u.title(), u.currentLevel(), u.maxLevel(), u.cost(), u.description()));
            }
        });

        playerList.getSelectionModel().selectedItemProperty().addListener((obs, oldP, newP) -> {
            if (newP != null) {
                AppSession.get().setCurrentPlayer(newP);
                Navigator.applyTheme();
                refreshUpgrades();
            }
        });

        loadPlayers();
    }

    private void loadPlayers() {
        try {
            playerList.getItems().setAll(playerRepo.findAll());
            Player active = AppSession.get().getCurrentPlayer();
            if (active != null) {
                for (Player p : playerList.getItems()) {
                    if (p.getId() == active.getId()) {
                        playerList.getSelectionModel().select(p);
                        break;
                    }
                }
            }
            refreshUpgrades();
        } catch (SQLException e) {
            e.printStackTrace();
            UiHelper.showError("Ошибка БД", "Не удалось загрузить профили: " + e.getMessage());
        }
    }

    private void refreshUpgrades() {
        Player p = AppSession.get().getCurrentPlayer();
        if (p == null) {
            selectedInfoLabel.setText("Сначала выберите или создайте пилота слева");
            upgradeList.getItems().clear();
            return;
        }
        selectedInfoLabel.setText("Активный пилот: " + p.getUsername() + " | Кредиты: " + p.getCredits());
        try {
            upgradeList.getItems().setAll(upgradeRepo.findForPlayer(p.getId()));
        } catch (SQLException e) {
            e.printStackTrace();
            UiHelper.showError("Ошибка БД", "Не удалось загрузить улучшения: " + e.getMessage());
        }
    }

    @FXML
    private void onCreate() {
        String name = nameField.getText() == null ? "" : nameField.getText().trim();
        if (name.isEmpty() || name.length() > 20) {
            errorLabel.setText("Введите имя от 1 до 20 символов!");
            UiHelper.shake(nameField);
            return;
        }
        errorLabel.setText("");
        try {
            Player created = playerRepo.create(name);
            nameField.clear();
            AppSession.get().setCurrentPlayer(created);
            loadPlayers();
        } catch (SQLException e) {
            errorLabel.setText("Такой пилот уже существует!");
            UiHelper.shake(nameField);
        }
    }

    @FXML
    private void onSelect() {
        Player p = playerList.getSelectionModel().getSelectedItem();
        if (p == null) { errorLabel.setText("Выберите пилота в списке!"); return; }
        AppSession.get().setCurrentPlayer(p);
        Navigator.applyTheme();
        errorLabel.setText("");
        UiHelper.showInfo("Профиль выбран", "Добро пожаловать на борт, " + p.getUsername() + "!");
    }

    @FXML
    private void onRename() {
        Player p = playerList.getSelectionModel().getSelectedItem();
        String name = nameField.getText() == null ? "" : nameField.getText().trim();
        if (p == null) { errorLabel.setText("Выберите пилота для переименования!"); return; }
        if (name.isEmpty() || name.length() > 20) {
            errorLabel.setText("Введите новое имя (1–20 символов)!");
            UiHelper.shake(nameField);
            return;
        }
        try {
            p.setUsername(name);
            playerRepo.update(p);
            nameField.clear();
            errorLabel.setText("");
            loadPlayers();
        } catch (SQLException e) {
            errorLabel.setText("Имя уже занято!");
            UiHelper.shake(nameField);
        }
    }

    @FXML
    private void onDelete() {
        Player p = playerList.getSelectionModel().getSelectedItem();
        if (p == null) { errorLabel.setText("Выберите пилота для удаления!"); return; }
        if (!UiHelper.confirm("Удаление", "Удалить профиль «" + p.getUsername() + "» и всю его историю?")) return;
        try {
            playerRepo.delete(p.getId());
            if (AppSession.get().getCurrentPlayer() != null && AppSession.get().getCurrentPlayer().getId() == p.getId()) {
                AppSession.get().setCurrentPlayer(null);
            }
            loadPlayers();
        } catch (SQLException e) {
            e.printStackTrace();
            UiHelper.showError("Ошибка БД", e.getMessage());
        }
    }

    @FXML
    private void onBuy() {
        Player p = AppSession.get().getCurrentPlayer();
        Upgrade u = upgradeList.getSelectionModel().getSelectedItem();
        if (p == null || u == null) {
            UiHelper.showError("Внимание", "Выберите пилота и улучшение из списка!");
            return;
        }
        try {
            upgradeRepo.buyUpgrade(p, u);
            loadPlayers();
            UiHelper.showInfo("Покупка успешна!", "Улучшение «" + u.title() + "» установлено!");
        } catch (SQLException e) {
            UiHelper.showError("Нельзя купить", e.getMessage());
        }
    }

    @FXML
    private void onGoGame() {
        if (AppSession.get().getCurrentPlayer() == null) {
            errorLabel.setText("Сначала выберите или создайте пилота!");
            UiHelper.shake(nameField);
            return;
        }
        Navigator.goTo("game");
    }

    @FXML private void onBack() { Navigator.goHome(); }
}