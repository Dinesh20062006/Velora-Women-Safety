from typing import List
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field

from model import DEMO_NOTICE, score_route
from preprocessing import RouteFeaturesInput

app = FastAPI(
    title="Velora Route Risk ML Service",
    description="Illustrative route-risk analysis microservice for Velora.",
    version="2.0.0",
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)


class RouteCompareRequest(BaseModel):
    routes: List[RouteFeaturesInput] = Field(min_length=1, max_length=10)


@app.get("/health")
def health():
    return {
        "status": "ok",
        "service": "ml-service",
        "mode": "ILLUSTRATIVE_DEMO",
    }


@app.post("/predict")
def predict(data: RouteFeaturesInput):
    return score_route(data)


@app.post("/compare")
def compare(payload: RouteCompareRequest):
    evaluated = []
    for idx, route in enumerate(payload.routes):
        scored = score_route(route)
        if not route.name:
            scored["name"] = f"Route {idx + 1}"
        evaluated.append(scored)

    evaluated.sort(key=lambda r: r["riskScore"])
    for idx, item in enumerate(evaluated):
        item["recommended"] = idx == 0

    return {
        "recommendedRoute": evaluated[0]["name"],
        "lowestRiskScore": evaluated[0]["riskScore"],
        "modelMode": "ILLUSTRATIVE_DEMO",
        "modelNotice": DEMO_NOTICE,
        "routes": evaluated,
    }
