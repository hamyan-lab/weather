package com.example.weather;

import com.example.weather.models.CurrentResult;
import com.example.weather.models.ForecastItem;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.stage.Stage;

import java.io.InputStream;
import java.net.URL;
import java.time.LocalDateTime;
import java.util.*;

public class WeatherApp extends Application {

    // UI controls
    private TextField cityField;
    private ComboBox<String> tempUnits;
    private ComboBox<String> windUnits;
    private Button fetchBtn;

    private Label cityLabel;
    private Label timeLabel;
    private Label tempLabel;
    private Label humidityLabel;
    private Label windLabel;
    private Label descLabel;
    private ImageView iconView;

    private HBox forecastBox;
    private ListView<String> historyList;

    private WeatherService service;

    // in-memory history
    private final List<String> history = new ArrayList<>();

    @Override
    public void start(Stage stage) {
        // --- API KEY HANDLING ---
        // Option 1: pass as first program arg
        // Option 2: set env var OPENWEATHER_API_KEY
        String apiKey = getParameters().getRaw().isEmpty()
                ? System.getenv("OPENWEATHER_API_KEY")
                : getParameters().getRaw().get(0);

        if (apiKey == null || apiKey.isBlank()) {
            showErrorAndExit("Missing API key",
                    "Pass your OpenWeather API key as the first program argument,\n" +
                    "or set environment variable OPENWEATHER_API_KEY.");
            return;
        }
        service = new WeatherService(apiKey);

        // --- Top search bar ---
        cityField = new TextField();
        cityField.setPromptText("Enter city (e.g., Casablanca, Paris, New York)");

        tempUnits = new ComboBox<>();
        tempUnits.getItems().addAll("Celsius (metric)", "Fahrenheit (imperial)");
        tempUnits.getSelectionModel().select(0);

        windUnits = new ComboBox<>();
        windUnits.getItems().addAll("m/s", "km/h", "mph");
        windUnits.getSelectionModel().select(0);

        fetchBtn = new Button("Get Weather");
        fetchBtn.setDefaultButton(true);
        fetchBtn.setOnAction(e -> fetchAndDisplay());

        HBox searchBar = new HBox(10, new Label("City:"), cityField,
                new Label("Temp:"), tempUnits,
                new Label("Wind:"), windUnits,
                fetchBtn);
        searchBar.setAlignment(Pos.CENTER_LEFT);
        searchBar.setPadding(new Insets(10));

        // --- Current weather panel ---
        cityLabel = new Label("--");
        cityLabel.setFont(Font.font(22));

        timeLabel = new Label("");
        tempLabel = new Label("-- °");
        tempLabel.setFont(Font.font(36));
        humidityLabel = new Label("Humidity: --%");
        windLabel = new Label("Wind: --");
        descLabel = new Label("");

        iconView = new ImageView();
        iconView.setFitHeight(80);
        iconView.setFitWidth(80);
        iconView.setPreserveRatio(true);

        VBox currentLeft = new VBox(5, cityLabel, timeLabel, descLabel);
        VBox currentRight = new VBox(5, tempLabel, humidityLabel, windLabel);
        currentRight.setAlignment(Pos.CENTER_RIGHT);

        HBox currentTop = new HBox(15, iconView, currentLeft, new Region(), currentRight);
        HBox.setHgrow(currentTop.getChildren().get(2), Priority.ALWAYS);
        currentTop.setPadding(new Insets(10));

        // --- Forecast panel ---
        forecastBox = new HBox(10);
        forecastBox.setPadding(new Insets(10));

        TitledPane forecastPane = new TitledPane("Next 24 hours (3‑hour steps)", forecastBox);
        forecastPane.setCollapsible(false);

        // --- History panel ---
        historyList = new ListView<>();
        TitledPane historyPane = new TitledPane("Recent searches", historyList);
        historyPane.setCollapsible(false);

        // --- Layout ---
        VBox center = new VBox(8, currentTop, forecastPane);
        HBox root = new HBox(10,
                new VBox(searchBar, center),
                historyPane);
        HBox.setHgrow(center, Priority.ALWAYS);
        VBox.setVgrow(forecastBox, Priority.ALWAYS);

        // Initial dynamic background
        setDynamicBackground(root, LocalDateTime.now().getHour());

        Scene scene = new Scene(root, 980, 520);
        stage.setTitle("Weather Information App");
        stage.setScene(scene);
        stage.show();
    }

    private void fetchAndDisplay() {
        String city = cityField.getText().trim();
        if (city.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation", "Please enter a city name.");
            return;
        }
        String unitChoice = tempUnits.getSelectionModel().getSelectedItem();
        String unitsParam = unitChoice.contains("Celsius") ? "metric" : "imperial";

        fetchBtn.setDisable(true);

        // Run API calls off the UI thread
        new Thread(() -> {
            try {
                CurrentResult cur = service.fetchCurrent(city, unitsParam);
                List<ForecastItem> fc = service.fetchForecast(city, unitsParam);

                Platform.runLater(() -> {
                    applyCurrent(cur);
                    applyForecast(fc, unitsParam);
                    addToHistory(cur.city);
                    setDynamicBackground(((Scene) fetchBtn.getScene()).getRoot(), cur.time.getHour());
                });
            } catch (Exception ex) {
                Platform.runLater(() ->
                        showAlert(Alert.AlertType.ERROR, "Error fetching weather",
                                ex.getMessage()));
            } finally {
                Platform.runLater(() -> fetchBtn.setDisable(false));
            }
        }).start();
    }

