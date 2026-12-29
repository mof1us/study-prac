CREATE TABLE sensor (
    id bigint PRIMARY KEY CHECK (id > 0),
    model varchar(100) NOT NULL
);
INSERT INTO sensor VALUES (1, 'Сенсор 1'), (2, 'Сенсор 2');

-- Date of hatch is unknown for previously registered birds.
ALTER TABLE bird ADD COLUMN hatched_on date,
                 ADD COLUMN sensor_id bigint REFERENCES sensor(id);
ALTER TABLE grow_stage ADD COLUMN from_day integer CHECK (from_day >= 0);
CREATE UNIQUE INDEX stage_age_idx ON grow_stage (bird_type, from_day);
WITH new_type AS (
    INSERT INTO bird_type(title) VALUES ('Бройлер · учебный профиль') RETURNING id
)
INSERT INTO grow_stage(stage_title, from_day, bird_type,
                       minimum_temperature, target_temperature, maximum_temperature,
                       minimum_humidity, target_humidity, maximum_humidity,
                       minimum_light, target_light, maximum_light)
SELECT v.title, v.age, t.id, v.tmin,v.t,v.tmax,v.hmin,v.h,v.hmax,v.lmin,v.l,v.lmax
FROM new_type t CROSS JOIN (VALUES
    ('Старт', 0, 29,31,33, 55,65,75, 30,35,40),
    ('Рост', 8, 24,26,28, 50,60,70, 5,10,15),
    ('Финиш', 22, 19,21,23, 50,60,70, 5,10,15)
) v(title,age,tmin,t,tmax,hmin,h,hmax,lmin,l,lmax);

CREATE TABLE weighing (
    bird_id bigint REFERENCES bird(id) NOT NULL,
    weighed_on date NOT NULL,
    grams integer NOT NULL CHECK (grams > 0),
    PRIMARY KEY (bird_id, weighed_on)
);
CREATE TABLE sensor_reading (
    sensor_id bigint REFERENCES sensor(id) NOT NULL,
    measured_at timestamptz NOT NULL,
    temperature double precision NOT NULL CHECK (temperature BETWEEN -50 AND 80),
    humidity double precision NOT NULL CHECK (humidity BETWEEN 0 AND 100),
    light double precision NOT NULL CHECK (light BETWEEN 0 AND 200000),
    PRIMARY KEY (sensor_id, measured_at)
);
CREATE VIEW bird_overview AS
SELECT b.id, b.name, b.hatched_on, b.sensor_id, t.title AS type_name,
       (CURRENT_TIMESTAMP AT TIME ZONE 'Europe/Moscow')::date - b.hatched_on AS age,
       s.id AS stage_id, s.stage_title, w.grams, w.weighed_on
FROM bird b JOIN bird_type t ON t.id=b.bird_type
LEFT JOIN LATERAL (
    SELECT id, stage_title FROM grow_stage WHERE bird_type=b.bird_type
    AND from_day <= (CURRENT_TIMESTAMP AT TIME ZONE 'Europe/Moscow')::date - b.hatched_on
    ORDER BY from_day DESC LIMIT 1
) s ON true
LEFT JOIN LATERAL (
    SELECT grams, weighed_on FROM weighing WHERE bird_id=b.id ORDER BY weighed_on DESC LIMIT 1
) w ON true;
