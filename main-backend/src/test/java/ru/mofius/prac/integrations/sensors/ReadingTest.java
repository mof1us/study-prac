package ru.mofius.prac.integrations.sensors;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

class ReadingTest {
    @Test
    void rejectsOutOfRangeMissingAndFutureValues() {
        var now = OffsetDateTime.now();
        assertTrue(new SensorsReader.Reading(1L, "Датчик", now, 25., 60., 10.).valid());
        assertFalse(new SensorsReader.Reading(1L, "Датчик", now, 25., 101., 10.).valid());
        assertFalse(new SensorsReader.Reading(1L, "Датчик", now, null, 60., 10.).valid());
        assertFalse(
                new SensorsReader.Reading(1L, "Датчик", now.plusHours(1), 25., 60., 10.).valid());
    }
}
