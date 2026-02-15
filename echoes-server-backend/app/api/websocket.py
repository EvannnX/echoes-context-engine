"""
WebSocket API — The front door of Echoes
==========================================
Handles real-time communication with the Rokid Glass 3 client.

Protocol:
  Client → Server:
    {"type": "ping"}
    {"type": "frame", "data": "<base64_image>"}

  Server → Client:
    {"type": "pong"}
    {"type": "result", "text": "...narrative..."}
    {"type": "error", "message": "..."}
"""

import json
import logging
import traceback

from fastapi import APIRouter, WebSocket, WebSocketDisconnect

from app.core.perception import analyze_image
from app.core.cognition import retrieve_context
from app.core.expression import generate_narrative

router = APIRouter()
logger = logging.getLogger("echoes.ws")
logging.basicConfig(level=logging.INFO)


@router.websocket("/ws")
async def websocket_endpoint(websocket: WebSocket):
    """Main WebSocket endpoint for client communication."""
    await websocket.accept()
    client = websocket.client
    logger.info(f"✅ Client connected: {client}")

    try:
        while True:
            raw = await websocket.receive_text()
            try:
                message = json.loads(raw)
            except json.JSONDecodeError:
                await websocket.send_json(
                    {"type": "error", "message": "Invalid JSON"}
                )
                continue

            msg_type = message.get("type", "")

            # --- Ping / Pong health check ---
            if msg_type == "ping":
                await websocket.send_json({"type": "pong"})
                logger.info("🏓 Pong sent")

            # --- Frame processing pipeline ---
            elif msg_type == "frame":
                image_b64 = message.get("data", "")
                if not image_b64:
                    await websocket.send_json(
                        {"type": "error", "message": "Missing 'data' field"}
                    )
                    continue

                logger.info("🖼️  Frame received, starting AI pipeline...")

                # Step 1: Perception — describe the scene
                scene_description = await analyze_image(image_b64)
                logger.info(f"👁️  Perception: {scene_description[:80]}...")

                # Step 2: Cognition — retrieve relevant knowledge
                context = await retrieve_context(scene_description)
                logger.info(f"🧠 Cognition: retrieved {len(context)} chars of context")

                # Step 3: Expression — generate persona-driven narrative
                narrative = await generate_narrative(scene_description, context)
                logger.info(f"🗣️  Expression: {narrative[:80]}...")

                await websocket.send_json({"type": "result", "text": narrative})

            else:
                await websocket.send_json(
                    {"type": "error", "message": f"Unknown type: {msg_type}"}
                )

    except WebSocketDisconnect:
        logger.info(f"🔌 Client disconnected: {client}")
    except Exception as e:
        logger.error(f"❌ Unexpected error: {e}\n{traceback.format_exc()}")
        try:
            await websocket.send_json(
                {"type": "error", "message": str(e)}
            )
        except Exception:
            pass
