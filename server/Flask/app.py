"""Payment-date prediction API used by the invoice dashboard.

POST /predict takes one invoice or a list of invoices (the rows the servlet
returns) and responds with the predicted payment date and aging bucket for each.
"""

from __future__ import annotations

import logging
import os
from pathlib import Path

import joblib
import pandas as pd
from flask import Flask, jsonify, request
from flask_cors import CORS

import features as F

BASE_DIR = Path(__file__).resolve().parent
MODEL_PATH = Path(os.environ.get("MODEL_PATH", BASE_DIR / "model" / "payment_delay_model.joblib"))
ALLOWED_ORIGINS = [o.strip() for o in os.environ.get("ALLOWED_ORIGINS", "http://localhost:3000").split(",") if o.strip()]
REQUIRED_FIELDS = [
    "business_code",
    "cust_number",
    "cust_payment_terms",
    "invoice_currency",
    "total_open_amount",
    "posting_date",
    "due_in_date",
]
MAX_BATCH = 1000

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(message)s")
log = logging.getLogger("predictor")

artifact = joblib.load(MODEL_PATH)
pipeline = artifact["pipeline"]
customer_stats = artifact["customer_stats"]
global_stats = artifact["global_stats"]
log.info("Loaded %s from %s", artifact["metadata"]["model"], MODEL_PATH.name)

app = Flask(__name__)
CORS(app, resources={r"/*": {"origins": ALLOWED_ORIGINS}})


class BadRequest(ValueError):
    pass


def predict_rows(rows: list[dict]) -> list[dict]:
    for i, row in enumerate(rows):
        if not isinstance(row, dict):
            raise BadRequest(f"item {i} is not a JSON object")
        missing = [f for f in REQUIRED_FIELDS if row.get(f) in (None, "")]
        if not (row.get("baseline_create_date") or row.get("document_create_date")):
            missing.append("baseline_create_date")
        if missing:
            raise BadRequest(f"item {i} is missing: {', '.join(missing)}")

    raw = pd.DataFrame(rows)
    try:
        std = F.standardize(raw)
    except (ValueError, TypeError, KeyError) as exc:
        raise BadRequest(f"could not parse invoice fields: {exc}") from exc

    X = F.build_features(std, F.apply_customer_stats(std, customer_stats, global_stats))
    delays = pipeline.predict(X)

    results = []
    for row, due, delay in zip(rows, std["due_in_date"], delays):
        delay = float(delay)
        results.append(
            {
                "sl_no": row.get("sl_no"),
                "predicted_delay_days": round(delay, 1),
                # Round the raw prediction once, as the notebook does, so the date and bucket agree.
                "predicted_payment_date": (due + pd.Timedelta(days=round(delay))).strftime("%Y-%m-%d"),
                "aging_bucket": F.aging_bucket(delay),
            }
        )
    return results


@app.post("/predict")
def predict():
    payload = request.get_json(silent=True)
    if payload is None:
        return jsonify(error="Send a JSON object or array of invoices with Content-Type: application/json"), 400
    rows = payload if isinstance(payload, list) else [payload]
    if not rows:
        return jsonify(error="No invoices supplied"), 400
    if len(rows) > MAX_BATCH:
        return jsonify(error=f"At most {MAX_BATCH} invoices per request"), 400
    try:
        return jsonify(predict_rows(rows))
    except BadRequest as exc:
        return jsonify(error=str(exc)), 400


@app.get("/health")
def health():
    return jsonify(status="ok", model=artifact["metadata"])


if __name__ == "__main__":
    app.run(
        host=os.environ.get("HOST", "127.0.0.1"),
        port=int(os.environ.get("PORT", "5000")),
        debug=os.environ.get("FLASK_DEBUG") == "1",
    )
