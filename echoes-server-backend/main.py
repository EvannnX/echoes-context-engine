"""
Echoes Server — FastAPI Entry Point
====================================
Start the AI backend with: python main.py
"""

import os
import uvicorn
from dotenv import load_dotenv
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.api.websocket import router as ws_router

# Load environment variables from .env
load_dotenv()

app = FastAPI(
    title="Echoes AI Server",
    description="AR companion AI backend for Rokid Glass 3",
    version="0.1.0",
)

# CORS — allow all origins during development
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# Mount WebSocket router
app.include_router(ws_router)


@app.get("/")
async def health():
    """Health-check endpoint."""
    return {"status": "ok", "service": "echoes-server"}


if __name__ == "__main__":
    host = os.getenv("SERVER_HOST", "0.0.0.0")
    port = int(os.getenv("SERVER_PORT", "8000"))
    print(f"\n🔮 Echoes AI Server starting on ws://{host}:{port}\n")
    uvicorn.run("main:app", host=host, port=port, reload=True)
