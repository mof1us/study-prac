package ru.mofius.prac.domain.climate;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class MetricRangeTest {
    @Test
    void includesBothLimits() {
        var range = new MetricRange(50, 60, 70);
        assertEquals(MetricRange.Position.LOW, range.assess(49));
        assertEquals(MetricRange.Position.INSIDE, range.assess(50));
        assertEquals(MetricRange.Position.INSIDE, range.assess(70));
        assertEquals(MetricRange.Position.HIGH, range.assess(71));
    }

    @Test
    void rejectsInvalidRangeAndInput() {
        assertThrows(IllegalArgumentException.class, () -> new MetricRange(50, 40, 70));
        assertThrows(
                IllegalArgumentException.class,
                () -> new MetricRange(50, 60, 70).assess(Double.NaN));
    }
}
