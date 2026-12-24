from fastapi.testclient import TestClient
from app import app

client = TestClient(app)


def test_health():
    res = client.get("/health")
    assert res.status_code == 200
    assert res.json()["status"] == "ok"


def test_predict_low_risk_and_missing_features():
    res = client.post(
        "/predict",
        json={
            "name": "Main Lit Avenue",
            "lighting": 0.9,
            "cctv": 0.85,
            "crowd": 0.8,
            "policeProximity": 0.9,
            "emergencyProximity": None,
        },
    )
    assert res.status_code == 200
    body = res.json()
    assert body["riskCategory"] == "LOW RISK"
    assert "emergencyProximity" in body["unavailableFeatures"]
    assert body["modelMode"] == "ILLUSTRATIVE_DEMO"


def test_compare_selects_lowest_risk():
    res = client.post(
        "/compare",
        json={
            "routes": [
                {"name": "Dark Alley", "lighting": 0.1, "cctv": 0.1, "crowd": 0.1, "policeProximity": 0.2, "emergencyProximity": 0.2},
                {"name": "Main Road", "lighting": 0.9, "cctv": 0.8, "crowd": 0.8, "policeProximity": 0.8, "emergencyProximity": 0.8},
            ]
        },
    )
    assert res.status_code == 200
    body = res.json()
    assert body["recommendedRoute"] == "Main Road"
    assert body["routes"][0]["recommended"] is True
