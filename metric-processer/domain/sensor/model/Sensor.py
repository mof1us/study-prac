from dataclasses import dataclass
from random import uniform


@dataclass(frozen=True)
class Sensor:
    id: int
    model: str
    polling_rate: int

    def read(self) -> tuple[float, float, float]:
        """Simulated temperature (°C), relative humidity (%) and light (lx)."""
        return tuple(round(uniform(low, high), 1)
                     for low, high in [(24, 30), (52, 72), (8, 17)])
