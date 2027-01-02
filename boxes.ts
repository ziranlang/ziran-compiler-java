// The classes of java.lang for numbers: their objects, texts and static methods.
import { java_f32 as $javaF32, java_i32 as $javaI32 } from "./numeric.c";

export function $builderDecimal(n: number): string {
  if (n === 0) return 1 / n < 0 ? "-0.0" : "0.0";
  if (!Number.isFinite(n)) return String(n);
  const sign = n < 0 ? "-" : "";
  const value = n < 0 ? -n : n;
  let s = String(value);
  if (value < 1e-321 && s.indexOf(".") < 0) s = value.toExponential(1);
  if (value >= 0.001 && value < 10000000) return sign + s + (value % 1 === 0 ? ".0" : "");
  const e = s.indexOf("e");
  let exp = e < 0 ? 0 : Number(s.substring(e + 1));
  if (e >= 0) s = s.substring(0, e);
  let dot = s.indexOf(".");
  if (dot < 0) dot = s.length;
  else s = s.substring(0, dot) + s.substring(dot + 1);
  exp += dot - 1;
  while (s.length > 1 && s.startsWith("0")) {
    s = s.substring(1);
    exp--;
  }
  while (s.length > 1 && s.endsWith("0")) s = s.substring(0, s.length - 1);
  return sign + s.charAt(0) + "." + (s.length === 1 ? "0" : s.substring(1)) + "E" + exp;
}

export function $floatText(x: number): string {
  if (Number.isInteger(x) && x !== 0 && Math.abs(x) < 1e7) return x + ".0";
  if (!Number.isFinite(x) || x === 0) return $builderDecimal(x);
  let from = 2;
  // A float with all its bits that has a text of six digits or less is nearest to it.
  if (Math.abs(x) >= 1.1754944e-38) {
    const short = Number(x.toExponential(5));
    if ($javaF32(short) === x) return $builderDecimal(short);
    from = 7;
  }
  for (let p = from; p < 9; p++) {
    const e = x.toExponential(p - 1);
    const v = Number(e);
    if ($javaF32(v) !== x) continue;
    const k = p - 1 - Number(e.substring(e.indexOf("e") + 1));
    const t = Math.abs(k < 0 ? x / 10 ** -k : x * 10 ** k),
      low = Math.floor(t);
    if (t - low === 0.5 && low % 2 === 0) {
      const w = (x < 0 ? -1 : 1) * Number(low + "e" + -k);
      if ($javaF32(w) === x) return $builderDecimal(w);
    }
    return $builderDecimal(v);
  }
  return $builderDecimal(Number(x.toPrecision(9)));
}

export function $boxCompare(t: string, a: any, b: any): number {
  if (t === "Byte" || t === "Short" || t === "Character") return a - b;
  if (a === b) {
    if (a === 0 && 1 / a !== 1 / b) return 1 / a < 0 ? -1 : 1;
    return 0;
  }
  if (a !== a) return b !== b ? 0 : 1;
  if (b !== b) return -1;
  return a < b ? -1 : 1;
}
let $hashBits: DataView | null = null;
export function $boxHash(t: string, v: any): number {
  if (t === "Boolean") return v ? 1231 : 1237;
  if (typeof v === "bigint") {
    const b: bigint = v;
    return Number(BigInt.asIntN(32, b ^ (b >> 32n)));
  }
  if (t === "Long") return (v | 0) ^ ((v - (v >>> 0)) / 4294967296);
  if (t === "Float" || t === "Double") {
    const single = t === "Float";
    if (v !== v) return single ? 0x7fc00000 : 0x7ff80000;
    if ($hashBits === null) $hashBits = new DataView(new ArrayBuffer(8));
    const bits = $hashBits;
    if (single) {
      bits.setFloat32(0, v);
      return bits.getInt32(0);
    }
    bits.setFloat64(0, v);
    return bits.getInt32(0) ^ bits.getInt32(4);
  }
  return v | 0;
}

