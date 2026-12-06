package com.gravity.controller;

import com.gravity.model.GameRun;
import com.gravity.repository.RunRepository;
import com.gravity.util.Navigator;
import com.gravity.util.UiHelper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.stage.FileChooser;

import java.io.BufferedWriter;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.SQLException;
import java.util.List;

public class StatsController {
    @FXML private Button backBtn, searchBtn, deleteBtn, exportBtn;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> sortBox;
    @FXML private Label summaryLabel;
    @FXML private ProgressBar exportProgress;
    @FXML private TableView<GameRun> runsTable;
    @FXML private TableColumn<GameRun, String> colPlayer, colLevel, colDiff, colWon, colDate;
    @FXML private TableColumn<GameRun, Integer> colScore, colShots;
    @FXML private TableColumn<GameRun, Double> colDuration;
    @FXML private BarChart<String, Number> statsChart;

    private final RunRepository runRepo = new RunRepository();

    @FXML
    public void initialize() {
        for (Button b : new Button[]{backBtn, searchBtn, deleteBtn, exportBtn}) UiHelper.pulseOnHover(b);

        colPlayer.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().playerName()));
        colLevel.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().levelName()));
        colDiff.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().difficulty()));
        colScore.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().score()));
        colWon.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().won() ? "Победа" : "Поражение"));
        colShots.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().shotsUsed()));
        colDuration.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().durationSec()));
        colDate.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().playedAt()));

        sortBox.getItems().addAll("Сначала новые", "Сначала лучшие (Счёт)", "По времени (Быстрые)");
        sortBox.setValue("Сначала лучшие (Счёт)");

        refreshAll();
    }

    private void refreshAll() {
        onSearch();
        loadChart();
    }

    @FXML
    private void onSearch() {
        try {
            runsTable.getItems().setAll(runRepo.searchRuns(searchField.getText(), sortBox.getValue()));
        } catch (SQLException e) {
            e.printStackTrace();
            UiHelper.showError("Ошибка БД", "Не удалось загрузить таблицу: " + e.getMessage());
        }
    }

    private void loadChart() {
        try {
            List<RunRepository.LevelStat> stats = runRepo.getLevelStats();
            statsChart.getData().clear();

            XYChart.Series<String, Number> maxSeries = new XYChart.Series<>();
            maxSeries.setName("Макс. счёт (MAX)");
            XYChart.Series<String, Number> avgSeries = new XYChart.Series<>();
            avgSeries.setName("Средний счёт (AVG)");

            int totalRuns = 0, totalWins = 0;
            for (RunRepository.LevelStat s : stats) {
                totalRuns += s.totalRuns();
                totalWins += s.wins();
                maxSeries.getData().add(new XYChart.Data<>(s.levelName(), s.maxScore()));
                avgSeries.getData().add(new XYChart.Data<>(s.levelName(), Math.round(s.avgScore())));
            }
            statsChart.getData().addAll(maxSeries, avgSeries);
            summaryLabel.setText("Всего партий: " + totalRuns + " | Побед: " + totalWins);
        } catch (SQLException e) {
            e.printStackTrace();
            UiHelper.showError("Ошибка БД", "Не удалось загрузить статистику: " + e.getMessage());
        }
    }

    @FXML
    private void onDelete() {
        GameRun selected = runsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiHelper.showError("Удаление", "Выберите строку в таблице!");
            return;
        }
        if (!UiHelper.confirm("Удаление", "Удалить запись партии #" + selected.id() + "?")) return;
        try {
            runRepo.deleteRun(selected.id());
            refreshAll();
        } catch (SQLException e) {
            e.printStackTrace();
            UiHelper.showError("Ошибка БД", e.getMessage());
        }
    }

    //фоновый экспорт в CSV с помощью javafx.concurrent.Task и ProgressBar
    @FXML
    private void onExportCsv() {
        List<GameRun> items = List.copyOf(runsTable.getItems());
        if (items.isEmpty()) {
            UiHelper.showError("Экспорт", "Таблица пуста — нечего экспортировать!");
            return;
        }

        FileChooser fc = new FileChooser();
        fc.setTitle("Сохранить статистику в CSV");
        fc.setInitialFileName("gravity_stats.csv");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV файлы", "*.csv"));
        File file = fc.showSaveDialog(exportBtn.getScene().getWindow());
        if (file == null) return;

        Task<Void> exportTask = new Task<>() {
            @Override
            protected Void call() throws Exception {
                try (BufferedWriter bw = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
                    bw.write("\uFEFFПилот;Уровень;Сложность;Счёт;Итог;Выстрелы;Время_с;Дата\n");
                    for (int i = 0; i < items.size(); i++) {
                        GameRun r = items.get(i);
                        bw.write(String.format("%s;%s;%s;%d;%s;%d;%.1f;%s\n",
                                r.playerName(), r.levelName(), r.difficulty(), r.score(),
                                r.won() ? "Победа" : "Поражение", r.shotsUsed(), r.durationSec(), r.playedAt()));
                        updateProgress(i + 1, items.size());
                    }
                }
                return null;
            }
        };

        exportProgress.setVisible(true);
        exportProgress.progressProperty().bind(exportTask.progressProperty());
        exportBtn.setDisable(true);

        exportTask.setOnSucceeded(e -> {
            exportProgress.setVisible(false);
            exportBtn.setDisable(false);
            UiHelper.showInfo("Готово", "Статистика успешно экспортирована в " + file.getName());
        });
        exportTask.setOnFailed(e -> {
            exportProgress.setVisible(false);
            exportBtn.setDisable(false);
            UiHelper.showError("Ошибка экспорта", exportTask.getException().getMessage());
        });

        Thread th = new Thread(exportTask);
        th.setDaemon(true);
        th.start();
    }

    @FXML private void onBack() { Navigator.goBack(); }
}