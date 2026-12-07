//точка входа, загрузка БД, стилей, иконки, эскейп//
package com.gravity;

import com.gravity.repository.Database;
import com.gravity.util.AppSession;
import com.gravity.util.Navigator;
import com.gravity.util.UiHelper;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

public class MainApp extends Application {

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        //инициализируем БД SQLite (создаст папку data и таблицы с нуля)
        try {
            Database.getInstance();
        } catch (Exception e) {
            UiHelper.showError("Ошибка БД", e.getMessage());
        }

        Scene scene = new Scene(new StackPane(), 940, 620);
        scene.getStylesheets().add(MainApp.class.getResource("/css/style.css").toExternalForm());

        //глобальная горячая клавиша Esc: возврат назад/в меню
        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE && !"menu".equals(Navigator.getCurrentView())) {
                if (!AppSession.get().hasUnsavedChanges()
                        || UiHelper.confirm("Выход с экрана", "Прервать текущую игру и вернуться назад?")) {
                    AppSession.get().setUnsavedChanges(false);
                    Navigator.goBack();
                }
            }
        });

        stage.setTitle("Гравитационная Одиссея");
        stage.setMinWidth(880);
        stage.setMinHeight(580);
        stage.getIcons().add(createPlanetIcon());

        //подтверждение при закрытии окна крестиком
        stage.setOnCloseRequest(e -> {
            if (AppSession.get().hasUnsavedChanges()) {
                boolean ok = UiHelper.confirm("Закрытие программы",
                        "Идёт активная миссия или есть несохранённые данные. Точно выйти?");
                if (!ok) e.consume();
            }
        });

        Navigator.init(scene);
        Navigator.goHome();

        stage.setScene(scene);
        stage.show();
    }

    //генерируем аккуратную иконку планеты для окна
    private WritableImage createPlanetIcon() {
        WritableImage img = new WritableImage(32, 32);
        PixelWriter pw = img.getPixelWriter();
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                double d = Math.hypot(x - 15.5, y - 15.5);
                if (d < 10) pw.setColor(x, y, Color.web("#38BDF8"));
                else if (d < 13) pw.setColor(x, y, Color.rgb(56, 189, 248, 0.35));
            }
        }
        return img;
    }
}
