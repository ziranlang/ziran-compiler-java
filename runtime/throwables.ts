// Errors: their classes, causes and texts.

export type $JavaException = $JavaThrowable;
export type $JavaRuntimeException = $JavaThrowable;
export class $JavaThrowable extends Error {
  typeName: string;
  cause: $JavaThrowable | null;
  suppressedErrors: any[] = [];
  causeInitialized: boolean;
  constructor(
    name: string,
    message: string | null,
    cause: $JavaThrowable | null,
    locked: boolean = true
  ) {
    super();
    this.typeName = name;
    this.message = message as any;
    this.cause = cause;
    this.causeInitialized = locked;
  }
  initCause(c: any): any {
    if (this.causeInitialized) throw new Error("IllegalStateException");
    if (c === this) throw new Error("IllegalArgumentException");
    this.cause = c;
    this.causeInitialized = true;
    return this;
  }
  addSuppressed(e: any) {
    if (e === this) throw new Error("IllegalArgumentException");
    if (e === null) throw new Error("NullPointerException");
    this.suppressedErrors.push(e);
  }
  getSuppressed(): any[] {
    return this.suppressedErrors.slice();
  }
  getMessage(): string {
    return this.message;
  }
  getLocalizedMessage(): string {
    return this.getMessage();
  }
  getCause(): $JavaThrowable {
    return this.cause as $JavaThrowable;
  }
  get name(): string {
    const t = this.typeName;
    return t.substring(Math.max(t.lastIndexOf("."), t.lastIndexOf("$")) + 1);
  }
  toString(): string {
    const m = this.getLocalizedMessage();
    return m === null ? this.typeName : this.typeName + ": " + m;
  }
}
export function $withCause(name: string, cause: any, text: (e: any) => string): $JavaThrowable {
  return new $JavaThrowable(name, cause === null ? null : text(cause), cause);
}
export function $errorName(e: any): string {
  if (
    typeof e.typeName !== "string" &&
    typeof e.message === "string" &&
    e.message.startsWith("stack overflow")
  )
    return "StackOverflowError";
  let n: string =
    typeof e.typeName === "string"
      ? e.typeName
      : typeof e.name === "string" && e.name !== "Error"
        ? e.name
        : e.message;
  const at = n.indexOf("Exception: ");
  if (at > 0 && n.indexOf(" ") === at + 10) n = n.substring(0, at + 9);
  if (n === "Array index out of bounds") return "ArrayIndexOutOfBoundsException";
  if (n === "TypeError") return "NullPointerException";
  return n.substring(n.lastIndexOf(".") + 1);
}
export function $thrown(v: any): boolean {
  return (
    v instanceof Error ||
    (typeof v.name === "string" &&
      "message" in v &&
      (v.name.endsWith("Exception") || v.name.endsWith("Error")))
  );
}
export function $errorMessage(e: any): any {
  if (typeof e.getMessage === "function") return e.getMessage();
  const n = $errorName(e);
  if (n === "ArithmeticException" && e.message === n) return "/ by zero";
  const m = e.message;
  if (m === undefined || m === null || m === n || n === "StackOverflowError") return null;
  return m.startsWith(n + ": ") ? m.substring(n.length + 2) : m;
}
export function $errorClass(e: any): string {
  if (typeof e.typeName === "string") return e.typeName;
  const n = $errorName(e);
  return (
    (n === "GdxRuntimeException" || n === "SerializationException"
      ? "com.badlogic.gdx.utils."
      : n === "ReflectionException"
        ? "com.badlogic.gdx.utils.reflect."
        : n === "IOException"
          ? "java.io."
          : n.includes("Format") && n !== "NumberFormatException"
            ? "java.util."
            : "java.lang.") + n
  );
}
export function $errorCause(e: any): any {
  return typeof e.getCause === "function" ? e.getCause() : e.cause === undefined ? null : e.cause;
}
export function $errorText(e: any): string {
  if (e === null) return "null";
  if (typeof e.typeName === "string") return e.toString();
  const full = $errorClass(e),
    m = $errorMessage(e);
  return m === null ? full : full + ": " + m;
}
export const $caught = (e: any): any => {
  if (
    !(e instanceof Error) ||
    typeof (e as any).typeName === "string" ||
    typeof (e as any).getMessage === "function"
  )
    return e;
  const old = e as any;
  if (!old.$java) {
    const made = new $JavaThrowable($errorClass(e), $errorMessage(e), $errorCause(e));
    made.stack = e.stack;
    old.$java = made;
  }
  return old.$java;
};
export const $errorMore = (e: any): any[] => {
  if (e.suppressedErrors === undefined) e.suppressedErrors = [];
  return e.suppressedErrors;
};
export const $errorSuppress = (e: any, x: any): void => {
  if (x === null) throw new Error("NullPointerException");
  if (e === x) throw new Error("IllegalArgumentException");
  $errorMore(e).push(x);
};
export const $errorSuppressed = (e: any): any => $errorMore(e).slice();
export const $errorInit = (e: any, c: any): any => {
  if (typeof e.initCause === "function") return e.initCause(c);
  if (c === e) throw new Error("IllegalArgumentException");
  if (e.causeInitialized || $errorCause(e) !== null) throw new Error("IllegalStateException");
  e.cause = c;
  e.causeInitialized = true;
  return e;
};
export const $errorFill = (e: any): any => e;
export class $OwnError extends $JavaThrowable {
  baseName: string = "RuntimeException";
  constructor(...a: any[]) {
    const c =
      a.length === 1 && a[0] !== null && typeof a[0] === "object"
        ? a[0]
        : a.length > 1
          ? a[1]
          : null;
    super("", a.length === 1 && c !== null ? $errorText(c) : a.length ? a[0] : null, c, false);
  }
}
export class $DetailError extends $JavaThrowable {
  detail: any[];
  constructor(name: string, ...args: any[]) {
    super(name, null, null);
    this.detail = args;
    const x = args[0];
    const y = args[1];
    const n = args.length;
    if (name === "java.lang.ClassNotFoundException") {
      if (n > 0) this.message = x;
      if (n === 2) this.cause = y;
    } else if (name === "java.lang.ExceptionInInitializerError") {
      if (typeof x === "string") this.message = x;
      else if (n === 1) this.cause = x;
    } else if (
      name === "java.lang.reflect.InvocationTargetException" ||
      name === "java.lang.reflect.UndeclaredThrowableException"
    ) {
      this.cause = x;
      if (n === 2) this.message = y;
    } else if (name === "java.lang.TypeNotPresentException") {
      this.message = "Type " + x + " not present";
      this.cause = y;
    } else if (name === "java.lang.AssertionError") {
      if (n === 2) {
        this.message = x;
        this.cause = y;
      } else {
        this.causeInitialized = x instanceof $JavaThrowable;
        if (this.causeInitialized) this.cause = x;
        if (n === 1) this.message = x === null ? "null" : x.toString();
      }
    } else {
      this.causeInitialized = false;
      if (
        name === "java.lang.EnumConstantNotPresentException" ||
        name === "java.lang.annotation.IncompleteAnnotationException"
      ) {
        if (x === null) throw new Error("NullPointerException");
        this.message =
          x.getName() +
          (name === "java.lang.EnumConstantNotPresentException" ? "." : " missing element ") +
          y;
      } else if (typeof x === "number") {
        this.message =
          (name === "java.lang.IndexOutOfBoundsException"
            ? "Index"
            : name === "java.lang.StringIndexOutOfBoundsException"
              ? "String index"
              : "Array index") +
          " out of range: " +
          x;
      } else if (n === 1) this.message = x;
    }
  }
  getException(): any {
    return this.cause;
  }
  getTargetException(): any {
    return this.cause;
  }
  getUndeclaredThrowable(): any {
    return this.cause;
  }
  missingType(): string {
    return this.detail[0];
  }
  enumType(): any {
    return this.detail[0];
  }
  annotationType(): any {
    return this.detail[0];
  }
  constantName(): string {
    return this.detail[1];
  }
  elementName(): string {
    return this.detail[1];
  }
}
export class $IoError extends $JavaThrowable {
  family: string;
  args: any[];
  bytesTransferred: number = 0;
  detail: any = null;
  classname: any = null;
  constructor(name: string, f: string, ...a: any[]) {
    super(name, null, null);
    this.args = a;
    this.family = f;
    const n = a.length;
    const x = n ? a[0] : null;
    const y = n > 1 ? a[1] : null;
    const z = n > 2 ? a[2] : null;
    if (f === "file") {
      this.message = z;
    } else if (f === "syntax") {
      if (x === null || y === null) throw new Error("NullPointerException");
      if (n === 3 && z < -1) throw new Error("IllegalArgumentException");
      this.message = y;
    } else if (f === "length") this.message = "Input length = " + x;
    else if (f === "wrapped" || f === "coder") {
      const c = a[n - 1];
      if (f === "wrapped" && c === null) throw new Error("NullPointerException");
      this.cause = c;
      this.message = n === 2 ? x : c === null ? null : c.toString();
    } else if (f === "class") {
      const named = n === 3 || (n === 2 && typeof y === "string");
      this.classname = named ? x : null;
      this.message = named ? y : x;
      this.cause = named ? z : y;
    } else if (f === "remote" || f === "aborted") {
      this.detail = y;
      this.message = x;
    } else if (f === "chained") {
      this.message = x;
      this.cause = y;
    } else if (f === "message" || f === "retry") this.message = x;
  }
  matches(t: string): boolean {
    const type = this.typeName;
    if (t === type) return true;
    if (t === "java.nio.file.FileSystemException") return this.family === "file";
    if (t === "java.io.InterruptedIOException") return type === "java.net.SocketTimeoutException";
    if (t === "java.rmi.RemoteException")
      return this.family === "remote" && type !== "java.rmi.server.ServerCloneException";
    if (t === "java.rmi.server.ExportException")
      return type === "java.rmi.server.SocketSecurityException";
    return false;
  }
  getCause(): any {
    return this.family === "remote" || this.family === "aborted" ? this.detail : this.cause;
  }
  getMessage(): any {
    const m = this.message;
    const f = this.family;
    if (f === "class" && this.classname !== null) return this.classname + "; " + m;
    if ((f === "remote" || f === "aborted") && this.detail !== null)
      return (
        String(m) + (f === "remote" ? "; nested exception is: \n\t" : "; ") + this.detail.toString()
      );
    if (f === "file") {
      const a = this.getFile();
      const b = this.getOtherFile();
      if (a === null && b === null) return m;
      return (a === null ? "" : a) + (b === null ? "" : " -> " + b) + (m === null ? "" : ": " + m);
    }
    if (f === "syntax") {
      const i = this.getIndex();
      return m + (i < 0 ? "" : " at index " + i) + ": " + this.getInput();
    }
    return m;
  }
  getInput(): string {
    return this.args[0];
  }
  getIndex(): number {
    return this.args.length === 3 ? this.args[2] : -1;
  }
  getFile(): any {
    return this.args[0];
  }
  getOtherFile(): any {
    return this.args.length === 3 ? this.args[1] : null;
  }
  getReason(): any {
    return this.message;
  }
  getLocation(): any {
    return this.args.length === 3 ? this.args[2] : null;
  }
  responseCode(): number {
    return this.args[1];
  }
  getInputLength(): number {
    return this.args[0];
  }
  getCharsetName(): string {
    return this.args[0];
  }
  getName(): string {
    return this.args[0];
  }
}
export class $SQLException extends $JavaThrowable {
  state: any = null;
  code: number = 0;
  nextError: any = null;
  counts: any = null;
  failed: any = null;
  detail: any[] = [];
  constructor(type: string, ...args: any[]) {
    super(type, null, null);
    const a = args.slice();
    let end = a.length;
    if (end > 0 && a[end - 1] instanceof $JavaThrowable) this.cause = a[--end];
    if (type === "java.sql.DataTruncation") {
      this.detail = a;
      this.state = a[2] ? "01004" : "22001";
      this.message = "Data truncation";
    } else {
      if (type === "java.sql.BatchUpdateException" && end > 0 && Array.isArray(a[end - 1]))
        this.counts = a[--end].slice();
      if (type === "java.sql.SQLClientInfoException" && end > 0) this.failed = a[--end];
      if (end > 0) this.message = a[0];
      else if (this.cause !== null) this.message = this.cause.toString();
      if (end > 1) this.state = a[1];
      if (end > 2) this.code = a[2];
    }
  }
  getSQLState(): any {
    return this.state;
  }
  getErrorCode(): number {
    return this.code;
  }
  getNextException(): any {
    return this.nextError;
  }
  setNextException(n: any) {
    let p: any = this;
    while (p.nextError !== null) p = p.nextError;
    p.nextError = n;
  }
  getNextWarning(): any {
    const n = this.nextError;
    if (
      n !== null &&
      n.typeName !== "java.sql.SQLWarning" &&
      n.typeName !== "java.sql.DataTruncation"
    )
      throw new Error("Error");
    return n;
  }
  setNextWarning(w: any) {
    this.setNextException(w);
  }
  getIndex(): number {
    return this.detail[0];
  }
  getParameter(): boolean {
    return this.detail[1];
  }
  getRead(): boolean {
    return this.detail[2];
  }
  getDataSize(): number {
    return this.detail[3];
  }
  getTransferSize(): number {
    return this.detail[4];
  }
  getFailedProperties(): any {
    return this.failed;
  }
  getUpdateCounts(): any {
    return this.counts === null ? null : this.counts.slice();
  }
  getLargeUpdateCounts(): any {
    return this.getUpdateCounts();
  }
  iterator(): any {
    return new $SqlIterator(this);
  }
}
export class $SqlIterator {
  nextError: any;
  cause: any = null;
  constructor(e: any) {
    this.nextError = e;
  }
  hasNext(): boolean {
    return this.nextError !== null || this.cause !== null;
  }
  next(): any {
    if (!this.hasNext()) throw new Error("NoSuchElementException");
    let v = this.cause;
    if (v === null) {
      v = this.nextError;
      this.nextError = v.getNextException();
    }
    this.cause = v.getCause();
    return v;
  }
}
export class $Diagnostic extends $JavaThrowable {
  args: any[];
  code: number = 0;
  constructor(name: string, ...a: any[]) {
    super(name, null, null, false);
    this.args = a;
    const x = a[0];
    const y = a[1];
    const n = a.length;
    if (name === "javax.script.ScriptException") {
      if (x instanceof $JavaThrowable) {
        this.initCause(x);
        this.message = x.toString();
      } else this.message = x;
      if (this.getFileName() !== null) {
        this.message += " in " + y;
        if (this.getLineNumber() !== -1) this.message += " at line number " + a[2];
        if (this.getColumnNumber() !== -1) this.message += " at column number " + a[3];
      }
    } else if (name === "java.util.regex.PatternSyntaxException") {
      const at = a[2];
      this.message = String(x) + (at < 0 ? "" : " near index " + at) + "\n" + y;
      if (at >= 0 && y !== null && at < y.length) {
        let marker = "\n";
        for (let i = 0; i < at; i++) marker += y.charCodeAt(i) === 9 ? "\t" : " ";
        this.message += marker + "^";
      }
    } else if (name === "java.awt.print.PrinterIOException") this.initCause(x);
    else if (name === "javax.swing.text.BadLocationException") this.message = x;
    else if (name === "com.sun.jdi.ClassNotLoadedException") {
      if (n === 2) this.message = y;
    } else if (
      name === "com.sun.jdi.InternalException" ||
      name === "com.sun.tools.attach.AgentInitializationException"
    ) {
      if (typeof x === "number") this.code = x;
      else if (n > 0) this.message = x;
      if (n === 2) this.code = y;
    } else if (name.startsWith("org.w3c.dom.")) {
      this.code = x;
      this.message = y;
    }
  }
  getFileName(): any {
    return this.args.length > 1 ? this.args[1] : null;
  }
  getLineNumber(): number {
    return this.args.length > 2 ? this.args[2] : -1;
  }
  getColumnNumber(): number {
    return this.args.length > 3 ? this.args[3] : -1;
  }
  getIndex(): number {
    return this.args[2];
  }
  getPattern(): string {
    return this.args[1];
  }
  getDescription(): string {
    return this.args[0];
  }
  getCharSetSpec(): string {
    return this.args[0];
  }
  keyEqualsCharSet(): boolean {
    return this.args[1];
  }
  offsetRequested(): number {
    return this.args[1];
  }
  getIOException(): any {
    return this.cause;
  }
  returnValue(): number {
    return this.code;
  }
  errorCode(): number {
    return this.code;
  }
  className(): string {
    return this.args[0];
  }
}
