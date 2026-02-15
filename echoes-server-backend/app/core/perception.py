"""
Perception Layer — The Eyes of Echoes
=======================================
Receives a Base64-encoded image and returns a short scene description
using a Vision-Language Model (GPT-4o / Qwen-VL).
"""

import base64
import base64
import logging
import os
import tempfile
from pathlib import Path
from typing import Optional

try:
    from dashscope import MultiModalConversation
    import dashscope
except ImportError:
    MultiModalConversation = None


logger = logging.getLogger("echoes.perception")

async def analyze_image(image_b64: str) -> str:
    """
    Analyze an image and return a concise scene description.

    Args:
        image_b64: Base64-encoded JPEG/PNG image.

    Returns:
        A short textual description of the scene.
    """
    api_key = os.getenv("DASHSCOPE_API_KEY", "")
    dashscope.api_key = api_key

    # Fallback when no API key is configured
    if not api_key or api_key.startswith("sk-your"):
        logger.warning("⚠️  No valid DASHSCOPE_API_KEY — using placeholder perception")
        return (
            "[SYSTEM] Visual Perception Module: API credentials not verified.\n"
            "Standard operating procedure initiated. Please configure secure keys in deployment environment."
        )

    model = os.getenv("VISION_MODEL", "qwen-vl-max")

    # Decode Base64 to temp file (DashScope prefers file paths or URLs)
    temp_file_path = None
    try:
        with tempfile.NamedTemporaryFile(suffix=".jpg", delete=False) as tmp:
            tmp.write(base64.b64decode(image_b64))
            temp_file_path = tmp.name

        messages = [
            {
                "role": "system",
                "content": [
                    {"text": "你是一个视觉分析助手。请用简洁的中文描述图片中的主要物体、场景、建筑风格或文字信息。控制在100字以内。"}
                ]
            },
            {
                "role": "user",
                "content": [
                    {"image": f"file://{temp_file_path}"},
                    {"text": "请描述这张图片中的建筑细节和风格，简短一点。"}
                ]
            }
        ]

        # Call DashScope Qwen-VL
        # Note: MultiModalConversation.call is synchronous, wrapping in thread or using async if available
        # For simplicity in this demo, calling synchronously (FastAPI handles thread pool for sync defs, 
        # but here we are in async def. In production, run in executor.)
        import asyncio
        from functools import partial
        
        loop = asyncio.get_running_loop()
        response = await loop.run_in_executor(
            None,
            partial(MultiModalConversation.call, model=model, messages=messages)
        )

        if response.status_code == 200:
            # Qwen-VL output structure
            if response.output and response.output.choices:
                content = response.output.choices[0].message.content
                # Content is a list of dicts: [{'text': '...'}]
                if isinstance(content, list):
                    text = "".join([item.get("text", "") for item in content])
                    return text.strip()
                return str(content).strip()
            return "Visual analysis returned empty result."
        else:
            logger.error(f"DashScope Error: {response.code} - {response.message}")
            return f"Visual analysis failed: {response.message}"

    except Exception as e:
        logger.error(f"Perception error: {e}")
        return f"[SYSTEM] Perception Error: {e}"
    finally:
        # Cleanup temp file
        if temp_file_path and os.path.exists(temp_file_path):
            try:
                os.unlink(temp_file_path)
            except Exception:
                pass
