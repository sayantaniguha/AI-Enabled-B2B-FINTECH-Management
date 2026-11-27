import { API_URL, PREDICT_URL } from "./config";

/** An error whose message is safe to show to the user. */
export class ApiError extends Error {
  constructor(message, status) {
    super(message);
    this.name = "ApiError";
    this.status = status;
  }
}

/** Form-encodes an object; arrays become repeated keys and empty values are left out. */
export function toForm(values) {
  const params = new URLSearchParams();
  for (const [key, value] of Object.entries(values)) {
    const list = Array.isArray(value) ? value : [value];
    for (const item of list) {
      if (item !== undefined && item !== null && String(item).trim() !== "") {
        params.append(key, String(item).trim());
      }
    }
  }
  return params;
}

async function post(url, { form, json, signal } = {}) {
  const init = { method: "POST", signal, headers: {} };
  if (form) {
    init.body = toForm(form);
    init.headers["Content-Type"] = "application/x-www-form-urlencoded";
  } else if (json !== undefined) {
    init.body = JSON.stringify(json);
    init.headers["Content-Type"] = "application/json";
  }

  let response;
  try {
    response = await fetch(url, init);
  } catch (error) {
    if (error.name === "AbortError") throw error;
    // url may be relative (e.g. "/hrc/api/load" behind the Docker proxy), so resolve it first
    throw new ApiError(`Can't reach ${new URL(url, window.location.href).host}. Is that server running?`, 0);
  }

  const text = await response.text();
  let body = null;
  try {
    body = text ? JSON.parse(text) : null;
  } catch {
    body = null;
  }
  if (!response.ok) {
    // 502-504 come from a proxy (like the Docker setup's nginx) when the service behind it is down
    const fallback = [502, 503, 504].includes(response.status)
      ? `The server isn't responding (HTTP ${response.status}). Is it running?`
      : `Request failed (HTTP ${response.status})`;
    throw new ApiError(body?.message || body?.error || fallback, response.status);
  }
  return body;
}

// ---- Servlet API --------------------------------------------------------------------------------

export async function loadInvoices({ page, pageSize, orderBy, desc, filters }, signal) {
  const body = await post(`${API_URL}/api/load`, {
    signal,
    form: {
      offset: page * pageSize,
      limit: pageSize,
      order_by_column: orderBy,
      sort_desc: desc,
      ...filters,
    },
  });
  return body.data;
}

export function countInvoices(filters, signal) {
  return post(`${API_URL}/api/CountServlet`, { form: filters, signal });
}

export function addInvoice(values) {
  return post(`${API_URL}/api/add`, { form: values });
}

export function updateInvoice(slNo, { invoice_currency, cust_payment_terms }) {
  return post(`${API_URL}/api/update`, { form: { sl_no: slNo, invoice_currency, cust_payment_terms } });
}

export function deleteInvoices(slNos) {
  return post(`${API_URL}/api/delete`, { form: { sl_no: slNos } });
}

export function savePrediction(slNo, agingBucket, predictedDate) {
  return post(`${API_URL}/api/Predict`, {
    form: { sl_no: slNo, aging_bucket: agingBucket, predicted: predictedDate },
  });
}

/** Customers and open amount per business code. Every range bound is optional. */
export function businessSummary(ranges, signal) {
  return post(`${API_URL}/Combined`, { form: ranges, signal });
}

/** Invoice count per currency, e.g. {CAD: 3828, USD: 45011}. */
export function currencyCounts(currency, signal) {
  return post(`${API_URL}/api/PieChart`, { form: { invoice_curr: currency }, signal });
}

// ---- Prediction API (Flask) ---------------------------------------------------------------------

/** Sends invoice rows to the model; returns [{sl_no, predicted_payment_date, aging_bucket, ...}]. */
export function predictPaymentDates(invoices) {
  return post(`${PREDICT_URL}/predict`, { json: invoices });
}
