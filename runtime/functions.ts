// Functions as objects of java.util.function.

export class $JavaFn {
  hyperlinkUpdate(e: any) {
    this.call(e);
  }
  undoableEditHappened(e: any) {
    this.call(e);
  }
  handleEvent(e: any): void {
    this.call(e);
  }
  acceptNode(n: any): number {
    return this.call(n);
  }
  vetoableChange(e: any) {
    this.call(e);
  }
  exceptionThrown(e: any) {
    this.call(e);
  }
  handleNotification(e: any, h: any): void {
    this.call(e, h);
  }
  isNotificationEnabled(e: any): boolean {
    return this.call(e);
  }
  serviceRevoked(e: any) {
    this.call(e);
  }
  propertyChange(e: any) {
    this.call(e);
  }
  hierarchyChanged(e: any) {
    this.call(e);
  }
  mouseWheelMoved(e: any) {
    this.call(e);
  }
  tableChanged(e: any): void {
    this.call(e);
  }
  caretUpdate(e: any): void {
    this.call(e);
  }
  valueChanged(e: any): void {
    this.call(e);
  }
  isLoggable(r: any): boolean {
    return this.call(r);
  }
  print(g: any, p: any, i: number): number {
    return this.call(g, p, i);
  }
  actionPerformed(event: any): void {
    this.call(event);
  }
  itemStateChanged(event: any): void {
    this.call(event);
  }
  stateChanged(event: any): void {
    this.call(event);
  }
  adjustmentValueChanged(event: any): void {
    this.call(event);
  }
  equals(v: unknown): boolean {
    return this === v;
  }
  run(): void {
    this.call();
  }
  call: any;
  constructor(f: any) {
    this.call = f;
  }
  apply(...a: any[]): any {
    return a.length === 2 ? this.call(a[0], a[1]) : this.call(a[0]);
  }
  applyAsInt(...a: any[]): number {
    return this.apply(a[0], a[1]) | 0;
  }
  applyAsLong(...a: any[]): any {
    return this.apply(a[0], a[1]);
  }
  applyAsDouble(...a: any[]): number {
    return this.apply(a[0], a[1]);
  }
  accept(...a: any[]) {
    this.call(a[0], a[1]);
  }
  test(...a: any[]): boolean {
    return this.call(a[0], a[1]);
  }
  compare(a: any, b: any): number {
    return this.call(a, b);
  }
  get(): any {
    return this.call();
  }
  getAsBoolean(): boolean {
    return this.call();
  }
  getAsDouble(): number {
    return this.call();
  }
  getAsInt(): number {
    return this.call();
  }
  getAsLong(): any {
    return this.call();
  }
  compose(before: $JavaFn): $JavaFn {
    if (before === null) throw new Error("NullPointerException");
    const fn = this.call;
    return new $JavaFn((x: any) => fn(before.call(x)));
  }
  andThen(after: $JavaFn): $JavaFn {
    if (after === null) throw new Error("NullPointerException");
    const fn = this.call;
    return new $JavaFn((x: any, y: any) => after.call(fn(x, y)));
  }
  chainConsumer(after: $JavaFn): $JavaFn {
    if (after === null) throw new Error("NullPointerException");
    const fn = this.call;
    return new $JavaFn((x: any, y: any) => {
      fn(x, y);
      after.call(x, y);
    });
  }
  negate(): $JavaFn {
    const fn = this.call;
    return new $JavaFn((x: any, y: any) => !fn(x, y));
  }
  and(other: $JavaFn): $JavaFn {
    if (other === null) throw new Error("NullPointerException");
    const fn = this.call;
    return new $JavaFn((x: any, y: any) => fn(x, y) && other.test(x, y));
  }
  or(other: $JavaFn): $JavaFn {
    if (other === null) throw new Error("NullPointerException");
    const fn = this.call;
    return new $JavaFn((x: any, y: any) => fn(x, y) || other.test(x, y));
  }
}
export function $makeFn(op: string, a?: any): $JavaFn {
  if (op === "identity") return new $JavaFn((x: any) => x);
  if (op === "isEqual")
    return new $JavaFn((x: any) =>
      a === null
        ? x === null
        : typeof a === "object" && typeof a.equals === "function"
          ? a.equals(x)
          : a === x
    );
  if (a === null) throw new Error("NullPointerException");
  if (op === "not") return a.negate();
  return new $JavaFn((x: any, y: any) =>
    (op === "minBy" ? a.compare(x, y) <= 0 : a.compare(x, y) >= 0) ? x : y
  );
}

/** A lambda that can tell its interface, for programs that ask. */
export class $KnownFn extends $JavaFn {
  kind: string;
  constructor(f: any, kind: string) {
    super(f);
    this.kind = kind;
  }
}
