// What every object can do: its hash, its text, equality and identity.

export let $identities: WeakMap<object, number> | null = null;
export let $identityCount = 0;

export function $identity(a: any): number {
  if (a === null) {
    return 0;
  }
  if ($identities === null) {
    $identities = new WeakMap<object, number>();
  }
  const known = $identities;
  let hash = known.get(a);
  if (hash === undefined) {
    $identityCount = ($identityCount + 0x3c6ef35f) & 0x7fffffff;
    hash = $identityCount;
    known.set(a, hash);
  }
  return hash;
}

export function $plainText(a: any, name: string): string {
  const h: number = typeof a.hashCode === "function" ? a.hashCode() : $identity(a);
  return name + "@" + (h >>> 0).toString(16);
}

export function $objectEqual(a: any, b: any, deep: boolean): boolean {
  if (a === b) {
    return true;
  }
  if (a === null || b === null) {
    return false;
  }
  if (deep && Array.isArray(a) && Array.isArray(b)) {
    if (a.length !== b.length) {
      return false;
    }
    for (let i = 0; i < a.length; i++) {
      if (!$objectEqual(a[i], b[i], true)) {
        return false;
      }
    }
    return true;
  }
  return typeof a.equals === "function" && a.equals(b);
}

export function $objectHash(a: any): number {
  if (a === null) {
    return 0;
  }
  if (typeof a === "boolean") {
    return a ? 1231 : 1237;
  }
  if (typeof a === "number") {
    return Number.isInteger(a) && (a | 0) !== a
      ? (a | 0) ^ ((a - (a >>> 0)) / 4294967296)
      : a | 0;
  }
  if (typeof a === "bigint") {
    const b: bigint = a;
    return Number(BigInt.asIntN(32, b ^ (b >> 32n)));
  }
  if (typeof a === "string") {
    let h = 0;
    for (let i = 0; i < a.length; i++) {
      h = (31 * h + a.charCodeAt(i)) | 0;
    }
    return h;
  }
  return typeof a.hashCode === "function" ? a.hashCode() : $identity(a);
}

export const $equalTo = (a: any, b: any): boolean => {
  if (a === null || a === undefined) {
    throw new Error("NullPointerException");
  }
  return $objectEqual(a, b, false);
};
export const $hashOf = (a: any): number => {
  if (a === null || a === undefined) {
    throw new Error("NullPointerException");
  }
  return $objectHash(a);
};

export function $objectText(a: any): string {
  if (a === null) {
    throw new Error("NullPointerException");
  }
  return String(a);
}

export function $objectStatic(op: string, ...args: any[]): any {
  const x = args[0];
  const y = args[1];
  const z = args[2];
  if (op === "isNull") {
    return x === null;
  }
  if (op === "nonNull") {
    return x !== null;
  }
  if (op === "equals" || op === "deepEquals") {
    return $objectEqual(x, y, op === "deepEquals");
  }
  if (op === "compare") {
    return x === y ? 0 : z.compare(x, y);
  }
  if (op === "hashCode") {
    return $objectHash(x);
  }
  if (op === "hash") {
    const a = args.length === 1 && Array.isArray(x) ? x : args;
    let h = 1;
    for (let i = 0; i < a.length; i++) {
      h = (31 * h + $objectHash(a[i])) | 0;
    }
    return h;
  }
  if (op === "toString") {
    return x === null ? (args.length === 2 ? y : "null") : x.toString();
  }
  if (op === "requireNonNull") {
    if (x === null) {
      throw new Error(
        "NullPointerException" +
          (args.length === 1 || y === null
            ? ""
            : ": " + (typeof y === "string" ? y : y.get()))
      );
    }
    return x;
  }
  if (op === "requireNonNullElse" || op === "requireNonNullElseGet") {
    if (x !== null) {
      return x;
    }
    if (y === null) {
      throw new Error("NullPointerException");
    }
    const result = op === "requireNonNullElse" ? y : y.get();
    if (result === null) {
      throw new Error("NullPointerException");
    }
    return result;
  }
  if (
    op === "checkIndex"
      ? x < 0 || x >= y
      : op === "checkFromToIndex"
        ? x < 0 || x > y || y > z
        : x < 0 || y < 0 || x > z - y
  ) {
    throw new Error(
      "IndexOutOfBoundsException: " +
        (op === "checkIndex"
          ? "Index " + x
          : "Range [" +
            x +
            ", " +
            (op === "checkFromToIndex" ? "" : x + " + ") +
            y +
            ")") +
        " out of bounds for length " +
        (op === "checkIndex" ? y : z)
    );
  }
  return x;
}

export function $copyObject(x: any, kind: any): any {
  if (x["[[java:java.lang.Cloneable]]"] !== true) {
    throw new Error("CloneNotSupportedException: " + kind(x).getName());
  }
  return Object.assign(Object.create(Object.getPrototypeOf(x)), x);
}

export function $javaCompare(a: any, b: any): number {
  if (a === null || b === null) {
    throw new Error("NullPointerException");
  }
  if (typeof a === "string") {
    const n = Math.min(a.length, b.length);
    for (let i = 0; i < n; i++) {
      const d = a.charCodeAt(i) - b.charCodeAt(i);
      if (d !== 0) {
        return d;
      }
    }
    return a.length - b.length;
  }
  if (typeof a === "object") {
    return a.compareTo(b);
  }
  return a < b ? -1 : a > b ? 1 : 0;
}

