"""Pydantic models mirroring the Java DTOs in com.adplatform.dto.RecommendationDtos,
so the Spring Boot Ad Server can POST /recommend and get a compatible JSON shape back."""

from typing import List, Optional
from pydantic import BaseModel


class AdCandidateDto(BaseModel):
    campaignId: int
    contentCategory: Optional[str] = None
    interests: Optional[str] = None  # comma-separated keywords
    bidCpm: float = 0.0


class RecommendationRequest(BaseModel):
    contentCategory: Optional[str] = None
    userInterests: Optional[List[str]] = None
    watchHistory: Optional[List[str]] = None
    candidates: List[AdCandidateDto] = []


class ScoredCandidate(BaseModel):
    campaignId: int
    score: float


class RecommendationResponse(BaseModel):
    bestCampaignId: Optional[int] = None
    ranked: List[ScoredCandidate] = []
    reasoning: str = ""
