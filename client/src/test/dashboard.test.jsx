import { describe, expect, it, vi } from "vitest";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import App from "../App";
import { SLOW_LOAD_MS } from "../views/InvoiceDashboard";

const date = (year, month, day) => ({ year, month, day });

// sl_no values deliberately don't match row positions: the old Predict button
// looked rows up with rowData[sl_no - 1] and sent the wrong invoice.
const ROWS = [
  {
    sl_no: 41, business_code: "U001", cust_number: "0200769623", name_customer: "WAL-MAR corp",
    clear_date: null, business_year: 2020, doc_id: "1930438491", posting_date: date(2020, 3, 2),
    document_create_date: date(2020, 3, 1), due_in_date: date(2020, 3, 17), invoice_currency: "USD",
    document_type: "RV", posting_id: 1, total_open_amount: 54273.28, baseline_create_date: date(2020, 3, 2),
    cust_payment_terms: "NAH4", invoice_id: 1930438491, isOpen: 1, aging_bucket: null, predicted: null,
  },
  {
    sl_no: 87, business_code: "CA02", cust_number: "CCCA02", name_customer: "SYSC llc",
    clear_date: null, business_year: 2020, doc_id: "2960623488", posting_date: date(2020, 3, 30),
    document_create_date: date(2020, 3, 30), due_in_date: date(2020, 4, 10), invoice_currency: "CAD",
    document_type: "RV", posting_id: 1, total_open_amount: 2309.79, baseline_create_date: date(2020, 3, 31),
    cust_payment_terms: "CA10", invoice_id: 2960623488, isOpen: 1, aging_bucket: null, predicted: null,
  },
];

/** Fake backend: routes by URL and records every request. */
function mockBackend(overrides = {}) {
  const calls = [];
  vi.spyOn(globalThis, "fetch").mockImplementation(async (url, init) => {
    const path = new URL(url).pathname;
    const body = init.body instanceof URLSearchParams ? init.body : init.body ? JSON.parse(init.body) : null;
    calls.push({ path, body });
    const reply = (status, json) => new Response(JSON.stringify(json), { status });
    if (overrides[path]) return overrides[path](body, reply);
    switch (path) {
      case "/hrc/api/load":
        return reply(200, { code: 0, count: ROWS.length, data: ROWS });
      case "/hrc/api/CountServlet":
        return reply(200, ROWS.length);
      case "/predict":
        return reply(200, body.map((row) => ({ sl_no: row.sl_no, predicted_payment_date: "2020-04-18", aging_bucket: "1-15" })));
      case "/hrc/api/Predict":
        return reply(200, { code: 0, message: "Prediction saved" });
      case "/hrc/api/delete":
        return reply(200, { code: 0, deleted: body.getAll("sl_no").length });
      default:
        return reply(404, { message: `unexpected ${path}` });
    }
  });
  return calls;
}

const requestsTo = (calls, path) => calls.filter((c) => c.path === path);

// "Predict" or "Predict (2)", but not the "Predicted payment date" column header
const PREDICT_BUTTON = /^Predict( \(\d+\))?$/;

async function renderLoaded() {
  render(<App />);
  await screen.findByText("WAL-MAR corp");
}

