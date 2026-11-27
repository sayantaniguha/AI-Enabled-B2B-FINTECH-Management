"""Feature engineering shared by the training notebook and the Flask API.

Keeping one implementation here means the model sees exactly the same
features at training time and at prediction time.
"""

from __future__ import annotations

from typing import Any

import numpy as np
import pandas as pd
from sklearn.model_selection import KFold

# The dataset brief fixes the conversion rate at 1 CAD = 0.7 USD.
CAD_TO_USD = 0.7

DATE_COLUMNS = ["posting_date", "baseline_create_date", "document_create_date", "due_in_date", "clear_date"]

CATEGORICAL_FEATURES = ["business_code", "cust_payment_terms"]
NUMERIC_FEATURES = [
    "log_amount_usd",
    "is_cad",
    "terms_days",
    "post_to_due_days",
    "create_to_post_days",
    "due_month",
    "due_day",
    "due_dayofweek",
    "post_month",
    "post_dayofweek",
    "cust_mean_delay",
    "cust_median_delay",
    "cust_std_delay",
    "cust_late_ratio",
    "cust_invoice_count",
]
FEATURE_COLUMNS = CATEGORICAL_FEATURES + NUMERIC_FEATURES

CUSTOMER_STAT_COLUMNS = [
    "cust_mean_delay",
    "cust_median_delay",
    "cust_std_delay",
    "cust_late_ratio",
    "cust_invoice_count",
]

# Shrinks a customer's average towards the global average when the customer
# has only a few invoices, so one unusual payment doesn't dominate.
SMOOTHING = 5.0


def parse_date(value: Any) -> pd.Timestamp:
    """Parse the date formats seen in the CSV and in the servlet's JSON.

    Accepts {"year":..,"month":..,"day":..} objects (Gson's LocalDate output),
    8-digit numbers such as 20200126 or 20200126.0, and ISO strings.
    """
    if isinstance(value, dict):
        return pd.Timestamp(int(value["year"]), int(value["month"]), int(value["day"]))
    if value is None or (not isinstance(value, str) and pd.isna(value)):
        return pd.NaT
    if isinstance(value, (int, float, np.integer, np.floating)):
        value = str(int(value))
    text = str(value).strip()
    if not text:
        return pd.NaT
    if len(text) == 8 and text.isdigit():
        return pd.to_datetime(text, format="%Y%m%d")
    return pd.to_datetime(text)


def normalize_customer(series: pd.Series) -> pd.Series:
    """Customer numbers arrive as '0200769623' (CSV) or 200769623 (Java long)."""
    text = series.astype(str).str.strip().str.upper()
    text = text.str.replace(r"\.0$", "", regex=True).str.lstrip("0")
    return text.replace("", "0")


def standardize(raw: pd.DataFrame) -> pd.DataFrame:
    """Clean raw invoice rows (CSV or API) into typed columns."""
    out = pd.DataFrame(index=raw.index)
    out["business_code"] = raw["business_code"].astype(str).str.strip()
    out["cust_number"] = normalize_customer(raw["cust_number"])
    out["name_customer"] = raw.get("name_customer", pd.Series("", index=raw.index)).astype(str).str.strip()
    out["cust_payment_terms"] = raw["cust_payment_terms"].astype(str).str.strip()
    out["invoice_currency"] = raw["invoice_currency"].astype(str).str.strip().str.upper()

    amount = pd.to_numeric(raw["total_open_amount"], errors="coerce")
    out["amount_usd"] = np.where(out["invoice_currency"] == "CAD", amount * CAD_TO_USD, amount)

    for col in DATE_COLUMNS:
        if col in raw:
            out[col] = pd.to_datetime(raw[col].map(parse_date))
        else:
            out[col] = pd.NaT

    # The model was trained on baseline_create_date; fall back to the document
    # create date when a caller doesn't send it.
    out["baseline_create_date"] = out["baseline_create_date"].fillna(out["document_create_date"])
    return out


def delay_days(std: pd.DataFrame) -> pd.Series:
    """Target: days between the due date and the date the invoice was cleared."""
    return (std["clear_date"] - std["due_in_date"]).dt.days.astype(float)