export function $arrayCopy(a: any, i: number, b: any, k: number, n: number): void {
  if (a === null || b === null) {
    throw new Error("NullPointerException");
  }
  if (i < 0 || k < 0 || n < 0 || i + n > a.length || k + n > b.length) {
    throw new Error("ArrayIndexOutOfBoundsException");
  }
  if (a === b && i < k) {
    for (let x = n - 1; x >= 0; x--) {
      b[k + x] = a[i + x];
    }
  } else {
    for (let x = 0; x < n; x++) {
      b[k + x] = a[i + x];
    }
  }
}

/** The classes of the JDK with java.io.Serializable, by package. */
const $serial: [string, string][] = [
  ["java.io.", " File "],
  ["java.lang.", " StringBuffer StringBuilder "],
  ["java.math.", " BigDecimal BigInteger MathContext "],
  [
    "java.net.",
    " Inet4Address Inet6Address InetAddress InetSocketAddress SocketAddress URI URL "
  ],
  ["java.util.regex.", " Pattern "],
  [
    "java.text.",
    " ChoiceFormat DateFormat DateFormatSymbols DecimalFormat DecimalFormatSymbols Format " +
      "MessageFormat NumberFormat SimpleDateFormat "
  ],
  [
    "java.time.",
    " Duration Instant LocalDate LocalDateTime LocalTime MonthDay OffsetDateTime OffsetTime " +
      "Period Year YearMonth ZoneId ZoneOffset ZoneRegion ZonedDateTime chrono.HijrahChronology " +
      "chrono.HijrahDate chrono.IsoChronology chrono.JapaneseChronology chrono.JapaneseDate " +
      "chrono.JapaneseEra chrono.MinguoChronology chrono.MinguoDate " +
      "chrono.ThaiBuddhistChronology chrono.ThaiBuddhistDate temporal.ValueRange " +
      "temporal.WeekFields zone.ZoneOffsetTransition zone.ZoneOffsetTransitionRule " +
      "zone.ZoneRules "
  ],
  [
    "java.util.",
    " ArrayDeque ArrayList BitSet Calendar Currency Date EnumMap EnumSet EventObject " +
      "GregorianCalendar HashMap HashSet Hashtable IdentityHashMap LinkedHashMap LinkedHashSet " +
      "LinkedList Locale PriorityQueue Properties Random SimpleTimeZone Stack TimeZone TreeMap " +
      "TreeSet UUID Vector concurrent.ArrayBlockingQueue concurrent.ConcurrentHashMap " +
      "concurrent.ConcurrentLinkedDeque concurrent.ConcurrentLinkedQueue " +
      "concurrent.ConcurrentSkipListMap concurrent.ConcurrentSkipListSet " +
      "concurrent.CopyOnWriteArrayList concurrent.CopyOnWriteArraySet " +
      "concurrent.CountedCompleter concurrent.ForkJoinTask concurrent.LinkedBlockingDeque " +
      "concurrent.LinkedBlockingQueue concurrent.LinkedTransferQueue " +
      "concurrent.PriorityBlockingQueue concurrent.RecursiveAction concurrent.RecursiveTask " +
      "concurrent.Semaphore concurrent.SynchronousQueue concurrent.ThreadLocalRandom " +
      "concurrent.atomic.AtomicBoolean concurrent.atomic.AtomicInteger " +
      "concurrent.atomic.AtomicIntegerArray concurrent.atomic.AtomicLong " +
      "concurrent.atomic.AtomicLongArray concurrent.atomic.AtomicReference " +
      "concurrent.atomic.AtomicReferenceArray concurrent.atomic.DoubleAccumulator " +
      "concurrent.atomic.DoubleAdder concurrent.atomic.LongAccumulator " +
      "concurrent.atomic.LongAdder concurrent.locks.AbstractOwnableSynchronizer " +
      "concurrent.locks.AbstractQueuedLongSynchronizer " +
      "concurrent.locks.AbstractQueuedSynchronizer concurrent.locks.ReentrantLock " +
      "concurrent.locks.ReentrantReadWriteLock concurrent.locks.StampedLock "
  ]
];

function $serialName(name: unknown): boolean {
  if (typeof name !== "string") {
    return false;
  }
  if (
    name.startsWith("java.util.ImmutableCollections$") ||
    name.startsWith("java.util.Collections$")
  ) {
    return true;
  }
  return $serial.some(
    ([group, names]) =>
      name.startsWith(group) && names.includes(` ${name.slice(group.length)} `)
  );
}

/** Whether `value instanceof Enum`. The constants of libGDX have the methods only. */
export function $isEnum(value: any): boolean {
  if (value === null || typeof value !== "object") {
    return false;
  }
  if (value["[[java:java.lang.Enum]]"] === true) {
    return true;
  }
  return typeof value.ordinal === "function" && typeof value.__ordinal === "number";
}

/** Whether `value instanceof java.io.Serializable`. */
export function $serializable(value: any): boolean {
  if (value === null || value === undefined || typeof value === "function") {
    return false;
  }
  if (
    typeof value !== "object" ||
    value.$box ||
    Array.isArray(value) ||
    value instanceof Error
  ) {
    return true;
  }
  if (value["[[java:java.io.Serializable]]"] === true || $isEnum(value)) {
    return true;
  }
  for (const key in value) {
    if (key.startsWith("[[java:") && $serialName(key.slice(7, -2))) {
      return true;
    }
  }
  return $serialName(value.$javaName);
}
