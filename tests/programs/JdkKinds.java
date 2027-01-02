// The JDK's classes as types of an Object: instanceof, casts, isInstance and the class.
import java.io.*;
import java.math.*;
import java.net.*;
import java.nio.*;
import java.nio.file.*;
import java.text.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.Properties; // The program next door also declares Properties.
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.concurrent.locks.*;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.*;
import java.util.stream.*;
import java.util.zip.*;

class JdkKinds {
    static void check(Class<?> type, Object value, Predicate<Object> is,
        Function<Object, Object> cast) {
        check(type, value, is, cast, true);
    }

    static void check(Class<?> type, Object value, Predicate<Object> is,
        Function<Object, Object> cast, boolean named) {
        String wrong = "no";
        try {
            cast.apply(new int[2]);
        } catch (ClassCastException e) {
            wrong = "yes";
        }
        System.out.println(type.getName() + " " + is.test(value) + is.test(new int[2])
            + is.test(null) + (cast.apply(value) == value) + type.isInstance(value)
            + type.isInstance(new int[2]) + " " + wrong
            + (named ? " " + value.getClass().getName() : ""));
    }

    public static void main(String[] args) throws Exception {
        check(StringBuilder.class, new StringBuilder(),
            o -> o instanceof StringBuilder, o -> (StringBuilder) o);
        check(StringBuffer.class, new StringBuffer(),
            o -> o instanceof StringBuffer, o -> (StringBuffer) o);
        check(StringJoiner.class, new StringJoiner(","),
            o -> o instanceof StringJoiner, o -> (StringJoiner) o);
        check(Locale.class, Locale.US, o -> o instanceof Locale, o -> (Locale) o);
        check(URI.class, URI.create("a:b"), o -> o instanceof URI, o -> (URI) o);
        check(URL.class, new URL("http://a/b"), o -> o instanceof URL, o -> (URL) o);
        check(BigInteger.class, new BigInteger("5"),
            o -> o instanceof BigInteger, o -> (BigInteger) o);
        check(BigDecimal.class, new BigDecimal("5"),
            o -> o instanceof BigDecimal, o -> (BigDecimal) o);
        check(Pattern.class, Pattern.compile("a"),
            o -> o instanceof Pattern, o -> (Pattern) o);
        check(Matcher.class, Pattern.compile("a").matcher("a"),
            o -> o instanceof Matcher, o -> (Matcher) o);
        check(MatchResult.class, Pattern.compile("a").matcher("a"),
            o -> o instanceof MatchResult, o -> (MatchResult) o);
        check(Scanner.class, new Scanner("a b"),
            o -> o instanceof Scanner, o -> (Scanner) o);
        check(UUID.class, UUID.nameUUIDFromBytes(new byte[3]),
            o -> o instanceof UUID, o -> (UUID) o);
        check(Random.class, new Random(5), o -> o instanceof Random, o -> (Random) o);
        check(BitSet.class, new BitSet(), o -> o instanceof BitSet, o -> (BitSet) o);
        check(DecimalFormat.class, new DecimalFormat("0.0"),
            o -> o instanceof DecimalFormat, o -> (DecimalFormat) o);
        check(NumberFormat.class, new DecimalFormat("0.0"),
            o -> o instanceof NumberFormat, o -> (NumberFormat) o);
        check(Format.class, new DecimalFormat("0.0"),
            o -> o instanceof Format, o -> (Format) o);
        check(SimpleDateFormat.class, new SimpleDateFormat("yyyy"),
            o -> o instanceof SimpleDateFormat, o -> (SimpleDateFormat) o);
        check(DateFormat.class, new SimpleDateFormat("yyyy"),
            o -> o instanceof DateFormat, o -> (DateFormat) o);
        check(MessageFormat.class, new MessageFormat("{0}"),
            o -> o instanceof MessageFormat, o -> (MessageFormat) o);
        check(ParsePosition.class, new ParsePosition(1),
            o -> o instanceof ParsePosition, o -> (ParsePosition) o);
        check(Thread.class, new Thread(), o -> o instanceof Thread, o -> (Thread) o);
        check(Currency.class, Currency.getInstance("EUR"),
            o -> o instanceof Currency, o -> (Currency) o);
        check(Optional.class, Optional.of(5),
            o -> o instanceof Optional, o -> (Optional) o);
        check(OptionalInt.class, OptionalInt.of(5),
            o -> o instanceof OptionalInt, o -> (OptionalInt) o);
        check(Stream.class, Stream.of(1),
            o -> o instanceof Stream, o -> (Stream) o, false);
        check(IntStream.class, IntStream.of(1),
            o -> o instanceof IntStream, o -> (IntStream) o, false);
        check(PriorityQueue.class, new PriorityQueue<Integer>(),
            o -> o instanceof PriorityQueue, o -> (PriorityQueue) o);
        check(ArrayDeque.class, new ArrayDeque<Integer>(),
            o -> o instanceof ArrayDeque, o -> (ArrayDeque) o);
        check(Deque.class, new ArrayDeque<Integer>(),
            o -> o instanceof Deque, o -> (Deque) o);
        check(Queue.class, new PriorityQueue<Integer>(),
            o -> o instanceof Queue, o -> (Queue) o);
        check(Collection.class, new PriorityQueue<Integer>(),
            o -> o instanceof Collection, o -> (Collection) o);
        check(List.class, new ArrayList<Integer>(),
            o -> o instanceof List, o -> (List) o);
        check(RandomAccess.class, new ArrayList<Integer>(),
            o -> o instanceof RandomAccess, o -> (RandomAccess) o);
        check(Map.class, new TreeMap<String, Integer>(),
            o -> o instanceof Map, o -> (Map) o);
        check(SortedMap.class, new TreeMap<String, Integer>(),
            o -> o instanceof SortedMap, o -> (SortedMap) o);
        check(NavigableMap.class, new TreeMap<String, Integer>(),
            o -> o instanceof NavigableMap, o -> (NavigableMap) o);
        check(EnumMap.class,
            new EnumMap<java.util.concurrent.TimeUnit, Integer>(
                java.util.concurrent.TimeUnit.class),
            o -> o instanceof EnumMap, o -> (EnumMap) o);
        check(Set.class, EnumSet.noneOf(java.util.concurrent.TimeUnit.class),
            o -> o instanceof Set, o -> (Set) o, false);
        check(AtomicInteger.class, new AtomicInteger(),
            o -> o instanceof AtomicInteger, o -> (AtomicInteger) o);
        check(AtomicLong.class, new AtomicLong(),
            o -> o instanceof AtomicLong, o -> (AtomicLong) o);
        check(AtomicBoolean.class, new AtomicBoolean(),
            o -> o instanceof AtomicBoolean, o -> (AtomicBoolean) o);
        check(AtomicReference.class, new AtomicReference<String>("a"),
            o -> o instanceof AtomicReference, o -> (AtomicReference) o);
        check(ReentrantLock.class, new ReentrantLock(),
            o -> o instanceof ReentrantLock, o -> (ReentrantLock) o);
        check(Lock.class, new ReentrantLock(), o -> o instanceof Lock, o -> (Lock) o);
        check(CountDownLatch.class, new CountDownLatch(1),
            o -> o instanceof CountDownLatch, o -> (CountDownLatch) o);
        check(Semaphore.class, new Semaphore(1),
            o -> o instanceof Semaphore, o -> (Semaphore) o);
        check(ExecutorService.class, Executors.newFixedThreadPool(1),
            o -> o instanceof ExecutorService, o -> (ExecutorService) o);
        check(Future.class, new FutureTask<Integer>(() -> 5),
            o -> o instanceof Future, o -> (Future) o);
        check(CompletableFuture.class, CompletableFuture.completedFuture(5),
            o -> o instanceof CompletableFuture, o -> (CompletableFuture) o);
        check(ConcurrentHashMap.class, new ConcurrentHashMap<String, Integer>(),
            o -> o instanceof ConcurrentHashMap, o -> (ConcurrentHashMap) o);
        check(TimeUnit.class, TimeUnit.SECONDS,
            o -> o instanceof TimeUnit, o -> (TimeUnit) o);
        check(java.util.Date.class, new java.util.Date(5),
            o -> o instanceof java.util.Date, o -> (java.util.Date) o);
        check(Calendar.class, Calendar.getInstance(),
            o -> o instanceof Calendar, o -> (Calendar) o);
        check(GregorianCalendar.class, new GregorianCalendar(),
            o -> o instanceof GregorianCalendar, o -> (GregorianCalendar) o);
        check(TimeZone.class, TimeZone.getTimeZone("UTC"),
            o -> o instanceof TimeZone, o -> (TimeZone) o, false);
        check(Properties.class, new Properties(),
            o -> o instanceof Properties, o -> (Properties) o);
        check(Timer.class, new Timer(true), o -> o instanceof Timer, o -> (Timer) o);
        check(Instant.class, Instant.ofEpochSecond(5),
            o -> o instanceof Instant, o -> (Instant) o);
        check(LocalDate.class, LocalDate.of(2020, 1, 2),
            o -> o instanceof LocalDate, o -> (LocalDate) o);
        check(LocalTime.class, LocalTime.of(1, 2),
            o -> o instanceof LocalTime, o -> (LocalTime) o);
        check(LocalDateTime.class, LocalDateTime.of(2020, 1, 2, 3, 4),
            o -> o instanceof LocalDateTime, o -> (LocalDateTime) o);
        check(ZonedDateTime.class,
            ZonedDateTime.of(2020, 1, 2, 3, 4, 5, 6, ZoneId.of("UTC")),
            o -> o instanceof ZonedDateTime, o -> (ZonedDateTime) o);
        check(OffsetDateTime.class,
            OffsetDateTime.of(2020, 1, 2, 3, 4, 5, 6, ZoneOffset.UTC),
            o -> o instanceof OffsetDateTime, o -> (OffsetDateTime) o);
        check(Duration.class, Duration.ofSeconds(5),
            o -> o instanceof Duration, o -> (Duration) o);
        check(
            Period.class, Period.ofDays(5), o -> o instanceof Period, o -> (Period) o);
        check(DayOfWeek.class, DayOfWeek.MONDAY,
            o -> o instanceof DayOfWeek, o -> (DayOfWeek) o);
        check(Month.class, Month.MAY, o -> o instanceof Month, o -> (Month) o);
        check(Year.class, Year.of(5), o -> o instanceof Year, o -> (Year) o);
        check(ZoneOffset.class, ZoneOffset.UTC,
            o -> o instanceof ZoneOffset, o -> (ZoneOffset) o);
        check(
            ZoneId.class, ZoneId.of("UTC"), o -> o instanceof ZoneId, o -> (ZoneId) o);
        check(DateTimeFormatter.class, DateTimeFormatter.ISO_DATE,
            o -> o instanceof DateTimeFormatter, o -> (DateTimeFormatter) o);
        check(File.class, new File("a"), o -> o instanceof File, o -> (File) o);
        check(Path.class, Paths.get("a"), o -> o instanceof Path, o -> (Path) o, false);
        check(InputStream.class, new ByteArrayInputStream(new byte[2]),
            o -> o instanceof InputStream, o -> (InputStream) o);
        check(ByteArrayInputStream.class, new ByteArrayInputStream(new byte[2]),
            o -> o instanceof ByteArrayInputStream, o -> (ByteArrayInputStream) o);
        check(OutputStream.class, new ByteArrayOutputStream(),
            o -> o instanceof OutputStream, o -> (OutputStream) o);
        check(Reader.class, new StringReader("a"),
            o -> o instanceof Reader, o -> (Reader) o);
        check(BufferedReader.class, new BufferedReader(new StringReader("a")),
            o -> o instanceof BufferedReader, o -> (BufferedReader) o);
        check(Writer.class, new StringWriter(),
            o -> o instanceof Writer, o -> (Writer) o);
        check(PrintWriter.class, new PrintWriter(new StringWriter()),
            o -> o instanceof PrintWriter, o -> (PrintWriter) o);
        check(PrintStream.class, System.out,
            o -> o instanceof PrintStream, o -> (PrintStream) o, false);
        check(DataInputStream.class,
            new DataInputStream(new ByteArrayInputStream(new byte[2])),
            o -> o instanceof DataInputStream, o -> (DataInputStream) o);
        check(Closeable.class, new StringReader("a"),
            o -> o instanceof Closeable, o -> (Closeable) o);
        check(AutoCloseable.class, new StringReader("a"),
            o -> o instanceof AutoCloseable, o -> (AutoCloseable) o);
        check(Appendable.class, new StringBuilder(),
            o -> o instanceof Appendable, o -> (Appendable) o);
        check(CharSequence.class, new StringBuilder(),
            o -> o instanceof CharSequence, o -> (CharSequence) o);
        check(ByteBuffer.class, ByteBuffer.allocate(5),
            o -> o instanceof ByteBuffer, o -> (ByteBuffer) o, false);
        check(Buffer.class, ByteBuffer.allocate(5),
            o -> o instanceof Buffer, o -> (Buffer) o, false);
        check(IntBuffer.class, IntBuffer.allocate(5),
            o -> o instanceof IntBuffer, o -> (IntBuffer) o, false);
        check(FloatBuffer.class, FloatBuffer.allocate(5),
            o -> o instanceof FloatBuffer, o -> (FloatBuffer) o, false);
        check(ByteOrder.class, ByteOrder.BIG_ENDIAN,
            o -> o instanceof ByteOrder, o -> (ByteOrder) o, false);
        check(java.nio.charset.Charset.class, java.nio.charset.StandardCharsets.UTF_8,
            o
            -> o instanceof java.nio.charset.Charset,
            o -> (java.nio.charset.Charset) o, false);
        check(java.security.MessageDigest.class,
            java.security.MessageDigest.getInstance("MD5"),
            o
            -> o instanceof java.security.MessageDigest,
            o -> (java.security.MessageDigest) o, false);
        check(CRC32.class, new CRC32(), o -> o instanceof CRC32, o -> (CRC32) o);
        check(
            Checksum.class, new CRC32(), o -> o instanceof Checksum, o -> (Checksum) o);
        check(Deflater.class, new Deflater(),
            o -> o instanceof Deflater, o -> (Deflater) o);
        check(Iterator.class, new ArrayList<Integer>().iterator(),
            o -> o instanceof Iterator, o -> (Iterator) o, false);
        check(ListIterator.class, new ArrayList<Integer>().listIterator(),
            o -> o instanceof ListIterator, o -> (ListIterator) o, false);
        check(Map.Entry.class, new AbstractMap.SimpleEntry<String, Integer>("a", 5),
            o -> o instanceof Map.Entry, o -> (Map.Entry) o);
        check(Runnable.class, new Thread(),
            o -> o instanceof Runnable, o -> (Runnable) o);
        check(Iterable.class, new ArrayList<Integer>(),
            o -> o instanceof Iterable, o -> (Iterable) o);
        check(Number.class, Integer.valueOf(5),
            o -> o instanceof Number, o -> (Number) o);
        check(Comparable.class, "a", o -> o instanceof Comparable, o -> (Comparable) o);
        check(Class.class, String.class, o -> o instanceof Class, o -> (Class) o);
        check(Throwable.class, new IOException("a"),
            o -> o instanceof Throwable, o -> (Throwable) o);
        check(Exception.class, new IOException("a"),
            o -> o instanceof Exception, o -> (Exception) o);
        check(RuntimeException.class, new IllegalStateException("a"),
            o -> o instanceof RuntimeException, o -> (RuntimeException) o);
        check(Error.class, new StackOverflowError(),
            o -> o instanceof Error, o -> (Error) o);
        check(ThreadLocal.class, new ThreadLocal<Integer>(),
            o -> o instanceof ThreadLocal, o -> (ThreadLocal) o);
        check(java.lang.ref.WeakReference.class,
            new java.lang.ref.WeakReference<String>("a"),
            o
            -> o instanceof java.lang.ref.WeakReference,
            o -> (java.lang.ref.WeakReference) o);
        check(StackTraceElement.class, new StackTraceElement("a", "b", "c", 5),
            o -> o instanceof StackTraceElement, o -> (StackTraceElement) o);
        check(Formatter.class, new Formatter(),
            o -> o instanceof Formatter, o -> (Formatter) o);
        check(StringTokenizer.class, new StringTokenizer("a"),
            o -> o instanceof StringTokenizer, o -> (StringTokenizer) o);
        check(IntSummaryStatistics.class, new IntSummaryStatistics(),
            o -> o instanceof IntSummaryStatistics, o -> (IntSummaryStatistics) o);
        check(Observable.class, new Observable(),
            o -> o instanceof Observable, o -> (Observable) o);
        check(EventObject.class, new EventObject("a"),
            o -> o instanceof EventObject, o -> (EventObject) o);
        check(Enumeration.class, new Vector<Integer>().elements(),
            o -> o instanceof Enumeration, o -> (Enumeration) o, false);
        check(Vector.class, new Stack<Integer>(),
            o -> o instanceof Vector, o -> (Vector) o);
        check(Dictionary.class, new Hashtable<String, Integer>(),
            o -> o instanceof Dictionary, o -> (Dictionary) o);
        check(AbstractList.class, new ArrayList<Integer>(),
            o -> o instanceof AbstractList, o -> (AbstractList) o);
        check(AbstractMap.class, new HashMap<String, Integer>(),
            o -> o instanceof AbstractMap, o -> (AbstractMap) o);
        check(ThreadLocalRandom.class, java.util.concurrent.ThreadLocalRandom.current(),
            o -> o instanceof ThreadLocalRandom, o -> (ThreadLocalRandom) o);
        check(HexFormat.class, HexFormat.of(),
            o -> o instanceof HexFormat, o -> (HexFormat) o);
        check(InetAddress.class, InetAddress.getByName("127.0.0.1"),
            o -> o instanceof InetAddress, o -> (InetAddress) o);
        check(InetSocketAddress.class, new InetSocketAddress("127.0.0.1", 5),
            o -> o instanceof InetSocketAddress, o -> (InetSocketAddress) o);
    }
}
