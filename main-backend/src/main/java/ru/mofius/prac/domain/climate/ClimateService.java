package ru.mofius.prac.domain.climate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Service;

import ru.mofius.prac.domain.monitoring.FarmService;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class ClimateService {
    public enum Metric {
        TEMPERATURE("temperature", "Температура", "°C", -50, 80),
        HUMIDITY("humidity", "Влажность", "%", 0, 100),
        LIGHT("light", "Освещённость", "лк", 0, 200000);
        public final String column, title, unit;
        final double lower, upper;

        Metric(String column, String title, String unit, double lower, double upper) {
            this.column = column;
            this.title = title;
            this.unit = unit;
            this.lower = lower;
            this.upper = upper;
        }
    }

    private final DatabaseClient db;
    private final Duration freshness;

    public ClimateService(DatabaseClient db, @Value("${farm.stale-seconds}") long seconds) {
        this.db = db;
        if (seconds <= 0)
            throw new IllegalArgumentException("Порог давности должен быть положительным.");
        this.freshness = Duration.ofSeconds(seconds);
    }

    public record Measurement(
            Metric metric, MetricRange range, Double actual, MetricRange.Position position) {}

    public record Assessment(
            List<Measurement> values, boolean fresh, String time, List<Sample> history,
            long staleSeconds) {}

    public record Stage(long id, String type, String title, int day, List<Measurement> values) {}

    public record Sample(OffsetDateTime at, double temperature, double humidity, double light) {
        public String time() {
            return at.atZoneSameInstant(FarmService.FARM_ZONE)
                    .format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss"));
        }

        double value(Metric metric) {
            return switch (metric) {
                case TEMPERATURE -> temperature;
                case HUMIDITY -> humidity;
                case LIGHT -> light;
            };
        }
    }

    public List<Sample> samples(Long sensor, int limit) {
        if (sensor == null) return List.of();
        return db.sql(
                        """
                        SELECT measured_at, temperature, humidity, light FROM sensor_reading
                        WHERE sensor_id=:id ORDER BY measured_at DESC LIMIT :count
                        """)
                .bind("id", sensor)
                .bind("count", limit)
                .map(
                        (r, m) ->
                                new Sample(
                                        r.get("measured_at", OffsetDateTime.class),
                                        r.get("temperature", Double.class),
                                        r.get("humidity", Double.class),
                                        r.get("light", Double.class)))
                .all()
                .collectList()
                .block();
    }

    public boolean fresh(Sample sample) {
        return sample != null && !sample.at().toInstant().isBefore(Instant.now().minus(freshness));
    }

    private List<Measurement> values(Map<String, Object> stage, Sample sample) {
        List<Measurement> values = new ArrayList<>();
        boolean current = fresh(sample);
        for (Metric m : Metric.values()) {
            MetricRange range =
                    stage.isEmpty()
                            ? null
                            : new MetricRange(
                                    number(stage, "minimum_", m),
                                    number(stage, "target_", m),
                                    number(stage, "maximum_", m));
            Double actual = sample == null ? null : sample.value(m);
            values.add(
                    new Measurement(
                            m,
                            range,
                            actual,
                            current && range != null ? range.assess(actual) : null));
        }
        return values;
    }

    private double number(Map<String, Object> row, String prefix, Metric metric) {
        return ((Number) row.get(prefix + metric.column)).doubleValue();
    }

    public Assessment assess(Long stageId, Long sensor) {
        var stage =
                stageId == null
                        ? Map.<String, Object>of()
                        : db.sql("SELECT * FROM grow_stage WHERE id=:id")
                                .bind("id", stageId)
                                .fetch()
                                .one()
                                .blockOptional()
                                .orElse(Map.of());
        var latest = samples(sensor, 30);
        Sample sample = latest.isEmpty() ? null : latest.getFirst();
        return new Assessment(
                values(stage, sample),
                fresh(sample),
                sample == null ? null : sample.time(),
                latest.reversed(),
                freshness.toSeconds());
    }

    public List<Stage> stages() {
        return db.sql(
                        """
                        SELECT s.*, t.title FROM grow_stage s JOIN bird_type t ON t.id=s.bird_type
                        WHERE from_day IS NOT NULL ORDER BY t.id,s.from_day
                        """)
                .fetch()
                .all()
                .map(
                        row ->
                                new Stage(
                                        (Long) row.get("id"),
                                        (String) row.get("title"),
                                        (String) row.get("stage_title"),
                                        (Integer) row.get("from_day"),
                                        values(row, null)))
                .collectList()
                .block();
    }

    public void update(long stage, Metric metric, MetricRange range) {
        if (range.minimum() < metric.lower || range.maximum() > metric.upper)
            throw new IllegalArgumentException(
                    "Диапазон выходит за физические пределы показателя.");
        // Column names come exclusively from the closed Metric enum.
        String sql =
                "UPDATE grow_stage SET minimum_%1$s=:min,target_%1$s=:goal,maximum_%1$s=:max WHERE"
                    + " id=:id";
        long changed =
                db.sql(sql.formatted(metric.column))
                        .bind("min", range.minimum())
                        .bind("goal", range.target())
                        .bind("max", range.maximum())
                        .bind("id", stage)
                        .fetch()
                        .rowsUpdated()
                        .block();
        if (changed == 0) throw new IllegalArgumentException("Этап выращивания не найден.");
    }
}
