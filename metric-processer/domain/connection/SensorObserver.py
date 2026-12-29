from contextlib import contextmanager

from domain.connection.model.ObserveConnection import ObserveConnection
from domain.sensor.model.SensorData import SensorData


class SensorObserver:
    def __init__(self) -> None:
        self.connections: set[ObserveConnection] = set()

    @contextmanager
    def subscribe(self):
        connection = ObserveConnection()
        self.connections.add(connection)
        try:
            yield connection.messages
        finally:
            self.connections.discard(connection)

    def publish(self, data: SensorData) -> None:
        for connection in self.connections:
            connection.publish(data)
