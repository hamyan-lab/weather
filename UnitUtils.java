package com.example.weather;

public final class UnitUtils {
    private UnitUtils() {}

    public static double cToF(double c) { return c * 9 / 5 + 32; }
    public static double fToC(double f) { return (f - 32) * 5 / 9; }

    public static double msToKmh(double ms) { return ms * 3.6; }
    public static double msToMph(double ms) { return ms * 2.2369362921; }
}
