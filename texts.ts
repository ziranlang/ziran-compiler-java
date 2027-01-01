// The methods of java.lang.String that programs call most. Each takes the text first. A
// text of the program can be null; what an argument stands for depends on its type.

type Text = string;
/** A text, or a CharSequence of the program or the library. */
type Sequence = any;

function absent(): never {
  throw new Error("NullPointerException");
}

function outside(message: string): never {
  throw new Error("StringIndexOutOfBoundsException: " + message);
}

function plain(value: Sequence): string {
  return typeof value === "string" ? value : value === null ? absent() : value.toString();
}

export function equals(text: Text, other: unknown): boolean {
  if (text === null) absent();
  return text === other;
}

export function contentEquals(text: Text, other: Sequence): boolean {
  if (text === null) absent();
  return text === plain(other);
}

function foldedUnit(unit: number): number {
  if (unit < 128) return unit >= 65 && unit <= 90 ? unit + 32 : unit;
  const upper = String.fromCharCode(unit).toUpperCase();
  const one = upper.length === 1 ? upper : String.fromCharCode(unit);
  const lower = one.toLowerCase();
  return lower.length === 1 ? lower.charCodeAt(0) : one.charCodeAt(0);
}

export function compareToIgnoreCase(text: Text, other: Text): number {
  const size = text.length < other.length ? text.length : other.length;
  for (let i = 0; i < size; i++) {
    const a = text.charCodeAt(i),
      b = other.charCodeAt(i);
    if (a !== b) {
      const difference = foldedUnit(a) - foldedUnit(b);
      if (difference !== 0) return difference;
    }
  }
  return text.length - other.length;
}

export function equalsIgnoreCase(text: Text, other: Text | null): boolean {
  if (text === null) absent();
  return (
    text === other ||
    (other !== null && text.length === other.length && compareToIgnoreCase(text, other) === 0)
  );
}

export function compareTo(text: Text, other: Text): number {
  if (text === null || other === null) absent();
  const size = text.length < other.length ? text.length : other.length;
  for (let i = 0; i < size; i++) {
    const difference = text.charCodeAt(i) - other.charCodeAt(i);
    if (difference !== 0) return difference;
  }
  return text.length - other.length;
}

export function contains(text: Text, other: Sequence): boolean {
  return text.indexOf(plain(other)) >= 0;
}

export function startsWith(text: Text, start: Text, from: number = 0): boolean {
  if (from < 0) return start === null ? absent() : false;
  return text.length - from >= start.length && text.startsWith(start, from);
}

export function endsWith(text: Text, end: Text): boolean {
  if (end === null) absent();
  return text.endsWith(end);
}

/** What indexOf looks for: a text or the number of a character. */
function sought(value: string | number): string {
  if (typeof value !== "number") return value === null ? absent() : value;
  return value < 0 || value > 1114111 ? "" : String.fromCodePoint(value);
}

export function indexOf(text: Text, value: string | number, from: number = 0, to?: number): number {
  const wanted = sought(value);
  if (typeof value === "number" && wanted === "") return -1;
  if (to !== undefined) {
    if (from < 0 || to < from || to > text.length)
      outside("begin " + from + ", end " + to + ", length " + text.length);
    const found = text.substring(from, to).indexOf(wanted);
    return found < 0 ? -1 : found + from;
  }
  if (from > text.length) return wanted.length > 0 ? -1 : text.length;
  return text.indexOf(wanted, from < 0 ? 0 : from);
}

export function lastIndexOf(text: Text, value: string | number, from?: number): number {
  const wanted = sought(value);
  if (typeof value === "number" && wanted === "") return -1;
  if (from === undefined) return text.lastIndexOf(wanted);
  return from < 0 ? -1 : text.lastIndexOf(wanted, from);
}

export function replace(text: Text, old: Sequence | number, other: Sequence | number): string {
  const wanted = typeof old === "number" ? String.fromCharCode(old) : plain(old);
  const put = typeof other === "number" ? String.fromCharCode(other) : plain(other);
  let found = text.indexOf(wanted);
  if (found < 0) return text;
  let out = "",
    at = 0;
  if (wanted.length === 0) {
    for (; at < text.length; at++) out += put + text.charAt(at);
    return out + put;
  }
  for (; found >= 0; found = text.indexOf(wanted, at)) {
    out += text.substring(at, found) + put;
    at = found + wanted.length;
  }
  return out + text.substring(at);
}

/** Whether the language of a locale tells i with a dot from i without one. */
function dotted(locale: any): boolean {
  if (locale === null) absent();
  const language: string = locale.getLanguage();
  return language === "tr" || language === "az";
}

export function toLowerCase(text: Text, locale?: any): string {
  return locale !== undefined && dotted(locale)
    ? text.split("I").join("\u0131").split("\u0130").join("i").toLowerCase()
    : text.toLowerCase();
}

export function toUpperCase(text: Text, locale?: any): string {
  return locale !== undefined && dotted(locale)
    ? text.split("i").join("\u0130").toUpperCase()
    : text.toUpperCase();
}

export function subSequence(text: Text, start: number, end: number): string {
  return substring(text, start, end);
}

export function substring(text: Text, start: number, end: number = text.length): string {
  if (start < 0 || end > text.length || start > end)
    outside("Range [" + start + ", " + end + ") out of bounds for length " + text.length);
  return text.substring(start, end);
}

export function concat(text: Text, other: Text): string {
  if (text === null || other === null) absent();
  return text + other;
}

export function repeat(text: Text, count: number): string {
  if (count < 0) throw new Error("IllegalArgumentException: count is negative: " + count);
  return text.repeat(count);
}

export function toCharArray(text: Text): number[] {
  const units: number[] = new Array<number>(text.length);
  for (let i = 0; i < text.length; i++) units[i] = text.charCodeAt(i);
  return units;
}

export function hashCode(text: Text): number {
  let hash = 0;
  for (let i = 0; i < text.length; i++) hash = (31 * hash + text.charCodeAt(i)) | 0;
  return hash;
}

/** The characters that Java's strip removes. */
function white(unit: number): boolean {
  if (unit <= 32) return unit === 32 || (unit >= 9 && unit <= 13) || (unit >= 28 && unit <= 31);
  if (unit < 5760) return false;
  return (
    unit === 5760 ||
    (unit >= 8192 && unit <= 8202 && unit !== 8199) ||
    unit === 8232 ||
    unit === 8233 ||
    unit === 8287 ||
    unit === 12288
  );
}

function first(text: Text): number {
  let at = 0;
  while (at < text.length && white(text.charCodeAt(at))) at++;
  return at;
}

function last(text: Text, from: number): number {
  let at = text.length;
  while (at > from && white(text.charCodeAt(at - 1))) at--;
  return at;
}

export function trim(text: Text): string {
  let start = 0,
    end = text.length;
  while (start < end && text.charCodeAt(start) <= 32) start++;
  while (end > start && text.charCodeAt(end - 1) <= 32) end--;
  return end - start === text.length ? text : text.substring(start, end);
}

export function strip(text: Text): string {
  const start = first(text);
  return text.substring(start, last(text, start));
}

export function stripLeading(text: Text): string {
  return text.substring(first(text));
}

export function stripTrailing(text: Text): string {
  return text.substring(0, last(text, 0));
}

export function isBlank(text: Text): boolean {
  return first(text) === text.length;
}
