from dataclasses import asdict, dataclass
from datetime import datetime, timezone
from math import isfinite

from domain.sensor.model.Sensor import Sensor


def classify(value: float, lower: float, upper: float) -> str:
    if not all(map(isfinite, (value, lower, upper))) or lower > upper:
        raise ValueError("Invalid measurement or interval")
    if value < lower:
        return "LOW"
    if value > upper:
        return "HIGH"
    return "INSIDE"


@dataclass(frozen=True)
class SensorData:
    sensorId: int
    model: str
    measuredAt: str
    temperature: float
    humidity: float
    light: float

    @classmethod
    def capture(cls, sensor: Sensor):
        temp, humidity, light = sensor.read()
        for value, lower, upper in [(temp, -50, 80), (humidity, 0, 100), (light, 0, 200000)]:
            if classify(value, lower, upper) != "INSIDE":
                raise ValueError("Measurement outside physical limits")
        return cls(sensor.id, sensor.model, datetime.now(timezone.utc).isoformat(),
                   temp, humidity, light)

    def packet(self) -> dict:
        return asdict(self)
