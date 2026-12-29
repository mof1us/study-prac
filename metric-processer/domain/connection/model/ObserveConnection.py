import asyncio

from domain.sensor.model.SensorData import SensorData


class ObserveConnection:
    def __init__(self) -> None:
        self.messages: asyncio.Queue[SensorData] = asyncio.Queue(maxsize=32)

    def publish(self, message: SensorData) -> None:
        # A slow client receives recent readings without blocking the other clients.
        if self.messages.full():
            self.messages.get_nowait()
        self.messages.put_nowait(message)
