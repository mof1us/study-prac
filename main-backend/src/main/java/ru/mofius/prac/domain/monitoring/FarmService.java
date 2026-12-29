package ru.mofius.prac.domain.monitoring;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

@Service
public class FarmService {
    public static final ZoneId FARM_ZONE = ZoneId.of("Europe/Moscow");
    private final DatabaseClient db;

    public FarmService(DatabaseClient db) {
        this.db = db;
    }

    public static LocalDate today() {
        return LocalDate.now(FARM_ZONE);
    }

    public List<Map<String, Object>> flock(String query) {
        return db.sql(
                        """
                        SELECT * FROM bird_overview WHERE strpos(lower(name),lower(:q)) > 0
                            OR id::text = :q ORDER BY id DESC
                        """)
                .bind("q", query.strip())
                .fetch()
                .all()
                .collectList()
                .block();
    }

    public Map<String, Object> bird(long id) {
        return db.sql("SELECT * FROM bird_overview WHERE id=:id")
                .bind("id", id)
                .fetch()
                .one()
                .blockOptional()
                .orElseThrow(
                        () ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND, "Птица не найдена"));
    }

    public List<Map<String, Object>> types() {
        return db.sql("SELECT id,title FROM bird_type ORDER BY id DESC")
                .fetch()
                .all()
                .collectList()
                .block();
    }

    public List<Map<String, Object>> sensors() {
        return db.sql("SELECT id, model FROM sensor ORDER BY id")
                .fetch()
                .all()
                .collectList()
                .block();
    }

    public long register(String name, LocalDate hatch, long type, long sensor) {
        String label = name.strip();
        if (label.isEmpty() || label.length() > 255)
            throw new IllegalArgumentException("Введите имя или метку до 255 символов.");
        if (hatch.isAfter(today()))
            throw new IllegalArgumentException("Дата вывода не может быть в будущем.");
        return db.sql(
                        """
                        INSERT INTO bird(name,hatched_on,bird_type,sensor_id)
                        SELECT :name,:hatch,t.id,s.id FROM bird_type t CROSS JOIN sensor s
                        WHERE t.id=:type AND s.id=:sensor RETURNING id
                        """)
                .bind("name", label)
                .bind("hatch", hatch)
                .bind("type", type)
                .bind("sensor", sensor)
                .map((row, meta) -> row.get("id", Long.class))
                .one()
                .blockOptional()
                .orElseThrow(
                        () ->
                                new IllegalArgumentException(
                                        "Выберите существующие профиль и секцию."));
    }

    public void completeRegistration(long id, LocalDate hatch, long type, long sensor) {
        if (hatch.isAfter(today()))
            throw new IllegalArgumentException("Дата вывода не может быть в будущем.");
        long changed =
                db.sql(
                                """
                                UPDATE bird b SET hatched_on=:hatch, sensor_id=s.id, bird_type=t.id
                                FROM sensor s, bird_type t
                                WHERE b.id=:id AND (b.hatched_on IS NULL OR b.sensor_id IS NULL)
                                  AND s.id=:sensor AND t.id=:type
                                  AND NOT EXISTS (SELECT 1 FROM weighing w WHERE w.bird_id=b.id AND w.weighed_on < :hatch)
                                """)
                        .bind("id", id)
                        .bind("hatch", hatch)
                        .bind("sensor", sensor)
                        .bind("type", type)
                        .fetch()
                        .rowsUpdated()
                        .block();
        if (changed == 0)
            throw new IllegalArgumentException(
                    "Проверьте реквизиты и дату первого взвешивания или обновите карточку.");
    }

    public void weigh(long id, LocalDate date, int grams) {
        Map<String, Object> bird = bird(id);
        LocalDate hatch = (LocalDate) bird.get("hatched_on");
        if (hatch == null) throw new IllegalArgumentException("Сначала укажите дату вывода птицы.");
        if (grams <= 0) throw new IllegalArgumentException("Масса должна быть больше нуля.");
        if (date.isAfter(today()) || date.isBefore(hatch))
            throw new IllegalArgumentException(
                    "Проверьте дату взвешивания относительно даты вывода и сегодняшнего дня.");
        try {
            db.sql("INSERT INTO weighing(bird_id,weighed_on,grams) VALUES(:id,:date,:grams)")
                    .bind("id", id)
                    .bind("date", date)
                    .bind("grams", grams)
                    .fetch()
                    .rowsUpdated()
                    .block();
        } catch (DuplicateKeyException duplicate) {
            throw new IllegalArgumentException("За эту дату уже записано взвешивание.");
        }
    }

    public record Weight(LocalDate day, int grams, Integer gain) {}

    public List<Weight> weights(long id) {
        return db.sql(
                        """
                        SELECT weighed_on,grams,grams-lag(grams) OVER (ORDER BY weighed_on) AS gain
                        FROM weighing WHERE bird_id=:id ORDER BY weighed_on
                        """)
                .bind("id", id)
                .map(
                        (r, m) ->
                                new Weight(
                                        r.get("weighed_on", LocalDate.class),
                                        r.get("grams", Integer.class),
                                        r.get("gain", Integer.class)))
                .all()
                .collectList()
                .block();
    }
}
