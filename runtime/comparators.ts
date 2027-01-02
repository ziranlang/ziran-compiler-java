// Comparator and its combinations.
import { $JavaFn } from "./functions.ts";
import { $javaCompare } from "./objects.ts";

export const $comparator = (f: any): $JavaFn => new $JavaFn(f);
export const $comparing = (key: any, call: string, order?: any): $JavaFn => {
  if (key === null || order === null) throw new Error("NullPointerException");
  return $comparator((a: any, b: any) => {
    const x = key[call](a),
      y = key[call](b);
    return order === undefined ? $javaCompare(x, y) : order.compare(x, y);
  });
};
export const $thenBy = (first: any, second: any): $JavaFn => {
  if (second === null) throw new Error("NullPointerException");
  return $comparator((a: any, b: any) => first.compare(a, b) || second.compare(a, b));
};
export const $reversed = (order: any): $JavaFn =>
  $comparator((a: any, b: any) => order.compare(b, a));
export const $nullsAt = (order: any, sign: number): $JavaFn =>
  $comparator((a: any, b: any) =>
    a === null
      ? b === null
        ? 0
        : sign
      : b === null
        ? -sign
        : order === null
          ? 0
          : order.compare(a, b)
  );
export const $naturalOrder = $comparator($javaCompare);
export const $caseOrder = $comparator((a: any, b: any) => {
  const n = Math.min(a.length, b.length);
  for (let i = 0; i < n; i++) {
    let x = a.charAt(i).toUpperCase(),
      y = b.charAt(i).toUpperCase();
    if (x !== y) {
      x = x.toLowerCase();
      y = y.toLowerCase();
      if (x !== y) return x.charCodeAt(0) - y.charCodeAt(0);
    }
  }
  return a.length - b.length;
});
