from typing import Dict, List, Optional, Tuple
import numpy as np
from pydantic import BaseModel, Field

FEATURE_NAMES = ("lighting", "cctv", "crowd", "policeProximity", "emergencyProximity")


class RouteFeaturesInput(BaseModel):
    name: Optional[str] = Field(default="Candidate Route")
    distanceText: Optional[str] = Field(default="Unavailable")
    durationText: Optional[str] = Field(default="Unavailable")
    lighting: Optional[float] = Field(default=None, ge=0.0, le=1.0)
    cctv: Optional[float] = Field(default=None, ge=0.0, le=1.0)
    crowd: Optional[float] = Field(default=None, ge=0.0, le=1.0)
    policeProximity: Optional[float] = Field(default=None, ge=0.0, le=1.0)
    emergencyProximity: Optional[float] = Field(default=None, ge=0.0, le=1.0)


def preprocess_features(data: RouteFeaturesInput) -> Tuple[np.ndarray, Dict[str, float], List[str]]:
    """
    Validate and preprocess incoming route features into a normalized numpy vector.
    Any missing/None feature is recorded explicitly in `unavailable` and imputed with 0.5
    neutral baseline strictly for illustrative scoring.
    """
    unavailable: List[str] = []
    values: Dict[str, float] = {}

    for field_name in FEATURE_NAMES:
        raw = getattr(data, field_name)
        if raw is None:
            unavailable.append(field_name)
            values[field_name] = 0.5
        else:
            values[field_name] = float(np.clip(raw, 0.0, 1.0))

    vector = np.array(
        [
            values["lighting"],
            values["cctv"],
            values["crowd"],
            values["policeProximity"],
            values["emergencyProximity"],
        ],
        dtype=float,
    )
    return vector, values, unavailable
