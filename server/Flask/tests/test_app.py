"""Tests for the prediction API, using Flask's test client (no server needed)."""

from pathlib import Path

import pandas as pd
import pytest

import app as api

OUTPUT_CSV = Path(__file__).resolve().parents[3] / "ML Model" / "output.csv"


@pytest.fixture()
def client():
    return api.app.test_client()


def gson_date(text):
    """The servlet sends dates as {"year", "month", "day"} objects."""
    d = pd.Timestamp(text)
    return {"year": d.year, "month": d.month, "day": d.day}


SINGLE = {
    "sl_no": 7,
    "business_code": "U001",
    "cust_number": "0200769623",
    "cust_payment_terms": "NAH4",
    "invoice_currency": "USD",
    "total_open_amount": 1200.5,
    "posting_date": "2020-03-02",
    "document_create_date": "2020-03-01",
    "due_in_date": "2020-03-17",
}


def test_health_reports_the_model(client):
    body = client.get("/health").get_json()
    assert body["status"] == "ok"
    assert body["model"]["trained_rows"] > 0


def test_predictions_match_the_notebook_output(client):
    """The API and the notebook share features.py, so they must agree exactly."""
    expected = pd.read_csv(OUTPUT_CSV, dtype={"cust_number": str}).head(25)
    rows = [
        {
            "sl_no": i + 1,
            "business_code": r["business_code"],
            "cust_number": int(r["cust_number"]) if r["cust_number"].isdigit() else r["cust_number"],
            "posting_date": gson_date(r["posting_date"]),
            "baseline_create_date": gson_date(r["baseline_create_date"]),
            "due_in_date": gson_date(r["due_in_date"]),
            "invoice_currency": r["invoice_currency"],
            "total_open_amount": float(r["total_open_amount"]),
            "cust_payment_terms": r["cust_payment_terms"],
        }
        for i, r in expected.iterrows()
    ]
    response = client.post("/predict", json=rows)
    assert response.status_code == 200
    body = response.get_json()
    assert [b["predicted_delay_days"] for b in body] == pytest.approx(list(expected["predicted_delay_days"]), abs=0.05)
    assert [b["predicted_payment_date"] for b in body] == list(expected["predicted_payment_date"])
    assert [b["aging_bucket"] for b in body] == list(expected["aging_bucket"])


def test_single_invoice_with_string_dates(client):
    body = client.post("/predict", json=SINGLE).get_json()
    assert len(body) == 1
    assert body[0]["sl_no"] == 7
    assert body[0]["aging_bucket"] in {"On time", "1-15", "16-30", "31-45", "46-60", "Greater than 60"}


def test_unseen_customer_and_terms_still_predict(client):
    unknown = dict(SINGLE, cust_number="999999999", cust_payment_terms="ZZZZ", business_code="NEW1")
    assert client.post("/predict", json=[unknown]).status_code == 200


@pytest.mark.parametrize(
    "payload, message",
    [
        ([{k: v for k, v in SINGLE.items() if k != "due_in_date"}], "due_in_date"),
        ([dict(SINGLE, due_in_date="not a date")], "could not parse"),
        ([], "No invoices"),
    ],
)
def test_invalid_input_is_rejected_with_a_reason(client, payload, message):
    response = client.post("/predict", json=payload)
    assert response.status_code == 400
    assert message in response.get_json()["error"]


def test_non_json_body_is_rejected(client):
    response = client.post("/predict", data="not json", content_type="text/plain")
    assert response.status_code == 400


def test_get_is_not_allowed(client):
    assert client.get("/predict").status_code == 405


def test_cors_allows_only_the_dashboard(client):
    allowed = client.options("/predict", headers={"Origin": "http://localhost:3000", "Access-Control-Request-Method": "POST"})
    assert allowed.headers.get("Access-Control-Allow-Origin") == "http://localhost:3000"
    other = client.options("/predict", headers={"Origin": "https://evil.example", "Access-Control-Request-Method": "POST"})
    assert "Access-Control-Allow-Origin" not in other.headers
