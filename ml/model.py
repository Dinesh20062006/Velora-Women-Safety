from typing import Dict, List
import numpy as np
from preprocessing import RouteFeaturesInput, preprocess_features


DEMO_NOTICE = (
    "Illustrative demonstration risk score computed from supplied route features. "
    "Not trained on or validated against real-world crime data, and not a guarantee of safety."
)


def classify_risk(score: float) -> str:
    if score < 35.0:
        return "LOW RISK"
    if score < 65.0:
        return "MEDIUM RISK"
    return "HIGH RISK"


def build_explanation(values: Dict[str, float], unavailable: List[str]) -> str:
    parts: List[str] = []
    if values["lighting"] < 0.45:
        parts.append("low lighting indicator")
    if values["cctv"] < 0.40:
        parts.append("limited CCTV indicator")
    if values["crowd"] < 0.35:
        parts.append("low pedestrian presence")
    if values["policeProximity"] < 0.40:
        parts.append("lower police patrol proximity")
    if values["emergencyProximity"] < 0.40:
        parts.append("lower emergency services proximity")

    summary = (
        "Higher risk factors noted: " + ", ".join(parts) + "."
        if parts
        else "Balanced lighting, visibility, and proximity indicators supplied."
    )
    if unavailable:
        summary += f" Unavailable live feeds defaulted neutrally: {', '.join(unavailable)}."
    return summary


def score_route(data: RouteFeaturesInput) -> Dict[str, object]:
    """
    Transparent illustrative weighted risk model:
      - Higher lighting, cctv, crowd, policeProximity, emergencyProximity reduce risk.
    """
    vector, values, unavailable = preprocess_features(data)
    weights = np.array([0.30, 0.22, 0.14, 0.20, 0.14], dtype=float)
    # Convert safety features (1 = safest) into risk contributions (1 - feature) * weight * 100
    risk_components = (1.0 - vector) * weights * 100.0
    score = float(np.round(np.clip(np.sum(risk_components), 0.0, 100.0), 1))

    return {
        "name": data.name or "Candidate Route",
        "distanceText": data.distanceText or "Unavailable",
        "durationText": data.durationText or "Unavailable",
        "riskScore": score,
        "riskCategory": classify_risk(score),
        "unavailableFeatures": unavailable,
        "breakdown": {
            "lightingRisk": round(float(risk_components[0]), 2),
            "cctvRisk": round(float(risk_components[1]), 2),
            "crowdRisk": round(float(risk_components[2]), 2),
            "policeProximityRisk": round(float(risk_components[3]), 2),
            "emergencyProximityRisk": round(float(risk_components[4]), 2),
        },
        "explanation": build_explanation(values, unavailable),
        "modelMode": "ILLUSTRATIVE_DEMO",
        "modelNotice": DEMO_NOTICE,
    }
