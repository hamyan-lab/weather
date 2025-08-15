package com.example.weather;

import com.example.weather.models.CurrentResult;
import com.example.weather.models.ForecastItem;
import com.google.gson.*;

import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public class WeatherService {
    private final String apiKey;
    private final HttpClient http = HttpClient.newHttpClient();

    public WeatherService(String apiKey) {
        this.apiKey = Objects.requireNonNull(apiKey, "API key required");
    }

    // Fetch current weather by city
    public CurrentResult fetchCurrent(String city, String units) throws IOException, InterruptedException {
        String url = String.format(
                "https://api.openweathermap.org/data/2.5/weather?q=%s&appid=%s&units=%s",
                encode(city), apiKey, units);
        HttpRequest req = HttpRequest.newBuilder(URI.create(url)).GET().build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() != 200) {
            throw new IOException("API error " + res.statusCode() + ": " + res.body());
        }
        JsonObject root = JsonParser.parseString(res.body()).getAsJsonObject();

        String name = root.get("name").getAsString();
        JsonObject main = root.getAsJsonObject("main");
        double temp = main.get("temp").getAsDouble();
        int humidity = main.get("humidity").getAsInt();

        double windSpeed = root.getAsJsonObject("wind").has("speed")
                ? root.getAsJsonObject("wind").get("speed").getAsDouble() : 0.0;

        JsonObject weather0 = root.getAsJsonArray("weather").get(0).getAsJsonObject();
        String description = capitalize(weather0.get("description").getAsString());
        String icon = weather0.get("icon").getAsString(); // e.g., 10d

        long dt = root.get("dt").getAsLong();
        long sunrise = root.getAsJsonObject("sys").get("sunrise").getAsLong();
        long sunset = root.getAsJsonObject("sys").get("sunset").getAsLong();

        int tzOffset = root.get("timezone").getAsInt(); // seconds
        ZoneOffset offset = ZoneOffset.ofTotalSeconds(tzOffset);

        CurrentResult result = new CurrentResult();
        result.city = name;
        result.temp = temp;
        result.humidity = humidity;
        result.windSpeedBase = windSpeed; // base = API units
        result.description = description;
        result.iconCode = icon;
        result.time = Instant.ofEpochSecond(dt).atOffset(offset).toLocalDateTime();
        result.sunrise = Instant.ofEpochSecond(sunrise).atOffset(offset).toLocalDateTime();
        result.sunset  = Instant.ofEpochSecond(sunset).atOffset(offset).toLocalDateTime();
        result.offset  = offset;
        result.units   = units;
        return result;
    }

    // Fetch 5-day/3-hour forecast; returns the next 8 entries (~24 hours)
    public List<ForecastItem> fetchForecast(String city, String units) throws IOException, InterruptedException {
        String url = String.format(
                "https://api.openweathermap.org/data/2.5/forecast?q=%s&appid=%s&units=%s",
                encode(city), apiKey, units);
        HttpRequest req = HttpRequest.newBuilder(URI.create(url)).GET().build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() != 200) {
            throw new IOException("API error " + res.statusCode() + ": " + res.body());
        }

        JsonObject root = JsonParser.parseString(res.body()).getAsJsonObject();
        int tzOffset = root.getAsJsonObject("city").get("timezone").getAsInt();
        ZoneOffset offset = ZoneOffset.ofTotalSeconds(tzOffset);

        List<ForecastItem> items = new ArrayList<>();
        for (JsonElement el : root.getAsJsonArray("list")) {
            JsonObject o = el.getAsJsonObject();
            long dt = o.get("dt").getAsLong();
            double temp = o.getAsJsonObject("main").get("temp").getAsDouble();
            String desc = capitalize(o.getAsJsonArray("weather").get(0).getAsJsonObject().get("description").getAsString());
            String icon = o.getAsJsonArray("weather").get(0).getAsJsonObject().get("icon").getAsString();

            ForecastItem fi = new ForecastItem();
            fi.when = Instant.ofEpochSecond(dt).atOffset(offset).toLocalDateTime();
            fi.temp = temp;
            fi.description = desc;
            fi.iconCode = icon;
            items.add(fi);
        }
        // keep the next ~24 hours (8 x 3-hour slots)
        return items.stream().limit(8).collect(Collectors.toList());
    }

    public static String iconUrl(String iconCode) {
        return "https://openweathermap.org/img/wn/" + iconCode + "@2x.png";
    }

    public static String formatHour(LocalDateTime dt) {
        return dt.format(DateTimeFormatter.ofPattern("EEE HH:mm"));
    }

    private static String encode(String s) { return s.replace(" ", "%20"); }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0,1).toUpperCase() + s.substring(1);
    }
}
