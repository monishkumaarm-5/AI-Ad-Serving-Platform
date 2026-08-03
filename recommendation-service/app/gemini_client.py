"""
Thin wrapper around Google's Gemini API (via google-generativeai) used to
re-rank ad candidates based on a free-text user profile description. Every
call is defensive: if GEMINI_API_KEY isn't set, the SDK isn't installed
correctly, the network call fails, or Gemini's response can't be parsed as
JSON, this returns None so the caller (graph.py) falls back to the
deterministic keyword-overlap heuristic. The recommendation engine must
never be a single point of failure for ad serving.
"""

import json
import logging
import os
import re
from typing import Dict, List, Optional

logger = logging.getLogger("recommendation-service.gemini")

_GEMINI_MODEL_NAME = os.getenv("GEMINI_MODEL", "gemini-1.5-flash")
_API_KEY = os.getenv("GEMINI_API_KEY", "").strip()

_model = None
if _API_KEY:
    try:
        import google.generativeai as genai

        genai.configure(api_key=_API_KEY)
        _model = genai.GenerativeModel(_GEMINI_MODEL_NAME)
    except Exception as exc:  # pragma: no cover - defensive
        logger.warning("Failed to initialize Gemini client, will use heuristic fallback: %s", exc)
        _model = None


def gemini_available() -> bool:
    return _model is not None


def score_with_gemini(profile_description: str, candidates: List[dict]) -> Optional[Dict[int, float]]:
    """
    Asks Gemini to score each candidate ad 0.0-1.0 for relevance to the given
    user profile. Returns a dict of {campaignId: score}, or None on any failure.
    """
    if _model is None or not candidates:
        return None

    candidate_lines = "\n".join(
        f'- campaignId={c["campaignId"]}, category="{c.get("contentCategory") or ""}", '
        f'interests="{c.get("interests") or ""}", bidCpm={c.get("bidCpm", 0)}'
        for c in candidates
    )

    prompt = f"""You are an ad-recommendation scoring engine for a video streaming platform.

User profile: {profile_description}

Candidate ads:
{candidate_lines}

Score each candidate from 0.0 (irrelevant) to 1.0 (perfect match) based on how
well its category/interests match the user profile. Respond with ONLY a JSON
object mapping campaignId (as a string) to a float score, and nothing else.
Example: {{"1": 0.82, "2": 0.15}}
"""

    try:
        response = _model.generate_content(prompt)
        text = (response.text or "").strip()
        match = re.search(r"\{.*\}", text, re.DOTALL)
        if not match:
            logger.warning("Gemini response did not contain JSON: %s", text[:200])
            return None
        parsed = json.loads(match.group(0))
        return {int(k): float(v) for k, v in parsed.items()}
    except Exception as exc:  # pragma: no cover - defensive
        logger.warning("Gemini scoring failed, falling back to heuristic: %s", exc)
        return None
