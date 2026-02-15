# Echoes — The Contextual Reality Engine
> **"Redefining how we perceive and interact with the world."**

![Release](https://img.shields.io/badge/Release-v1.0-blue?style=for-the-badge) ![Platform](https://img.shields.io/badge/Platform-Rokid%20Glass%203-purple?style=for-the-badge) ![AI Core](https://img.shields.io/badge/AI%20Core-Multi--Modal%20VLM-green?style=for-the-badge)

**Echoes** is an enterprise-grade Augmented Reality (AR) companion system that transforms standard smart glasses into intelligent contextual assistants. By seamlessly integrating **Real-time Perception**, **Cognitive Memory (RAG)**, and **Adaptive Persona Engines**, Echoes bridges the gap between digital information and physical reality.

It doesn't just "see" — it *understands*.

---

## 💎 Value Proposition

In a world saturated with data, context is king. Echoes delivers:

*   **Contextual Intelligence**: Instantly identifies landmarks, artworks, and complex scenes, delivering relevant information without user queries.
*   **Hands-Free Interaction**: Our proprietary "Look & Ask" gaze-dwelling interface eliminates the need for voice commands or touch gestures in noisy environments.
*   **Emotional Connection**: Unlike robotic assistants, Echoes adapts its personality — from a knowledgeable historian to a precise technical analyst — ensuring the information delivery matches the user's cognitive state.
*   **Edge-Cloud Hybrid Architecture**: Optimized for low-latency transmission on **Rokid Glass 3**, ensuring fluid interaction even in bandwidth-constrained environments.

---

## 🚀 Application Scenarios

### Cultural Tourism & Education
*   **The Scenario**: A tourist standing before the Wukang Building in Shanghai.
*   **The Experience**: Echoes identifies the architecture, pulls historical records from 1924, and narrates the story of László Hudec (the architect) in the voice of a "Shanghai Old Uncle" (老克勒), bringing history to life.

### Technical Inspection & Maintenance
*   **The Scenario**: An engineer inspecting industrial machinery.
*   **The Experience**: Switching to "**Cyberpunk Analyst**" mode, Echoes overlays technical specifications, maintenance history, and safety warnings directly onto the equipment in real-time.

### Accessibility Assistant
*   **The Scenario**: A visually impaired user navigating a new city.
*   **The Experience**: Echoes provides continuous, high-fidelity scene descriptions, reading signs and identifying obstacles to enhance spatial awareness and independence.

---

## 🏗️ System Architecture

Echoes is built on a robust, scalable microservices architecture designed for high availability.

```
┌─────────────────────────────┐           ┌───────────────────────────────────────────┐
│       Rokid Glass 3         │           │             Echoes Context Core           │
│      (Enterprise Client)    │           │              (Cloud Backend)              │
│                             │           │                                           │
│   [  Biometric Trigger  ]   │ WebSocket │   [   Secure Gateway  ] ◄── SSL/TLS       │
│           │                 │           │           │                               │
│           ▼                 │  Protobuf │           ▼                               │
│   [   Data Pipeline     ] ────────────────────► [ Traffic Controller]                   │
│           ▲                 │   / JSON  │           │                               │
│           │                 │           │           ▼                               │
│   [   AR Visualization  ] ◄──────────────────── [   Neural Engine   ]                   │
│      (HUD Overlay)          │           │   | **AI — Vision** | — | **Qwen-VL-Max** (Alibaba Cloud) |
│                             │           │   | **AI — Memory** | — | LangChain + **DashScope Embeddings** (Vector RAG) |
│                             │           │   | **AI — Voice** | — | **Qwen-Plus** (Persona Engine) |
└─────────────────────────────┘           └───────────────────────────────────────────┘
```

---

## ⚡ Technical Specifications

### Connectivity Protocol
Utilizes a persistent, bidirectional **WebSocket** channel with heartbeat monitoring (`ping/pong`) to ensure sub-500ms latency for real-time interactions.

### API Interface
The system exposes a standardized JSON-based API for seamless integration with third-party clients.

| Direction | Message Type | Payload Structure | Function |
| :--- | :--- | :--- | :--- |
| **Client → Cloud** | `frame` | `{"data": "base64_stream", "meta": {...}}` | Transmits high-fidelity visual data. |
| **Cloud → Client** | `result` | `{"text": "Narrative...", "audio": "url..."}` | Delivers synthesized contextual insights. |
| **System** | `telemetry` | `{"status": "active", "battery": 85}` | Real-time device health monitoring. |

---

## 🎭 The Persona Engine

Echoes features a modular "Personality Layer" that decouples information from expression.

| Persona Mode | Target Audience | Interaction Style |
| :--- | :--- | :--- |
| **The Historian** | Culture / Tourism | Elegant, narrative-driven, rich in emotional context. |
| **The Analyst** | Industry / Engineering | Precise, data-first, concise and objective. |
| **The Companion** | Daily Life / Social | Casual, witty, and engaging (sarcasm module optional). |
| **The Academic** | Education / Research | Pedagogical, detailed, sourcing facts and figures. |

---

## � Deployment Guide

### Server Environment
*   **Runtime**: Python 3.9+ (Microservice)
*   **Container**: Docker / Kubernetes ready
*   **Dependencies**: `fastapi`, `uvicorn`, `langchain`, `chromadb`

```bash
# Initialize Context Core
git clone https://github.com/echoes-ai/core.git
cd echoes-server-backend
pip install -r requirements.txt
python main.py
```

### Client Configuration
1.  Deploy the `echoes-client-rokid` APK to **Rokid Glass 3**.
2.  Configure the secure endpoint in `build.gradle`.
3.  Launch **Echoes Enterprise** from the app launcher.

---

## 📄 Licensing

**Copyright © 2026 Echoes Team.**
All rights reserved. Enterprise licensing available upon request.
