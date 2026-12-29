"""Procedural reference for verifying the results shown by the Java application."""
from datetime import date
from collections.abc import Iterable


def select_stage(age: int, starts: Iterable[int]) -> int | None:
    return max((day for day in starts if 0 <= day <= age), default=None)


def growth_history(weights: dict[date, int]) -> list[tuple[date, int, int | None]]:
    history = []
    previous = None
    for day, grams in sorted(weights.items()):
        if grams <= 0:
            raise ValueError("Mass must be positive")
        gain = None if previous is None else grams - previous
        history.append((day, grams, gain))
        previous = grams
    return history
