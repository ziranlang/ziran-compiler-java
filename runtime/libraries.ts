// What crosses between Java code and a library.
import { $jdkLocale } from "./locales.ts";

export const $sequenceText = (v: any): any => (v === null || v === undefined ? v : v.toString());
export const $libraryItems = (v: any): any => {
  if (v === null || v === undefined || Array.isArray(v)) return v;
  const a: any[] = [];
  for (const i = v.iterator(); i.hasNext();) a.push(i.next());
  return a;
};
export const $libraryMap = (v: any): any => {
  if (v === null || v === undefined || v instanceof Map) return v;
  const m = new Map<any, any>();
  for (const i = v.entrySet().iterator(); i.hasNext();) {
    const e = i.next();
    m.set(e.getKey(), e.getValue());
  }
  return m;
};
export const $javaItems = (T: any, v: any): any => {
  if (v === null || v === undefined) return v;
  const c = new T();
  if (Array.isArray(v) || v instanceof Set)
    v.forEach((x: any) => {
      c.add(x);
    });
  else for (const i = v.iterator(); i.hasNext();) c.add(i.next());
  return c;
};
export const $libraryKeys = (v: any): any[] => {
  const a: any[] = [];
  for (const i = v.__map.keys(); i.hasNext();) a.push(i.next());
  return a;
};
export const $libraryMaps = new WeakMap<any, any>();
export const $javaMap = (T: any, L: any, M: any, v: any): any => {
  if (v === null || v === undefined) return v;
  if (!(v instanceof Map) && !$libraryKeys(v).some((k: any) => Array.isArray(v.get(k)))) {
    let m = $libraryMaps.get(v);
    if (!m) {
      m = new M();
      m.store = {
        has: (k: any) => v.containsKey(k),
        read: (k: any) => v.get(k),
        write: (k: any, x: any) => {
          v.put(k, x);
        },
        drop: (k: any) => {
          v.remove(k);
        },
        clear: () => {
          v.clear();
        },
        size: () => v.size(),
        names: () => $libraryKeys(v)
      };
      $libraryMaps.set(v, m);
    }
    return m;
  }
  const m = new T(),
    put = (x: any, k: any): void => {
      m.put(k, Array.isArray(x) ? $javaItems(L, x) : x);
    };
  if (v instanceof Map) v.forEach(put);
  else $libraryKeys(v).forEach((k: any) => put(v.get(k), k));
  return m;
};
export const $javaRandom = (v: any): any => {
  if (v && !v.nextInt$$arity0) {
    v.nextInt$$arity0 = () => v.nextInt();
    v.nextInt$$arity1 = (n: number) => v.nextInt(n);
    v.nextInt$$arity2 = (a: number, b: number) => a + v.nextInt(b - a);
  }
  return v;
};
export const $javaLocale = (v: any): any =>
  v === null || v === undefined || v instanceof $jdkLocale
    ? v
    : new $jdkLocale(v.getLanguage(), v.getCountry(), v.getVariant());
export const $javaFile = (F: any, v: any): any =>
  v === null || v === undefined || v instanceof F
    ? v
    : new F("$new 0", typeof v === "string" ? v : v.getPath());
export const $fileFilter = (F: any, v: any): any =>
  v === null || v === undefined ? v : { accept: (f: any) => v.accept($javaFile(F, f)) };
export const $nameFilter = (F: any, v: any): any =>
  v === null || v === undefined
    ? v
    : { accept: (f: any, name: string) => v.accept($javaFile(F, f), name) };
