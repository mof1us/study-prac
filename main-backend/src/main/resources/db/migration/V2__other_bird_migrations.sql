CREATE TABLE bird_type(
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title VARCHAR(255)
);

ALTER TABLE bird
ADD COLUMN  bird_type
BIGINT NOT NULL REFERENCES bird_type(id);

CREATE TABLE grow_stage(
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    stage_title VARCHAR(255) NOT NULL,
    target_light NUMERIC NOT NULL,
    minimum_light NUMERIC NOT NULL,
    maximum_light NUMERIC NOT NULL,

    target_humidity NUMERIC NOT NULL,
    minimum_humidity NUMERIC NOT NULL,
    maximum_humidity NUMERIC NOT NULL,

    target_temperature NUMERIC NOT NULL,
    minimum_temperature NUMERIC NOT NULL,
    maximum_temperature NUMERIC NOT NULL,

    next_stage BIGINT REFERENCES grow_stage(id),
    bird_type BIGINT NOT NULL REFERENCES bird_type(id)
);