def _customer_table(customers: pd.Series, delays: pd.Series, global_mean: float) -> pd.DataFrame:
    frame = pd.DataFrame({"cust": customers.to_numpy(), "delay": delays.to_numpy()})
    grouped = frame.groupby("cust")["delay"]
    count = grouped.size()
    table = pd.DataFrame(
        {
            "cust_mean_delay": (grouped.sum() + SMOOTHING * global_mean) / (count + SMOOTHING),
            "cust_median_delay": grouped.median(),
            "cust_std_delay": grouped.std().fillna(0.0),
            "cust_late_ratio": grouped.apply(lambda d: float((d > 0).mean())),
            "cust_invoice_count": count.astype(float),
        }
    )
    return table


def fit_customer_stats(std: pd.DataFrame, target: pd.Series) -> tuple[pd.DataFrame, dict[str, float]]:
    """Per-customer payment history, learned from labelled rows only."""
    global_stats = {
        "cust_mean_delay": float(target.mean()),
        "cust_median_delay": float(target.median()),
        "cust_std_delay": float(target.std()),
        "cust_late_ratio": float((target > 0).mean()),
        "cust_invoice_count": 0.0,
    }
    table = _customer_table(std["cust_number"], target, global_stats["cust_mean_delay"])
    return table, global_stats


def apply_customer_stats(std: pd.DataFrame, table: pd.DataFrame, global_stats: dict[str, float]) -> pd.DataFrame:
    joined = table.reindex(std["cust_number"].to_numpy())
    joined.index = std.index
    for col in CUSTOMER_STAT_COLUMNS:
        joined[col] = joined[col].fillna(global_stats[col])
    return joined[CUSTOMER_STAT_COLUMNS]


def out_of_fold_customer_stats(
    std: pd.DataFrame, target: pd.Series, n_splits: int = 5, random_state: int = 42
) -> pd.DataFrame:
    """Customer stats for training rows, each computed without the row itself.

    Using in-sample averages would let a row "see" its own target, which makes
    the feature look far more useful in training than it is on new invoices.
    """
    result = pd.DataFrame(index=std.index, columns=CUSTOMER_STAT_COLUMNS, dtype=float)
    folds = KFold(n_splits=n_splits, shuffle=True, random_state=random_state)
    for fit_idx, apply_idx in folds.split(std):
        fit_rows, apply_rows = std.iloc[fit_idx], std.iloc[apply_idx]
        table, global_stats = fit_customer_stats(fit_rows, target.iloc[fit_idx])
        result.iloc[apply_idx] = apply_customer_stats(apply_rows, table, global_stats).to_numpy()
    return result


def build_features(std: pd.DataFrame, customer_stats: pd.DataFrame) -> pd.DataFrame:
    """Model inputs. Everything here is known when the invoice is created."""
    X = pd.DataFrame(index=std.index)
    X["business_code"] = std["business_code"]
    X["cust_payment_terms"] = std["cust_payment_terms"]
    X["log_amount_usd"] = np.log1p(std["amount_usd"].clip(lower=0))
    X["is_cad"] = (std["invoice_currency"] == "CAD").astype(int)
    X["terms_days"] = (std["due_in_date"] - std["baseline_create_date"]).dt.days
    X["post_to_due_days"] = (std["due_in_date"] - std["posting_date"]).dt.days
    X["create_to_post_days"] = (std["posting_date"] - std["baseline_create_date"]).dt.days
    X["due_month"] = std["due_in_date"].dt.month
    X["due_day"] = std["due_in_date"].dt.day
    X["due_dayofweek"] = std["due_in_date"].dt.day_of_week
    X["post_month"] = std["posting_date"].dt.month
    X["post_dayofweek"] = std["posting_date"].dt.day_of_week
    X = X.join(customer_stats)
    return X[FEATURE_COLUMNS]


def aging_bucket(days_late: float) -> str:
    """Bucket a predicted delay (days after the due date).

    Rounds to whole days first, the same way the predicted payment date does,
    so the bucket and the date always agree.
    """
    days_late = round(float(days_late))
    if days_late <= 0:
        return "On time"
    if days_late <= 15:
        return "1-15"
    if days_late <= 30:
        return "16-30"
    if days_late <= 45:
        return "31-45"
    if days_late <= 60:
        return "46-60"
    return "Greater than 60"
