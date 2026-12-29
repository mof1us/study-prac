import unittest
from domain.sensor.model.SensorData import classify


class SensorTest(unittest.TestCase):
    def test_inclusive_range(self):
        for value, expected in [(49, "LOW"), (50, "INSIDE"), (70, "INSIDE"), (71, "HIGH")]:
            with self.subTest(value=value):
                self.assertEqual(expected, classify(value, 50, 70))

    def test_impossible_range(self):
        with self.assertRaises(ValueError):
            classify(float("nan"), 50, 70)
        with self.assertRaises(ValueError):
            classify(60, 70, 50)


class ReferenceTest(unittest.TestCase):
    def test_stage_boundaries(self):
        from domain.sensor.reference import select_stage
        for day, expected in [(0, 0), (7, 0), (8, 8), (21, 8), (22, 22)]:
            self.assertEqual(select_stage(day, [22, 0, 8]), expected)

    def test_out_of_order_weights(self):
        from datetime import date
        from domain.sensor.reference import growth_history
        weights = {date(2026, 11, 17): 44, date(2026, 12, 1): 486,
                   date(2026, 11, 24): 188, date(2026, 11, 29): 390}
        self.assertEqual([row[2] for row in growth_history(weights)], [None, 144, 202, 96])
