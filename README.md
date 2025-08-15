# Weather Information App (JavaFX + OpenWeatherMap)

A Java desktop GUI app that fetches and displays real-time weather conditions and a short-term forecast.

## Features

- **Current Weather:** temperature, humidity, wind speed, and weather description.
- **Forecast:** next 24 hours in 3-hour intervals, with icons.
- **Icons:** uses OpenWeatherMap condition icons.
- **Unit Conversion:** temperature (°C ↔ °F), wind speed (m/s ↔ km/h ↔ mph).
- **Search History:** recent cities with timestamps.
- **Dynamic Backgrounds:** day, evening, and night gradients.
- **Error Handling:** invalid city names, API errors, and network issues are handled gracefully.

---

## Requirements

- **Java 17** or later (JDK)
- **Maven 3.8+**
- **Internet connection**
- **OpenWeatherMap API Key** (free from https://openweathermap.org/api)

---

## Run (Maven)

```bash
# Option A: pass API key as argument
mvn javafx:run -Dexec.args="YOUR_OPENWEATHER_API_KEY"

# Option B: use environment variable
# macOS/Linux
export OPENWEATHER_API_KEY=YOUR_OPENWEATHER_API_KEY
mvn javafx:run

# Windows (PowerShell)
$env:OPENWEATHER_API_KEY="YOUR_OPENWEATHER_API_KEY"
mvn javafx:run
```

If you open the project in **IntelliJ/Eclipse/VS Code**, just set the run argument to your API key or set the environment variable above.

---

## How to Use

1. Enter a city name (e.g., `Casablanca` or `New York, US`).
2. Select **Temperature Unit** (Celsius or Fahrenheit).
3. Select **Wind Speed Unit** (m/s, km/h, mph).
4. Click **Get Weather**.
5. View current conditions, 24‑hour forecast, and the search history.

---

## Technical Notes

- Endpoints used:
  - `https://api.openweathermap.org/data/2.5/weather`
  - `https://api.openweathermap.org/data/2.5/forecast`
- Units:
  - `metric` → °C and m/s
  - `imperial` → °F and mph
- Icons are loaded from `https://openweathermap.org/img/wn/{icon}@2x.png`.
- Network calls run off the JavaFX UI thread to keep the app responsive.

---

## Screenshot

A sample placeholder screenshot is included at `screenshot.png`. Replace it with your own after running.

---

## License

Educational use. Modify and reuse freely.
