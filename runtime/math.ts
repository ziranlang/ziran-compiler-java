// What java.lang.Math, Float and Double calculate, where one operation of a number is not enough.

import { $floatText } from "../boxes.ts";
import { java_f32, java_float_bits, java_i32 } from "../numeric.c";
import { $builderDecimal } from "../../../shared/jvm/builders.ts";

const arithmetic = (why: string): never => {
  throw new Error("ArithmeticException: " + why);
};

export function $mathChecked(x: number): number {
  if (x < -2147483648 || x > 2147483647) arithmetic("integer overflow");
  return x | 0;
}
export function $mathAbsExact(x: number): number {
  if (x === -2147483648) arithmetic("Overflow to represent absolute value of Integer.MIN_VALUE");
  return Math.abs(x);
}
export function $mathAddExact(x: number, y: number): number {
  return $mathChecked(x + y);
}
export function $mathSubtractExact(x: number, y: number): number {
  return $mathChecked(x - y);
}
export function $mathMultiplyExact(x: number, y: number): number {
  return $mathChecked(x * y);
}
export function $mathClamp(x: number, low: number, high: number): number {
  if (low > high) throw new Error("IllegalArgumentException: " + low + " > " + high);
  return Math.min(high, Math.max(x, low));
}
export function $mathClampReal(x: number, low: number, high: number, bits: number): number {
  const text = bits === 32 ? $floatText : $builderDecimal;
  if (low !== low || high !== high)
    throw new Error("IllegalArgumentException: " + (low !== low ? "min" : "max") + " is NaN");
  if (low > high || (low === 0 && high === 0 && 1 / low > 1 / high))
    throw new Error("IllegalArgumentException: " + text(low) + " > " + text(high));
  return Math.min(high, Math.max(x, low));
}
export function $mathFloorDiv(x: number, y: number): number {
  if (y === 0) arithmetic("/ by zero");
  return Math.floor(x / y) | 0;
}
export function $mathFloorMod(x: number, y: number): number {
  if (y === 0) arithmetic("/ by zero");
  const rest = (x % y) | 0;
  return rest !== 0 && (rest ^ y) < 0 ? (rest + y) | 0 : rest;
}
export function $mathCeilDiv(x: number, y: number): number {
  if (y === 0) arithmetic("/ by zero");
  return Math.ceil(x / y) | 0;
}
export function $mathCeilMod(x: number, y: number): number {
  if (y === 0) arithmetic("/ by zero");
  return (x - y * Math.ceil(x / y)) | 0;
}
export function $mathDivideExact(x: number, y: number): number {
  if (y === 0) arithmetic("/ by zero");
  return $mathChecked(Math.trunc(x / y));
}
export function $mathFloorDivExact(x: number, y: number): number {
  if (y === 0) arithmetic("/ by zero");
  return $mathChecked(Math.floor(x / y));
}
export function $mathCeilDivExact(x: number, y: number): number {
  if (y === 0) arithmetic("/ by zero");
  return $mathChecked(Math.ceil(x / y));
}
/** The nearest int, a half upwards. */
export function $mathRound(x: number): number {
  return java_i32(Math.round(x));
}
/** The nearest long as a number. */
export function $mathRoundLong(x: number): number {
  return x !== x
    ? 0
    : Math.max(-9223372036854775808, Math.min(9223372036854775807, Math.round(x))) + 0;
}
export function $mathRint(x: number): number {
  if (!Number.isFinite(x) || x === 0) return x;
  const low = Math.floor(x),
    part = x - low;
  const whole = part < 0.5 || (part === 0.5 && low % 2 === 0) ? low : low + 1;
  return whole === 0 && x < 0 ? -0 : whole;
}
export function $mathCopySign(x: number, y: number): number {
  return y < 0 || (y === 0 && 1 / y < 0) ? -Math.abs(x) : Math.abs(x);
}
export function $mathExponent(x: number, bits: number): number {
  const most = bits === 32 ? 127 : 1023;
  if (!Number.isFinite(x)) return most + 1;
  const size = Math.abs(x);
  if (size < 2 ** (1 - most)) return -most;
  let power = Math.floor(Math.log2(size));
  if (2 ** power > size) power--;
  else if (2 ** (power + 1) <= size) power++;
  return power;
}
export function $mathUlp(x: number, bits: number): number {
  if (!Number.isFinite(x)) return Math.abs(x);
  const power = $mathExponent(x, bits);
  return 2 ** (bits === 32 ? Math.max(-126, power) - 23 : Math.max(-1022, power) - 52);
}
export function $mathNext(x: number, y: number, bits: number): number {
  if (x !== x || y !== y) return NaN;
  if (x === y) return y;
  const up = y > x;
  if (!Number.isFinite(x)) {
    const most = bits === 32 ? 3.4028234663852886e38 : 1.7976931348623157e308;
    return x < 0 ? -most : most;
  }
  const power = $mathExponent(x, bits);
  let step = $mathUlp(x, bits);
  if (power > (bits === 32 ? -126 : -1022) && Math.abs(x) === 2 ** power && up === x < 0) step /= 2;
  const next = up ? x + step : x - step;
  return next === 0 && x < 0 ? -0 : next;
}
export function $mathScalb(x: number, y: number): number {
  if (x === 0 || !Number.isFinite(x)) return x;
  if (y > 2099) return x < 0 ? -Infinity : Infinity;
  if (y < -2099) return x < 0 ? -0 : 0;
  while (y > 1023) {
    x *= 2 ** 1023;
    y -= 1023;
  }
  while (y < -1022) {
    x *= 2 ** -512;
    y += 512;
  }
  return x * 2 ** y;
}
export function $mathRemainder(x: number, y: number): number {
  if (!Number.isFinite(x) || y !== y || y === 0) return NaN;
  if (!Number.isFinite(y) || x === 0) return x;
  const size = Math.abs(y),
    both = Math.abs(x) % (2 * size),
    rest = both % size;
  const near = rest > size - rest || (rest === size - rest && both >= size) ? rest - size : rest;
  return x < 0 ? -near : near;
}

/** Float.floatToIntBits, for which every NaN is the same. */
export function $floatBits(x: number): number {
  return x !== x ? 2143289344 : java_float_bits(x);
}
/** Float.floatToFloat16 and Float.float16ToFloat. */
export function $halfBits(x: number): number {
  const view = new DataView(new ArrayBuffer(2));
  view.setFloat16(0, java_f32(x));
  return view.getInt16(0);
}
export function $halfFloat(x: number): number {
  const view = new DataView(new ArrayBuffer(2));
  view.setInt16(0, x);
  return view.getFloat16(0);
}
export function $mathHex(x: number, bits: number): string {
  if (bits === 32) x = java_f32(x);
  if (x !== x) return "NaN";
  const sign = x < 0 || (x === 0 && 1 / x < 0) ? "-" : "";
  if (!Number.isFinite(x)) return sign + "Infinity";
  if (x === 0) return sign + "0x0.0p0";
  const bias = bits === 32 ? 127 : 1023,
    power = $mathExponent(x, bits),
    small = power === -bias,
    scale = small ? 1 - bias : power;
  let digits = "",
    rest = Math.abs(x) / 2 ** scale - (small ? 0 : 1);
  do {
    rest *= 16;
    const digit = Math.floor(rest);
    digits += "0123456789abcdef".charAt(digit);
    rest -= digit;
  } while (rest > 0);
  return sign + (small ? "0x0." : "0x1.") + digits + "p" + scale;
}
