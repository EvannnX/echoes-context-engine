"""
Cognition Layer — The Memory of Echoes
========================================
RAG-based knowledge retrieval using LangChain + ChromaDB.
Loads local knowledge documents, embeds them, and retrieves
relevant context given a scene description query.
"""

import logging
from typing import Optional
import os
from pathlib import Path

from langchain_community.document_loaders import TextLoader
from langchain.text_splitter import RecursiveCharacterTextSplitter
from langchain_community.vectorstores import Chroma
# from langchain_openai import OpenAIEmbeddings # Removed
from langchain_community.embeddings import DashScopeEmbeddings

logger = logging.getLogger("echoes.cognition")

# Module-level store (initialised once)
_vector_store: Optional[Chroma] = None
_initialised = False

KNOWLEDGE_DIR = Path(__file__).resolve().parent.parent.parent / "knowledge"


def _get_embeddings() -> DashScopeEmbeddings:
    """Create a DashScope embeddings instance."""
    api_key = os.getenv("DASHSCOPE_API_KEY", "")
    return DashScopeEmbeddings(
        dashscope_api_key=api_key,
        model="text-embedding-v1"
    )


def init_knowledge_base() -> Optional[Chroma]:
    """
    Load all .txt files from the knowledge/ directory,
    split them into chunks, and store in ChromaDB.
    """
    global _vector_store, _initialised

    if _initialised:
        return _vector_store

    _initialised = True
    knowledge_files = list(KNOWLEDGE_DIR.glob("*.txt"))

    if not knowledge_files:
        logger.warning(f"⚠️  No knowledge files found in {KNOWLEDGE_DIR}")
        return None

    api_key = os.getenv("DASHSCOPE_API_KEY", "")
    if not api_key or api_key.startswith("sk-your"):
        logger.warning("⚠️  No valid DASHSCOPE_API_KEY — RAG disabled (placeholder mode)")
        return None

    documents = []
    for fp in knowledge_files:
        try:
            loader = TextLoader(str(fp), encoding="utf-8")
            documents.extend(loader.load())
            logger.info(f"📄 Loaded knowledge: {fp.name}")
        except Exception as e:
            logger.error(f"Failed to load {fp}: {e}")

    if not documents:
        return None

    # Split into chunks
    splitter = RecursiveCharacterTextSplitter(
        chunk_size=300,
        chunk_overlap=50,
        separators=["\n\n", "\n", "。", "，", " "],
    )
    chunks = splitter.split_documents(documents)
    logger.info(f"🧩 Split into {len(chunks)} chunks")

    # Build/persist vector store
    persist_dir = str(KNOWLEDGE_DIR / ".chroma_db")
    _vector_store = Chroma.from_documents(
        documents=chunks,
        embedding=_get_embeddings(),
        persist_directory=persist_dir,
    )
    logger.info(f"✅ ChromaDB initialised at {persist_dir}")
    return _vector_store


async def retrieve_context(query: str, top_k: int = 3) -> str:
    """
    Retrieve the most relevant knowledge chunks for a given query.

    Args:
        query: Natural language query (typically a scene description).
        top_k: Number of chunks to retrieve.

    Returns:
        Concatenated relevant text, or a placeholder if RAG is unavailable.
    """
    store = init_knowledge_base()

    if store is None:
        return (
            "[SYSTEM] Knowledge Base: Unit not initialized.\n"
            "Please verify vector store configuration and knowledge assets deployment."
        )

    try:
        results = store.similarity_search(query, k=top_k)
        context = "\n\n".join(doc.page_content for doc in results)
        return context if context else "[SYSTEM] No relevant architectural records found in localized database."
    except Exception as e:
        logger.error(f"Retrieval error: {e}")
        return f"[SYSTEM] Retrieval Subsystem Error: {e}"
