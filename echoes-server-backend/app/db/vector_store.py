"""
Vector Store Connector — Database Layer
=========================================
Thin wrapper around ChromaDB for document storage and retrieval.
Used by the cognition layer internally.
"""

import logging
from pathlib import Path
from typing import Optional

logger = logging.getLogger("echoes.vector_store")


class VectorStoreManager:
    """
    Manages a ChromaDB collection for knowledge storage and retrieval.

    Usage:
        manager = VectorStoreManager(persist_dir="/path/to/db")
        manager.init_store()
        manager.add_documents(texts=["...", "..."])
        results = manager.query("search query", top_k=3)
    """

    def __init__(self, persist_dir: str = "./chroma_db", collection_name: str = "echoes_knowledge"):
        self.persist_dir = persist_dir
        self.collection_name = collection_name
        self._client = None
        self._collection = None

    def init_store(self):
        """Initialise or connect to the ChromaDB store."""
        try:
            import chromadb

            Path(self.persist_dir).mkdir(parents=True, exist_ok=True)
            self._client = chromadb.PersistentClient(path=self.persist_dir)
            self._collection = self._client.get_or_create_collection(
                name=self.collection_name,
            )
            logger.info(
                f"✅ ChromaDB store ready: {self.persist_dir} "
                f"(collection: {self.collection_name}, "
                f"docs: {self._collection.count()})"
            )
        except Exception as e:
            logger.error(f"Failed to init vector store: {e}")
            raise

    def add_documents(
        self,
        texts: list[str],
        ids: Optional[list[str]] = None,
        metadatas: Optional[list[dict]] = None,
    ):
        """Add documents to the collection."""
        if self._collection is None:
            raise RuntimeError("Store not initialised. Call init_store() first.")

        if ids is None:
            ids = [f"doc_{i}" for i in range(len(texts))]

        self._collection.add(
            documents=texts,
            ids=ids,
            metadatas=metadatas,
        )
        logger.info(f"📄 Added {len(texts)} documents to store")

    def query(self, query_text: str, top_k: int = 3) -> list[dict]:
        """
        Query the collection for similar documents.

        Returns:
            List of dicts with 'id', 'document', 'distance' keys.
        """
        if self._collection is None:
            raise RuntimeError("Store not initialised. Call init_store() first.")

        results = self._collection.query(
            query_texts=[query_text],
            n_results=top_k,
        )

        output = []
        if results and results["documents"]:
            for i, doc in enumerate(results["documents"][0]):
                output.append({
                    "id": results["ids"][0][i] if results["ids"] else None,
                    "document": doc,
                    "distance": results["distances"][0][i] if results.get("distances") else None,
                })
        return output

    @property
    def count(self) -> int:
        """Return the number of documents in the collection."""
        if self._collection is None:
            return 0
        return self._collection.count()
