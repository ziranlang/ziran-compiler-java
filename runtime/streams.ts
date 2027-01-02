// Views of input and output.
import { $builderPoint } from "../../../shared/jvm/builders.ts";

export const $views = new WeakMap<any, any>();
export const $plainInput = (s: any): any => {
  if (s === null || s === undefined || s.read) return s;
  let view = $views.get(s);
  if (!view) {
    view = {
      $java: s,
      chars: !s.available,
      read: (a?: any, o: number = 0, n?: number): number =>
        a === undefined ? s.read$$arity0() : s.read$$arity3(a, o, n === undefined ? a.length : n),
      readLine: (): any => s.readLine(),
      ready: (): boolean => s.ready(),
      readAllBytes: (): any => s.readAllBytes(),
      available: (): number => s.available(),
      skip: (n: number): number => s.skip(n),
      mark: (n: number): void => s.mark(n),
      reset: (): void => s.reset(),
      markSupported: (): boolean => s.markSupported(),
      close: (): void => s.close()
    };
    $views.set(s, view);
  }
  return view;
};
export const $plainOutput = (d: any): any => {
  if (d === null || d === undefined || d.write) return d;
  let view = $views.get(d);
  if (!view) {
    const chars = !d.write$$arity3;
    view = {
      $java: d,
      chars,
      write: (v: any, o: number = 0, n?: number): void => {
        if (typeof v === "number") d.write$$int(v);
        else if (typeof v === "string") d.write$$String(v);
        else {
          const c = n === undefined ? v.length : n;
          if (chars) d.write$$char$array$$int$$int(v, o, c);
          else d.write$$arity3(v, o, c);
        }
      },
      append: (v: any, o?: number, n?: number): any => {
        if (typeof v === "number") d.append$$char(v);
        else if (o === undefined) d.append$$CharSequence(v);
        else d.append$$arity3(v, o, n);
        return view;
      },
      flush: (): void => d.flush(),
      close: (): void => d.close()
    };
    $views.set(d, view);
  }
  return view;
};
export function $utfBytes(text: string, modified: boolean): number[] {
  let a: number[] = [];
  for (let i = 0; i < text.length; i++) {
    let c = text.charCodeAt(i);
    if (!modified && c >= 55296 && c < 57344) {
      const low = text.charCodeAt(i + 1);
      if (c < 56320 && low >= 56320 && low < 57344) {
        c = 65536 + (c - 55296) * 1024 + low - 56320;
        i++;
      } else c = 63;
    }
    if (c < 128 && (!modified || c !== 0)) a.push(c);
    else {
      if (c < 2048) a.push(192 | (c >> 6));
      else {
        if (c < 65536) a.push(224 | (c >> 12));
        else {
          a.push(240 | (c >> 18));
          a.push(128 | ((c >> 12) & 63));
        }
        a.push(128 | ((c >> 6) & 63));
      }
      a.push(128 | (c & 63));
    }
  }
  return a;
}
export function $utfText(bytes: number[]): string {
  let s = "";
  for (let i = 0; i < bytes.length; i++) {
    let c = bytes[i] & 255;
    if (c >= 128) {
      let n = c >= 194 && c < 224 ? 1 : c >= 224 && c < 240 ? 2 : c >= 240 && c < 245 ? 3 : 0;
      const min = n === 1 ? 128 : n === 2 ? 2048 : 65536;
      c = n === 0 ? 65533 : c & (n === 1 ? 31 : n === 2 ? 15 : 7);
      while (n > 0 && i + 1 < bytes.length && (bytes[i + 1] & 192) === 128) {
        c = c * 64 + (bytes[++i] & 63);
        n--;
      }
      if (n !== 0 || c < min || c > 1114111 || (c >= 55296 && c < 57344)) c = 65533;
    }
    s += $builderPoint(c);
  }
  return s;
}
export const $streamMethods = (v: any, made: any): any => {
  for (let p = made; p && p !== Object.prototype; p = Object.getPrototypeOf(p))
    for (const k of Object.getOwnPropertyNames(p)) {
      if (k === "constructor" || k in v) continue;
      if (typeof made[k] === "function")
        v[k] = (...a: any[]): any => {
          const r = made[k](...a);
          return r === made ? v : r;
        };
      else if (k.startsWith("[[java:")) v[k] = true;
    }
  return v;
};
export const $libraryInput = (T: any, B: any, v: any): any => {
  if (v === null || v === undefined || v.read$$arity3) return v;
  if (v.$java) return v.$java;
  const s = new T();
  s.source = {
    one: () => v.read(),
    many: (a: any, o: number, n: number) => v.read(a, o, n),
    left: () => (v.available ? v.available() : v.ready && v.ready() ? 1 : 0),
    close: () => v.close()
  };
  return B ? B(s, v) : $streamMethods(v, s);
};
export const $libraryOutput = (T: any, B: any, v: any): any => {
  if (v === null || v === undefined || v.write$$int) return v;
  if (v.$java) return v.$java;
  const s = new T();
  s.target = {
    one: (c: number) => v.write(c),
    many: (a: any, o: number, n: number) => v.write(a, o, n),
    flush: () => v.flush(),
    close: () => v.close()
  };
  return B ? B(s, v) : $streamMethods(v, s);
};
