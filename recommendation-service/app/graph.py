"""
LangGraph workflow implementing the "Recommendation Engine" from the spec:

    Content Category + User Interest + Watch History -> Serve Best Ad

Three nodes wired into a small linear agentic pipeline:
  1. build_profile   - merge content category, interests and watch history into
                        a single keyword set + free-text description.
  2. score_candidates - try Gemini first for semantic scoring; if unavailable
                        or it errors, fall back to a deterministic keyword
                        Jaccard-overlap heuristic so the endpoint always
                        returns a usable answer.
  3. pick_best        - rank candidates by score, pick the winner, and build
                        the response payload including a short reasoning string.
"""

from typing import Dict, List, Optional, TypedDict

from langgraph.graph import StateGraph, START, END

from .gemini_client import gemini_available, score_with_gemini
from .models import AdCandidateDto, RecommendationRequest, RecommendationResponse, ScoredCandidate


class RecommendationState(TypedDict, total=False):
    request: RecommendationRequest
    profile_keywords: set
    profile_description: str
    scores: Dict[int, float]
    scoring_method: str
    response: RecommendationResponse


def _tokenize(text: Optional[str]) -> set:
    if not text:
        return set()
    return {t.strip().lower() for t in text.replace(";", ",").split(",") if t.strip()}


def build_profile(state: RecommendationState) -> RecommendationState:
    request = state["request"]
    keywords = set()

    if request.contentCategory:
        keywords |= _tokenize(request.contentCategory)
    for interest in request.userInterests or []:
        keywords |= _tokenize(interest)
    for item in request.watchHistory or []:
        keywords |= _tokenize(item)

    description_parts = []
    if request.contentCategory:
        description_parts.append(f"currently watching content in the '{request.contentCategory}' category")
    if request.userInterests:
        description_parts.append(f"stated interests: {', '.join(request.userInterests)}")
    if request.watchHistory:
        description_parts.append(f"recent watch history: {', '.join(request.watchHistory[:10])}")

    description = "; ".join(description_parts) or "no profile information available"

    state["profile_keywords"] = keywords
    state["profile_description"] = description
    return state


def _heuristic_score(keywords: set, candidate: AdCandidateDto) -> float:
    candidate_keywords = _tokenize(candidate.contentCategory) | _tokenize(candidate.interests)
    if not keywords or not candidate_keywords:
        base = 0.3  # neutral-low score when there's not enough info to compare
    else:
        intersection = keywords & candidate_keywords
        union = keywords | candidate_keywords
        base = len(intersection) / len(union) if union else 0.3

    # small boost for higher bids, capped, so ties break toward advertiser value
    bid_boost = min(candidate.bidCpm / 1000.0, 0.15)
    return round(min(base + bid_boost, 1.0), 4)


def score_candidates(state: RecommendationState) -> RecommendationState:
    request = state["request"]
    candidates = request.candidates

    gemini_scores = None
    if gemini_available():
        gemini_scores = score_with_gemini(
            state["profile_description"],
            [c.model_dump() for c in candidates],
        )

    if gemini_scores:
        state["scores"] = {c.campaignId: gemini_scores.get(c.campaignId, 0.0) for c in candidates}
        state["scoring_method"] = "gemini"
    else:
        keywords = state["profile_keywords"]
        state["scores"] = {c.campaignId: _heuristic_score(keywords, c) for c in candidates}
        state["scoring_method"] = "heuristic-jaccard"

    return state


def pick_best(state: RecommendationState) -> RecommendationState:
    scores = state["scores"]
    ranked = sorted(
        (ScoredCandidate(campaignId=cid, score=score) for cid, score in scores.items()),
        key=lambda sc: sc.score,
        reverse=True,
    )
    best_id = ranked[0].campaignId if ranked else None

    reasoning = (
        f"Scored {len(ranked)} candidate(s) using '{state.get('scoring_method', 'unknown')}' method "
        f"against profile: {state.get('profile_description', '')}."
    )

    state["response"] = RecommendationResponse(
        bestCampaignId=best_id,
        ranked=ranked,
        reasoning=reasoning,
    )
    return state


def build_graph():
    graph = StateGraph(RecommendationState)
    graph.add_node("build_profile", build_profile)
    graph.add_node("score_candidates", score_candidates)
    graph.add_node("pick_best", pick_best)

    graph.add_edge(START, "build_profile")
    graph.add_edge("build_profile", "score_candidates")
    graph.add_edge("score_candidates", "pick_best")
    graph.add_edge("pick_best", END)

    return graph.compile()


_compiled_graph = None


def get_graph():
    global _compiled_graph
    if _compiled_graph is None:
        _compiled_graph = build_graph()
    return _compiled_graph


def run_recommendation(request: RecommendationRequest) -> RecommendationResponse:
    graph = get_graph()
    result: RecommendationState = graph.invoke({"request": request})
    return result["response"]
