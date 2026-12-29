import os
from pathlib import Path

import uvicorn

from server.ws import create_app

app = create_app(Path(__file__).with_name("configuration.yaml"))

if __name__ == "__main__":
    uvicorn.run(app, host="127.0.0.1", port=int(os.environ.get("SENSOR_PORT", "8000")))
