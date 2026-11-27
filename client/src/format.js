export const EMPTY = "—";

const pad = (n) => String(n).padStart(2, "0");

/** The API sends dates as {year, month, day}; show them as yyyy-mm-dd. */
export function formatDate(value) {
  if (value == null || value === "") return EMPTY;
  if (typeof value === "string") return value;
  return `${value.year}-${pad(value.month)}-${pad(value.day)}`;
}

const amountFormat = new Intl.NumberFormat("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
const compactFormat = new Intl.NumberFormat("en-US", { notation: "compact", maximumFractionDigits: 1 });
const countFormat = new Intl.NumberFormat("en-US");

export function formatAmount(value) {
  return value == null || value === "" ? EMPTY : amountFormat.format(Number(value));
}

export function formatCompact(value) {
  return compactFormat.format(Number(value));
}

export function formatCount(value) {
  return countFormat.format(Number(value));
}

export function formatValue(value) {
  return value == null || value === "" ? EMPTY : String(value);
}