function $boxWidth(t: string): number {
  return t === "Byte" ? 8 : t === "Short" || t === "Character" ? 16 : t === "Long" ? 64 : 32;
}
function $boxInt(
  s: string,
  radix: number,
  width: number,
  unsigned: boolean,
  decode: boolean
): number {
  let i = 0;
  const neg = s.charAt(0) === "-";
  if (neg || s.charAt(0) === "+") i++;
  if (decode) {
    if (s.charAt(i) === "#") {
      radix = 16;
      i++;
    } else if (s.charAt(i) === "0" && i + 1 < s.length) {
      i++;
      radix = 8;
      if (s.charAt(i) === "x" || s.charAt(i) === "X") {
        radix = 16;
        i++;
      }
    }
  }
  const bad = (): never => {
    throw new Error(
      'NumberFormatException: For input string: "' +
        s +
        '"' +
        (radix === 10 ? "" : " under radix " + radix)
    );
  };
  if (i === s.length || radix < 2 || radix > 36 || (neg && unsigned)) bad();
  const limit =
    width === 64
      ? 9007199254740991
      : unsigned
        ? 4294967295
        : width === 32
          ? 2147483648
          : width === 16
            ? 32768
            : 128;
  let n = 0;
  for (; i < s.length; i++) {
    const x = s.charCodeAt(i);
    const d =
      x >= 48 && x <= 57 ? x - 48 : x >= 65 && x <= 90 ? x - 55 : x >= 97 && x <= 122 ? x - 87 : -1;
    if (d < 0 || d >= radix) bad();
    n = n * radix + d;
    if (n > limit || (!unsigned && !neg && width !== 64 && n === limit)) bad();
  }
  if (neg) n = -n;
  return width === 32 ? n | 0 : n;
}
function $boxDigits(n: number, base: number, unsigned: boolean, width: number): string {
  if (base < 2 || base > 36) base = 10;
  const negative = n < 0 && !unsigned;
  if (negative) n = -n;
  let hi = 0;
  if (unsigned && n < 0) {
    hi = width === 64 ? 4294967295 + (n - (n >>> 0)) / 4294967296 + 1 : 0;
    n = n >>> 0;
  }
  let out = "";
  do {
    const rem = hi % base;
    hi = (hi - rem) / base;
    const both = rem * 4294967296 + n;
    const digit = both % base;
    out = "0123456789abcdefghijklmnopqrstuvwxyz".charAt(digit) + out;
    n = (both - digit) / base;
  } while (hi > 0 || n > 0);
  return negative ? "-" + out : out;
}
export function $boxString(t: string, v: any): string {
  if (t === "Character") {
    if (v < 0 || v > 1114111) throw new Error("IllegalArgumentException");
    if (v < 65536) return String.fromCharCode(v);
    return String.fromCharCode(55296 + ((v - 65536) >> 10), 56320 + (v & 1023));
  }
  if (t === "Float") return $floatText(v);
  if (t === "Double") return $builderDecimal(v);
  return String(v);
}
/** The object of a number with its class. An Integer needs none. */
export class $PrimitiveBox {
  $box: string;
  v: any;
  constructor(t: string, v: any) {
    this.$box = t;
    this.v = v;
  }
  intValue(): number {
    return this.$box === "Float" || this.$box === "Double"
      ? $javaI32(this.v)
      : typeof this.v === "bigint"
        ? Number(BigInt.asIntN(32, BigInt(this.v)))
        : this.v | 0;
  }
  byteValue(): number {
    return (this.intValue() << 24) >> 24;
  }
  shortValue(): number {
    return (this.intValue() << 16) >> 16;
  }
  charValue(): number {
    return this.v;
  }
  booleanValue(): boolean {
    return this.v;
  }
  longValue(): any {
    return typeof this.v === "bigint" ? this.v : this.v - (this.v % 1);
  }
  floatValue(): number {
    return $javaF32(Number(this.v));
  }
  doubleValue(): number {
    return Number(this.v);
  }
  compareTo(other: any): number {
    if (other === null) $null();
    return $boxCompare(this.$box, this.v, other.$box ? other.v : other);
  }
  equals(other: any): boolean {
    if (other === null || other === undefined) return false;
    if (other.$box)
      return this.$box === other.$box && $boxCompare(this.$box, this.v, other.v) === 0;
    return this.$box === "Integer" && typeof other === "number" && this.v === other;
  }
  toString(): string {
    return $boxString(this.$box, this.v);
  }
  hashCode(): number {
    return $boxHash(this.$box, this.v);
  }
  isNaN(): boolean {
    return this.v !== this.v;
  }
  isInfinite(): boolean {
    return this.v !== 0 && 1 / this.v === 0;
  }
}

export function $null(): never {
  throw new Error("NullPointerException");
}

export function $boxFloat(v: number): $PrimitiveBox {
  return new $PrimitiveBox("Float", v);
}

export function $boxDouble(v: number): $PrimitiveBox {
  return new $PrimitiveBox("Double", v);
}

/** Java has one object for each of the small values of the other classes. */
function small(kept: $PrimitiveBox[], t: string, v: any): $PrimitiveBox {
  const known = kept[v + 128];
  if (known !== undefined) return known;
  const made = new $PrimitiveBox(t, v);
  while (kept.length <= v + 128) kept.push(undefined as any);
  kept[v + 128] = made;
  return made;
}

const longs: $PrimitiveBox[] = [],
  shorts: $PrimitiveBox[] = [],
  bytes: $PrimitiveBox[] = [],
  characters: $PrimitiveBox[] = [];