describe("Invoice dashboard", () => {
  it("loads invoices with readable dates and amounts", async () => {
    mockBackend();
    await renderLoaded();

    const row = screen.getByText("WAL-MAR corp").closest("tr");
    expect(within(row).getByText("2020-03-17")).toBeInTheDocument();
    expect(within(row).getByText("54,273.28")).toBeInTheDocument();
    // The baseline column shows the baseline date (the old grid repeated the document create date)
    expect(within(row).getByText("2020-03-02", { selector: "td:nth-child(16)" })).toBeInTheDocument();
    expect(screen.getByText("1–2 of 2")).toBeInTheDocument(); // formatted count
  });

  it("predicts the selected invoice and saves the result", async () => {
    const user = userEvent.setup();
    const calls = mockBackend();
    await renderLoaded();

    const predict = screen.getByRole("button", { name: PREDICT_BUTTON});
    expect(predict).toBeDisabled();

    await user.click(screen.getByRole("checkbox", { name: "Select invoice 2960623488" }));
    expect(predict).toHaveTextContent("Predict (1)");
    await user.click(predict);

    await screen.findByText("Predicted payment dates for 1 invoice");
    const [sent] = requestsTo(calls, "/predict");
    expect(sent.body).toHaveLength(1);
    expect(sent.body[0].doc_id).toBe("2960623488");

    const [saved] = requestsTo(calls, "/hrc/api/Predict");
    expect(saved.body.toString()).toBe("sl_no=87&aging_bucket=1-15&predicted=2020-04-18");
    await waitFor(() => expect(requestsTo(calls, "/hrc/api/load")).toHaveLength(2)); // grid refreshed
  });

  it("shows the prediction API's error instead of failing silently", async () => {
    const user = userEvent.setup();
    mockBackend({ "/predict": (_body, reply) => reply(400, { error: "item 0 is missing: due_in_date" }) });
    await renderLoaded();

    await user.click(screen.getByRole("checkbox", { name: "Select invoice 1930438491" }));
    await user.click(screen.getByRole("button", { name: PREDICT_BUTTON}));
    expect(await screen.findByText("Prediction failed: item 0 is missing: due_in_date")).toBeInTheDocument();
  });

  it("searches by customer number after the user stops typing", async () => {
    const user = userEvent.setup();
    const calls = mockBackend();
    await renderLoaded();

    await user.type(screen.getByRole("textbox", { name: "Search customer number" }), "CCCA");
    await waitFor(() => {
      const last = requestsTo(calls, "/hrc/api/load").at(-1);
      expect(last.body.get("cust_number")).toBe("CCCA");
      expect(last.body.get("offset")).toBe("0");
    });
    // Debounced: one search request, not one per keystroke
    expect(requestsTo(calls, "/hrc/api/load").filter((c) => c.body.get("cust_number"))).toHaveLength(1);
    expect(screen.getByText("Customer: CCCA")).toBeInTheDocument();
  });

  it("sorts when a column header is clicked", async () => {
    const user = userEvent.setup();
    const calls = mockBackend();
    await renderLoaded();

    await user.click(screen.getByRole("button", { name: "Due date" }));
    await waitFor(() => expect(requestsTo(calls, "/hrc/api/load").at(-1).body.get("order_by_column")).toBe("due_in_date"));
    await user.click(screen.getByRole("button", { name: "Due date" }));
    await waitFor(() => expect(requestsTo(calls, "/hrc/api/load").at(-1).body.get("sort_desc")).toBe("true"));
  });

  it("deletes all selected invoices in one request after confirming", async () => {
    const user = userEvent.setup();
    const calls = mockBackend();
    await renderLoaded();

    await user.click(screen.getByRole("checkbox", { name: "Select all invoices on this page" }));
    await user.click(screen.getByRole("button", { name: "Delete" }));
    const dialog = await screen.findByRole("dialog", { name: "Delete 2 invoices?" });
    await user.click(within(dialog).getByRole("button", { name: "Delete" }));

    await screen.findByText("Deleted 2 invoices");
    const deletes = requestsTo(calls, "/hrc/api/delete");
    expect(deletes).toHaveLength(1);
    expect(deletes[0].body.getAll("sl_no")).toEqual(["41", "87"]);
  });

  it("only enables Edit for exactly one selected invoice", async () => {
    const user = userEvent.setup();
    mockBackend();
    await renderLoaded();

    const edit = screen.getByRole("button", { name: "Edit" });
    expect(edit).toBeDisabled();
    await user.click(screen.getByRole("checkbox", { name: "Select invoice 1930438491" }));
    expect(edit).toBeEnabled();
    await user.click(screen.getByRole("checkbox", { name: "Select invoice 2960623488" }));
    expect(edit).toBeDisabled();
  });

  it("explains when the servlet API is down, and retries", async () => {
    const user = userEvent.setup();
    let fail = true;
    mockBackend({
      "/hrc/api/load": (_body, reply) =>
        fail ? Promise.reject(new TypeError("Failed to fetch")) : reply(200, { code: 0, count: 2, data: ROWS }),
    });
    render(<App />);

    expect(await screen.findByText("Can't reach localhost:8080. Is that server running?")).toBeInTheDocument();
    fail = false;
    await user.click(screen.getByRole("button", { name: "Retry" }));
    expect(await screen.findByText("WAL-MAR corp")).toBeInTheDocument();
  });

  it("remembers the colour mode", async () => {
    const user = userEvent.setup();
    mockBackend();
    await renderLoaded();

    await user.click(screen.getByRole("button", { name: "Switch to light mode" }));
    expect(localStorage.getItem("colorMode")).toBe("light");
    expect(screen.getByRole("button", { name: "Switch to dark mode" })).toBeInTheDocument();
  });

  it("explains a slow first load (a sleeping demo server) and clears the note once data arrives", async () => {
    let answer;
    mockBackend({
      "/hrc/api/load": (_body, reply) =>
        new Promise((resolve) => {
          answer = () => resolve(reply(200, { code: 0, count: 2, data: ROWS }));
        }),
    });
    render(<App />);

    expect(screen.queryByText(/takes about a minute to wake up/)).not.toBeInTheDocument();
    expect(await screen.findByText(/takes about a minute to wake up/, {}, { timeout: SLOW_LOAD_MS + 2000 })).toBeInTheDocument();

    answer();
    await screen.findByText("WAL-MAR corp");
    expect(screen.queryByText(/takes about a minute to wake up/)).not.toBeInTheDocument();
  }, SLOW_LOAD_MS + 6000);
});