    private void applyCurrent(CurrentResult cur) {
        cityLabel.setText(cur.city);
        timeLabel.setText("Local time: " + cur.time.toString());
        descLabel.setText(cur.description);

        // temperature
        String unitChoice = tempUnits.getSelectionModel().getSelectedItem();
        double t = cur.temp;
        String tUnit = unitChoice.contains("Celsius") ? "°C" : "°F";
        tempLabel.setText(String.format(Locale.US, "%.1f %s", t, tUnit));

        // humidity
        humidityLabel.setText("Humidity: " + cur.humidity + "%");

        // wind (convert on display)
        String windChoice = windUnits.getSelectionModel().getSelectedItem();
        double windBase = cur.units.equals("metric") ? cur.windSpeedBase : // m/s
                cur.windSpeedBase; // in imperial, API returns miles/hour? (OpenWeather returns m/s for metric and mph for imperial)
        double windDisplay;
        String windUnitLabel;

        if (cur.units.equals("imperial")) {
            // OpenWeather imperial returns miles/hour
            double mph = cur.windSpeedBase;
            switch (windChoice) {
                case "m/s": windDisplay = mph / 2.2369362921; windUnitLabel = "m/s"; break;
                case "km/h": windDisplay = mph * 1.609344; windUnitLabel = "km/h"; break;
                default: windDisplay = mph; windUnitLabel = "mph";
            }
        } else {
            // metric returns m/s
            double ms = cur.windSpeedBase;
            switch (windUnits.getSelectionModel().getSelectedItem()) {
                case "km/h": windDisplay = UnitUtils.msToKmh(ms); windUnitLabel = "km/h"; break;
                case "mph": windDisplay = UnitUtils.msToMph(ms); windUnitLabel = "mph"; break;
                default: windDisplay = ms; windUnitLabel = "m/s";
            }
        }
        windLabel.setText(String.format(Locale.US, "Wind: %.1f %s", windDisplay, windUnitLabel));

        // icon
        loadIcon(cur.iconCode, iconView);
    }

    private void applyForecast(List<ForecastItem> items, String unitsParam) {
        forecastBox.getChildren().clear();

        for (ForecastItem it : items) {
            VBox card = new VBox(5);
            card.setAlignment(Pos.CENTER);
            card.setPadding(new Insets(8));
            card.setPrefWidth(110);
            card.setStyle("-fx-background-color: rgba(255,255,255,0.35); -fx-background-radius: 8;");

            Label when = new Label(WeatherService.formatHour(it.when));
            when.setStyle("-fx-font-weight: bold;");

            ImageView iv = new ImageView();
            iv.setFitHeight(60); iv.setFitWidth(60); iv.setPreserveRatio(true);
            loadIcon(it.iconCode, iv);

            String tUnit = unitsParam.equals("metric") ? "°C" : "°F";
            Label temp = new Label(String.format(Locale.US, "%.0f %s", it.temp, tUnit));
            Label desc = new Label(it.description);
            desc.setWrapText(true);
            desc.setMaxWidth(100);

            card.getChildren().addAll(when, iv, temp, desc);
            forecastBox.getChildren().add(card);
        }
    }

    private void addToHistory(String city) {
        String stamp = new Date().toString();
        String entry = stamp + " — " + city;
        history.add(0, entry);
        historyList.getItems().setAll(history);
        // limit to last 20
        if (history.size() > 20) {
            history.remove(history.size() - 1);
        }
    }

    private void setDynamicBackground(javafx.scene.Parent root, int hour) {
        String gradient;
        if (hour >= 6 && hour < 17) { // day
            gradient = "linear-gradient(to bottom, #a8e6ff, #ffffff)";
        } else if (hour >= 17 && hour < 20) { // evening
            gradient = "linear-gradient(to bottom, #ffd9a8, #ffffff)";
        } else { // night
            gradient = "linear-gradient(to bottom, #0b1023, #2a2f45)";
        }
        root.setStyle("-fx-background-color: " + gradient + ";");
    }

    private void loadIcon(String iconCode, ImageView target) {
        String url = WeatherService.iconUrl(iconCode);
        new Thread(() -> {
            try (InputStream is = new URL(url).openStream()) {
                Image img = new Image(is);
                Platform.runLater(() -> target.setImage(img));
            } catch (Exception ignored) {}
        }).start();
    }

    private void showAlert(Alert.AlertType type, String title, String msg) {
        Alert a = new Alert(type, msg, ButtonType.OK);
        a.setTitle(title);
        a.setHeaderText(null);
        a.showAndWait();
    }

    private void showErrorAndExit(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        a.setTitle(title);
        a.setHeaderText(null);
        a.showAndWait();
        Platform.exit();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
