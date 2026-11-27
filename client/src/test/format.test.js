import { describe, expect, it } from "vitest";
import { EMPTY, formatAmount, formatDate, formatValue } from "../format";

describe("formatDate", () => {
  it("pads the API's {year, month, day} objects", () => {
    expect(formatDate({ year: 2020, month: 2, day: 1 })).toBe("2020-02-01");
  });

  it("passes strings through and shows a dash for missing dates", () => {
    expect(formatDate("2020-04-16")).toBe("2020-04-16");
    expect(formatDate(null)).toBe(EMPTY);
    expect(formatDate(undefined)).toBe(EMPTY);
  });
});

describe("formatAmount / formatValue", () => {
  it("formats amounts with two decimals and separators", () => {
    expect(formatAmount(54273.2)).toBe("54,273.20");
    expect(formatAmount(null)).toBe(EMPTY);
  });

  it("keeps zero but blanks empty values", () => {
    expect(formatValue(0)).toBe("0");
    expect(formatValue("")).toBe(EMPTY);
  });
});
