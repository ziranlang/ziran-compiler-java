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
