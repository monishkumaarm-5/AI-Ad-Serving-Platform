"""
FastAPI service exposing the ad recommendation engine to the Spring Boot
Ad Server API. Wraps a LangGraph pipeline (build_profile -> score_candidates
-> pick_best) that uses Gemini when GEMINI_API_KEY is configured, and
transparently falls back to a keyword-overlap heuristic otherwise, so the
service is runnable and testable without any API keys.
"""

import logging

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from .gemini_client import gemini_available
from .graph import run_recommendation
from .models import RecommendationRequest, RecommendationResponse

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger("recommendation-service")

app = FastAPI(
    title="Ad Recommendation Service",
    description="LangGraph + Gemini powered ad recommendation engine",
    version="1.0.0",
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)


@app.get("/health")
def health():
    return {"status": "ok", "gemini_enabled": gemini_available()}


@app.post("/recommend", response_model=RecommendationResponse)
def recommend(request: RecommendationRequest):
    logger.info(
        "Recommendation request: category=%s interests=%s candidates=%d",
        request.contentCategory, request.userInterests, len(request.candidates),
    )
    return run_recommendation(request)
