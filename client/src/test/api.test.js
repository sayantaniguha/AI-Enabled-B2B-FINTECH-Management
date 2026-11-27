import { describe, expect, it, vi } from "vitest";
import { ApiError, deleteInvoices, loadInvoices, predictPaymentDates, toForm } from "../api";

function mockFetch(status, body) {
  return vi.spyOn(globalThis, "fetch").mockResolvedValue(
    new Response(typeof body === "string" ? body : JSON.stringify(body), { status }),
  );
}

describe("toForm", () => {
  it("drops empty values and repeats array keys", () => {
    expect(toForm({ a: "1", b: "", c: null, d: [3, 4], e: false }).toString()).toBe("a=1&d=3&d=4&e=false");
  });
});

describe("loadInvoices", () => {
  it("posts paging, sorting and only the filters that are set", async () => {
    const fetch = mockFetch(200, { code: 0, count: 1, data: [{ sl_no: 1 }] });
    const rows = await loadInvoices({
      page: 2,
      pageSize: 25,
      orderBy: "due_in_date",
      desc: true,
      filters: { doc_id: "", invoice_id: "", cust_number: "0200", business_year: "2020" },
    });

    expect(rows).toEqual([{ sl_no: 1 }]);
    const [url, init] = fetch.mock.calls[0];
    expect(url).toBe("http://localhost:8080/hrc/api/load");
    expect(init.method).toBe("POST");
    expect(init.body.toString()).toBe(
      "offset=50&limit=25&order_by_column=due_in_date&sort_desc=true&cust_number=0200&business_year=2020",
    );
  });

  it("surfaces the server's error message", async () => {
    mockFetch(400, { code: 1, message: "Cannot sort by `x`" });
    await expect(loadInvoices({ page: 0, pageSize: 10, orderBy: "x", desc: false, filters: {} })).rejects.toThrow(
      "Cannot sort by `x`",
    );
  });

  it("explains when the server can't be reached", async () => {
    vi.spyOn(globalThis, "fetch").mockRejectedValue(new TypeError("Failed to fetch"));
    const error = await loadInvoices({ page: 0, pageSize: 10, orderBy: "sl_no", desc: false, filters: {} }).catch((e) => e);
    expect(error).toBeInstanceOf(ApiError);
    expect(error.message).toBe("Can't reach localhost:8080. Is that server running?");
  });

  it("explains a proxy error when the service behind it is down", async () => {
    mockFetch(502, "<html>Bad Gateway</html>");
    await expect(loadInvoices({ page: 0, pageSize: 10, orderBy: "sl_no", desc: false, filters: {} })).rejects.toThrow(
      "The server isn't responding (HTTP 502). Is it running?",
    );
  });
});

describe("other endpoints", () => {
  it("deletes several invoices in one request", async () => {
    const fetch = mockFetch(200, { code: 0, deleted: 2 });
    await deleteInvoices([4, 9]);
    expect(fetch).toHaveBeenCalledTimes(1);
    expect(fetch.mock.calls[0][1].body.toString()).toBe("sl_no=4&sl_no=9");
  });

  it("sends invoices to the prediction API as JSON", async () => {
    const fetch = mockFetch(200, [{ sl_no: 4, predicted_payment_date: "2020-04-18", aging_bucket: "1-15" }]);
    await predictPaymentDates([{ sl_no: 4 }]);
    const [url, init] = fetch.mock.calls[0];
    expect(url).toBe("http://127.0.0.1:5000/predict");
    expect(init.headers["Content-Type"]).toBe("application/json");
    expect(JSON.parse(init.body)).toEqual([{ sl_no: 4 }]);
  });
});