export function $boxLong(v: any): $PrimitiveBox {
  return typeof v === "number" && v >= -128 && v < 128
    ? small(longs, "Long", v)
    : new $PrimitiveBox("Long", v);
}

export function $boxShort(v: number): $PrimitiveBox {
  return v >= -128 && v < 128 ? small(shorts, "Short", v) : new $PrimitiveBox("Short", v);
}

export function $boxByte(v: number): $PrimitiveBox {
  return small(bytes, "Byte", v);
}

export function $boxCharacter(v: number): $PrimitiveBox {
  return v < 128 ? small(characters, "Character", v) : new $PrimitiveBox("Character", v);
}

/** The value of the class `t` for a plain value of unknown origin. */
export function $boxNumber(t: string, v: any): any {
  if (v === null || v === undefined || v.$box) return v ?? null;
  switch (t) {
    case "Integer":
    case "Boolean":
      return v;
    case "Float":
    case "Double":
      return new $PrimitiveBox(t, Number(v));
    case "Long":
      return $boxLong(v);
    case "Short":
      return $boxShort(v);
    case "Byte":
      return $boxByte(v);
  }
  return $boxCharacter(v);
}

/** What code in another language gets, which knows only plain numbers. */
export function $plain(v: any): any {
  return v instanceof $PrimitiveBox ? v.v : v;
}

/** The plain value of an object of one of these classes. */
export function $unbox(v: any): number {
  return typeof v === "number" ? v : v === null || v === undefined ? $null() : v.$box ? v.v : v;
}

/** The same for a Long, which can be a big integer. */
export function $unboxLong(v: any): any {
  return v === null || v === undefined ? $null() : v.$box ? v.v : v;
}

/** An object with the methods of java.lang.Number. */
export function $asNumber(v: any): any {
  return typeof v === "number"
    ? new $PrimitiveBox(Number.isInteger(v) ? "Integer" : "Double", v)
    : typeof v === "bigint"
      ? new $PrimitiveBox("Long", v)
      : (v ?? $null());
}

/** Whether `v` is a number of the class `t`. */
export function $boxIs(t: string, v: any): boolean {
  if (v === null || v === undefined) return false;
  if (t === "Number")
    return typeof v === "number" || typeof v === "bigint" || v.$box
      ? v.$box !== "Character" && v.$box !== "Boolean"
      : typeof v.doubleValue === "function" && typeof v.longValue === "function";
  if (typeof v === "bigint") return t === "Long";
  if (typeof v === "number")
    return Number.isInteger(v) ? t === "Integer" : t === "Float" || t === "Double";
  return v.$box === t;
}

/** What a cast to the class `t` gives. */
export function $castBox(t: string, v: any): any {
  if (v === null || v === undefined) return null;
  if (!$boxIs(t, v)) throw new Error("ClassCastException");
  return t === "Number" ? v : v.$box ? (t === "Integer" ? v.v : v) : $boxNumber(t, v);
}

function $bitOp(op: string, v: number, arg: number, width: number): number {
  const bits: number[] = [];
  const high = (v - (v >>> 0)) / 4294967296;
  for (let i = 0; i < width; i++) bits.push(i < 32 ? (v >>> i) & 1 : (high >>> (i - 32)) & 1);
  let count = 0;
  let first = -1;
  let last = -1;
  for (let i = 0; i < width; i++)
    if (bits[i]) {
      count++;
      if (first === -1) first = i;
      last = i;
    }
  if (op === "bitCount") return count;
  if (op === "numberOfLeadingZeros") return width - 1 - last;
  if (op === "numberOfTrailingZeros") return first < 0 ? width : first;
  const distance = arg & (width - 1);
  let out = 0;
  let cursor = 0;
  const output: number[] = [];
  const upper = (arg - (arg >>> 0)) / 4294967296;
  for (let i = 0; i < width; i++) {
    const mask = i < 32 ? (arg >>> i) & 1 : (upper >>> (i - 32)) & 1;
    if (op === "compress") {
      if (mask) output[cursor++] = bits[i];
    } else if (op === "expand") output[i] = mask ? bits[cursor++] : 0;
    else if (op === "highestOneBit") output[i] = i === last ? 1 : 0;
    else if (op === "lowestOneBit") output[i] = i === first ? 1 : 0;
    else {
      const j =
        op === "reverse"
          ? width - 1 - i
          : op === "reverseBytes"
            ? width - 8 - (i & ~7) + (i & 7)
            : op === "rotateLeft"
              ? (i + width - distance) % width
              : (i + distance) % width;
      output[i] = bits[j];
    }
  }
  for (let i = width - 1; i >= 0; i--) out = out * 2 + (output[i] ? (i === width - 1 ? -1 : 1) : 0);
  return out;
}
/** The number that Double.parseDouble() reads. */
function realOf(text: string): number {
  if (text === null) $null();
  const all = text.trim();
  if (all === "") throw new Error("NumberFormatException: empty String");
  const plain = /^([+-]?(?:\d+\.?\d*|\.\d+)(?:[eE][+-]?\d+)?)[fFdD]?$/.exec(all);
  if (plain !== null) return Number(plain[1]);
  const hex = /^([+-]?)0[xX]([0-9a-fA-F]*)\.?([0-9a-fA-F]*)[pP]([+-]?\d+)[fFdD]?$/.exec(all);
  if (hex !== null && hex[2] + hex[3] !== "") {
    const digits = BigInt("0x" + hex[2] + hex[3]);
    const value = Number(digits) * 2 ** (Number(hex[4]) - 4 * hex[3].length);
    return hex[1] === "-" ? -value : value;
  }
  const signed = all.charAt(0) === "-" || all.charAt(0) === "+" ? all.substring(1) : all;
  if (signed === "NaN") return NaN;
  if (signed === "Infinity") return all.charAt(0) === "-" ? -Infinity : Infinity;
  throw new Error('NumberFormatException: For input string: "' + text + '"');
}

