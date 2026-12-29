package ru.mofius.prac.domain.climate;

public record MetricRange(double minimum, double target, double maximum) {
    public MetricRange {
        if (!Double.isFinite(minimum)
                || !Double.isFinite(maximum)
                || !Double.isFinite(target)
                || minimum > target
                || target > maximum)
            throw new IllegalArgumentException(
                    "Цель должна находиться между нижней и верхней границами.");
    }

    public enum Position {
        LOW("Ниже диапазона"),
        INSIDE("В диапазоне"),
        HIGH("Выше диапазона");
        public final String label;

        Position(String label) {
            this.label = label;
        }
    }

    public Position assess(double value) {
        if (!Double.isFinite(value))
            throw new IllegalArgumentException("Требуется конечное число.");
        if (value < minimum) return Position.LOW;
        if (value > maximum) return Position.HIGH;
        return Position.INSIDE;
    }
}
