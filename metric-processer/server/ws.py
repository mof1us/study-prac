import asyncio
from contextlib import asynccontextmanager
from pathlib import Path

from fastapi import FastAPI, WebSocket, WebSocketDisconnect

from domain.connection.SensorObserver import SensorObserver
from domain.sensor.SensorService import poll, read_config


def create_app(config: Path) -> FastAPI:
    observer = SensorObserver()

    @asynccontextmanager
    async def lifespan(app):
        async with asyncio.TaskGroup() as group:
            workers = [group.create_task(poll(sensor, observer)) for sensor in read_config(config)]
            try:
                yield
            finally:
                for task in workers:
                    task.cancel()

    app = FastAPI(lifespan=lifespan)

    @app.websocket("/ws")
    async def stream(socket: WebSocket):
        await socket.accept()
        try:
            with observer.subscribe() as messages:
                while True:
                    data = await messages.get()
                    await socket.send_json(data.packet())
        except WebSocketDisconnect:
            pass

    return app