export function $compareWhole(a: number, b: number): number {
  return a < b ? -1 : a > b ? 1 : 0;
}

export function $compareLong(a: any, b: any): number {
  return a < b ? -1 : a > b ? 1 : 0;
}

export function $wrapper(t: string, op: string, ...args: any[]): any {
  const x = args[0];
  const y = args[1];
  const width = $boxWidth(t);
  const floating = t === "Float" || t === "Double";
  const truth = t === "Boolean";
  if (op === "new" || op === "decode" || op === "valueOf" || op.startsWith("parse")) {
    let v = x;
    if (truth) v = typeof x === "string" ? x.toLowerCase() === "true" : x === true;
    else if (floating) {
      v = typeof x === "string" ? realOf(x) : Number(x);
      if (t === "Float") v = $javaF32(v);
    } else if (typeof x === "string") {
      const range = args.length === 4;
      const s = range ? x.substring(y, args[2]) : x;
      v = $boxInt(
        s,
        range ? args[3] : args.length === 2 ? y : 10,
        width,
        op.startsWith("parseUnsigned"),
        op === "decode"
      );
    }
    if (op.startsWith("parse")) return v;
    return op === "new" ? new $PrimitiveBox(t, v) : $boxNumber(t, v);
  }
  if (op === "compare") return $boxCompare(t, x, y);
  if (op === "hashCode") return $boxHash(t, x);
  if (op === "toString" && args.length === 1) return $boxString(t, x);
  if (op === "logicalAnd") return x && y;
  if (op === "logicalOr") return x || y;
  if (op === "logicalXor") return x !== y;
  if (op === "isNaN") return x !== x;
  if (op === "isInfinite") return x !== 0 && 1 / x === 0;
  if (op === "isFinite") return x === x && (x === 0 || 1 / x !== 0);
  if (op === "signum") return x === 0 ? 0 : x < 0 ? -1 : 1;
  if (op === "max" || op === "min" || op === "sum") {
    if (x !== x || y !== y) return x + y;
    const n = op === "sum" ? x + y : $boxCompare(t, x, y) > 0 === (op === "max") ? x : y;
    return t === "Float" ? $javaF32(n) : t === "Integer" ? n | 0 : n;
  }
  if (op.endsWith("String"))
    return $boxDigits(
      x,
      op === "toHexString"
        ? 16
        : op === "toBinaryString"
          ? 2
          : op === "toOctalString"
            ? 8
            : args.length === 2
              ? y
              : 10,
      op !== "toString",
      width
    );
  const mask = width === 8 ? 255 : 65535;
  const a = width < 32 ? x & mask : width === 32 ? x >>> 0 : x;
  const b = width < 32 ? y & mask : width === 32 ? y >>> 0 : y;
  if (op === "toUnsignedInt" || op === "toUnsignedLong") return a;
  if (op === "compareUnsigned")
    return width === 64 && a < 0 !== b < 0 ? (a < 0 ? 1 : -1) : $boxCompare(t, a, b);
  if (op === "divideUnsigned" || op === "remainderUnsigned") {
    if (b === 0) throw new Error("ArithmeticException");
    const r = a % b;
    const q = op === "divideUnsigned" ? (a - r) / b : r;
    return width === 32 ? q | 0 : q;
  }
  const result = $bitOp(op, x, args.length > 1 ? y : 0, width);
  return t === "Character" ? result & 65535 : result;
}
