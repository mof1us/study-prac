package ru.mofius.prac.integrations.sensors;

import jakarta.annotation.PreDestroy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;

import reactor.core.Disposable;
import reactor.core.publisher.Mono;

import ru.mofius.prac.integrations.ws.ReactiveWebSocketClient;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.time.Instant;
import java.time.OffsetDateTime;

@Component
@ConditionalOnProperty(name = "farm.sensors-enabled", havingValue = "true", matchIfMissing = true)
public class SensorsReader implements CommandLineRunner {
    private final Logger log = LoggerFactory.getLogger(getClass());
    private final ReactiveWebSocketClient client;
    private final DatabaseClient db;
    private final ObjectMapper json;
    private final URI uri;
    private Disposable subscription;

    public SensorsReader(
            ReactiveWebSocketClient client,
            DatabaseClient db,
            ObjectMapper json,
            @Value("${farm.sensors-url}") URI uri) {
        this.client = client;
        this.db = db;
        this.json = json;
        this.uri = uri;
    }

    public record Reading(
            Long sensorId,
            String model,
            OffsetDateTime measuredAt,
            Double temperature,
            Double humidity,
            Double light) {
        boolean valid() {
            return sensorId != null
                    && sensorId > 0
                    && model != null
                    && !model.isBlank()
                    && model.length() <= 100
                    && measuredAt != null
                    && !measuredAt.toInstant().isAfter(Instant.now().plusSeconds(5))
                    && within(temperature, -50, 80)
                    && within(humidity, 0, 100)
                    && within(light, 0, 200000);
        }

        private static boolean within(Double value, double lower, double upper) {
            return value != null && value >= lower && value <= upper;
        }
    }

    @Override
    public void run(String... args) {
        subscription = client.listen(uri, this::store).subscribe();
    }

    Mono<Void> store(String payload) {
        Reading r;
        try {
            r = json.readValue(payload, Reading.class);
        } catch (JacksonException invalid) {
            log.warn("Датчик передал нечитаемое сообщение");
            return Mono.empty();
        }
        if (r == null || !r.valid()) {
            log.warn("Датчик передал некорректное измерение");
            return Mono.empty();
        }
        return db.sql(
                        """
                        WITH source AS (
                            INSERT INTO sensor(id,model) VALUES (:id,:model)
                            ON CONFLICT(id) DO UPDATE SET model=EXCLUDED.model RETURNING id
                        )
                        INSERT INTO sensor_reading(sensor_id,measured_at,temperature,humidity,light)
                        SELECT id,:at,:temp,:hum,:light FROM source
                        ON CONFLICT(sensor_id,measured_at) DO NOTHING
                        """)
                .bind("id", r.sensorId())
                .bind("model", r.model())
                .bind("at", r.measuredAt())
                .bind("temp", r.temperature())
                .bind("hum", r.humidity())
                .bind("light", r.light())
                .fetch()
                .rowsUpdated()
                .then();
    }

    @PreDestroy
    void stop() {
        if (subscription != null) subscription.dispose();
    }
}
