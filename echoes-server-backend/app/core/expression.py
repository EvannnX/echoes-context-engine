"""
Expression Layer — The Voice of Echoes
========================================
Takes scene description + RAG context and generates a
persona-driven narrative through an LLM.
"""

import logging
import os
import json
from typing import Optional

try:
    from dashscope import Generation
    import dashscope
except ImportError:
    Generation = None

logger = logging.getLogger("echoes.expression")

_client: Optional[AsyncOpenAI] = None

# Default persona
DEFAULT_PERSONA = (
    "你是一个居住在上海的老克勒，见多识广、幽默风趣。"
    "你用轻松的语气和丰富的故事来介绍你所看到的一切。"
    "回复请控制在150字以内，适合在AR眼镜屏幕上快速阅读。"
)

# Qwen models don't use 'client' instance the same way, we use static methods


async def generate_narrative(
    scene_description: str,
    rag_context: str,
    persona: Optional[str] = None,
) -> str:
    """
    Generate a persona-driven narrative for the AR overlay.

    Args:
        scene_description: What the perception layer saw.
        rag_context: Relevant knowledge from the cognition layer.
        persona: Optional persona prompt override.

    Returns:
        A short, engaging narrative string.
    """
    api_key = os.getenv("DASHSCOPE_API_KEY", "")
    dashscope.api_key = api_key

    # Fallback when no API Key
    if not api_key or api_key.startswith("sk-your"):
        logger.warning("⚠️  No valid DASHSCOPE_API_KEY — using placeholder expression")
        return (
            f"Analysis: {scene_description[:60]}...\n"
            f"Context: {rag_context[:80]}...\n"
            "[SYSTEM] Expression Engine: API Key missing. Narrative synthesis disabled."
        )

    persona_prompt = persona or os.getenv("PERSONA_PROMPT", DEFAULT_PERSONA)
    model = os.getenv("CHAT_MODEL", "qwen-plus")

    try:
        messages = [
            {"role": "system", "content": persona_prompt},
            {"role": "user", "content": (
                f"我通过AR眼镜看到了以下场景：\n{scene_description}\n\n"
                f"以下是相关的背景资料：\n{rag_context}\n\n"
                "请用你的风格，简要生动地介绍我正在看的东西。"
            )}
        ]

        # Call DashScope Generation
        # Note: Generation.call is synchronous. Wrapping in executor for async compatibility.
        import asyncio
        from functools import partial
        
        loop = asyncio.get_running_loop()
        response = await loop.run_in_executor(
            None,
            partial(Generation.call, model=model, messages=messages, result_format='message')
        )

        if response.status_code == 200:
            if response.output and response.output.choices:
                return response.output.choices[0].message.content.strip()
            return "Narrative generation returned empty result."
        else:
            logger.error(f"DashScope Error: {response.code} - {response.message}")
            return f"[SYSTEM] Narrative Synthesis Error: {response.message}"

    except Exception as e:
        logger.error(f"Expression error: {e}")
        return f"[SYSTEM] Narrative Synthesis Error: {e}"
