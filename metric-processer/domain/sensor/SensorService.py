import asyncio
from pathlib import Path

import yaml

from domain.connection.SensorObserver import SensorObserver
from domain.sensor.model.Sensor import Sensor
from domain.sensor.model.SensorData import SensorData


def read_config(path: Path) -> list[Sensor]:
    with path.open(encoding="utf-8") as file:
        entries = yaml.safe_load(file)["sensors"]
    sensors = [Sensor(row["id"], row["sensor-model"], row["polling-rate"])
               for row in entries.values()]
    if not sensors or len({s.id for s in sensors}) != len(sensors):
        raise ValueError("Configure at least one sensor with a unique id")
    for sensor in sensors:
        if (type(sensor.id) is not int or sensor.id <= 0 or
                type(sensor.polling_rate) is not int or sensor.polling_rate <= 0 or
                not isinstance(sensor.model, str) or not 1 <= len(sensor.model.strip()) <= 100):
            raise ValueError("Invalid sensor id, model or polling interval")
    return sensors


async def poll(sensor: Sensor, observer: SensorObserver) -> None:
    while True:
        observer.publish(SensorData.capture(sensor))
        await asyncio.sleep(sensor.polling_rate / 1000)
