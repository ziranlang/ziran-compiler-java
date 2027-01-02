// Native methods of the classes in library/ that need what only the language runtime has.

export function java_weakable(value: any): boolean {
  return (typeof value === "object" && value !== null) || typeof value === "function";
}

export function java_weakOf(value: any): any {
  return new WeakRef(value);
}

export function java_weakGet(reference: any): any {
  const value = reference.deref();
  return value === undefined ? null : value;
}

export function java_fieldInt(owner: any, name: string): number {
  return owner[name];
}

export function java_fieldPutInt(owner: any, name: string, value: number): void {
  owner[name] = value;
}

export function java_fieldLong(owner: any, name: string): any {
  return owner[name];
}

export function java_fieldPutLong(owner: any, name: string, value: any): void {
  owner[name] = value;
}

export function java_fieldAny(owner: any, name: string): any {
  return owner[name];
}

export function java_fieldPutAny(owner: any, name: string, value: any): void {
  owner[name] = value;
}

/** The point, the sign between groups of digits and the zero of a language. */
export function java_textSymbols(language: string): string {
  const signs = [".", ",", "0"];
  for (const part of new Intl.NumberFormat(language).formatToParts(1234567.5)) {
    if (part.type === "decimal") signs[0] = part.value;
    if (part.type === "group") signs[1] = part.value;
  }
  const zero = new Intl.NumberFormat(language).format(0);
  if (zero.length === 1) signs[2] = zero;
  return signs.join("");
}
