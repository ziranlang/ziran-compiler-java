import java.util.*;
import java.util.concurrent.*;
import java.util.stream.*;
public class ForkJoinTasks {
  static class Fib extends RecursiveTask<Integer> {
    final int n;
    Fib(int n) {
      this.n = n;
    }
    protected Integer compute() {
      if (n < 2)
        return n;
      Fib a = new Fib(n - 1);
      a.fork();
      return new Fib(n - 2).compute() + a.join();
    }
  }
  static class Sum extends CountedCompleter<Long> {
    final int[] v;
    final int lo, hi;
    long sum;
    Sum left, right;
    Sum(CountedCompleter<?> p, int[] v, int lo, int hi) {
      super(p);
      this.v = v;
      this.lo = lo;
      this.hi = hi;
    }
    public void compute() {
      if (hi - lo > 4) {
        int mid = (lo + hi) >>> 1;
        left = new Sum(this, v, lo, mid);
        right = new Sum(this, v, mid, hi);
        setPendingCount(2);
        left.fork();
        right.fork();
      } else
        for (int i = lo; i < hi; i++)
          sum += v[i];
      tryComplete();
    }
    public void onCompletion(CountedCompleter<?> c) {
      if (left != null)
        sum = left.sum + right.sum;
    }
    public Long getRawResult() {
      return sum;
    }
  }
  public static void main(String[] x0) throws Exception {
    ForkJoinPool pool = new ForkJoinPool(3);
    System.out.println(pool.invoke(new Fib(15)) + " " + new Fib(10).invoke() + " "
        + ForkJoinPool.commonPool().invoke(new Fib(12)));
    int[] v = new int[100];
    for (int i = 0; i < 100; i++)
      v[i] = i;
    System.out.println(new Sum(null, v, 0, 100).invoke() + " "
        + pool.invoke(new Sum(null, v, 10, 50)));
    ForkJoinTask<String> ad = ForkJoinTask.adapt(() -> "adapted");
    System.out.println(
        ad.isDone() + ad.invoke() + ad.isCompletedNormally() + ad.getRawResult());
    ForkJoinTask<?> bad =
        pool.submit((Runnable) () -> { throw new IllegalStateException("bad"); });
    try {
      bad.get();
    } catch (ExecutionException e) {
      System.out.println(
          e.getCause().getClass().getName() + bad.isCompletedAbnormally());
    }
    try {
      ForkJoinTask.adapt((Callable<Integer>) () -> { throw new Exception("checked"); })
          .invoke();
    } catch (RuntimeException e) {
      System.out.println(e);
    }
    System.out.println(
        pool.submit(()
                        -> Thread.currentThread().getName().startsWith(
                               "ForkJoinPool-1-worker-")
                    + " " + ForkJoinTask.inForkJoinPool()
                    + (ForkJoinTask.getPool() == pool))
            .get());
    pool.shutdown();
    System.out.println(
        pool.awaitTermination(2, TimeUnit.SECONDS) + " " + pool.isTerminated());
    try {
      pool.submit(() -> 1);
    } catch (RejectedExecutionException e) {
      System.out.println("rejected");
    }
    ForkJoinTask<Integer> done = new Fib(3);
    done.complete(99);
    System.out.println(done.join());
    ForkJoinTask<Integer> f = new Fib(3);
    f.completeExceptionally(new RuntimeException("x"));
    System.out.println(f.getException().getMessage() + f.isCompletedAbnormally());
    f.reinitialize();
    System.out.println(f.invoke());
    ForkJoinTask<Integer> c = new Fib(3);
    c.cancel(true);
    try {
      c.join();
    } catch (CancellationException e) {
      System.out.println("cancelled " + c.isCancelled());
    }
    Map<Integer, List<String>> g =
        Stream.of("a", "bb", "cc")
            .collect(Collectors.groupingByConcurrent(String::length));
    System.out.println(g);
    ConcurrentMap<String, Integer> cm =
        Stream.of("a", "bb", "cc")
            .collect(Collectors.toConcurrentMap(s -> s, String::length));
    System.out.println(cm + " "
        + Stream.of("a", "b", "a")
            .collect(Collectors.toConcurrentMap(s -> s, s -> 1, Integer::sum))
        + Stream.of("a", "b", "a")
            .collect(Collectors.toUnmodifiableMap(s -> s, s -> 1, Integer::sum))
            .get("a"));
    SubmissionPublisher<Integer> p = new SubmissionPublisher<>();
    List<String> log = Collections.synchronizedList(new ArrayList<>());
    CountDownLatch end = new CountDownLatch(1);
    p.subscribe(new Flow.Subscriber<Integer>() {
      Flow.Subscription s;
      public void onSubscribe(Flow.Subscription s) {
        this.s = s;
        log.add("sub");
        s.request(1);
      }
      public void onNext(Integer i) {
        log.add("n" + i);
        s.request(1);
      }
      public void onError(Throwable t) {
        log.add("err" + t);
        end.countDown();
      }
      public void onComplete() {
        log.add("end");
        end.countDown();
      }
    });
    for (int i = 0; i < 4; i++)
      p.submit(i);
    System.out.println(p.getNumberOfSubscribers() + " " + p.getMaxBufferCapacity()
        + p.hasSubscribers());
    p.close();
    end.await();
    System.out.println(log);
    SubmissionPublisher<String> p2 =
        new SubmissionPublisher<>(Executors.newSingleThreadExecutor(r -> {
          Thread t = new Thread(r);
          t.setDaemon(true);
          return t;
        }),
            5);
    List<String> seen = Collections.synchronizedList(new ArrayList<>());
    CompletableFuture<Void> cf = p2.consume(seen::add);
    p2.submit("u");
    p2.submit("v");
    p2.close();
    cf.get();
    System.out.println(seen + " " + p2.isClosed() + p2.getMaxBufferCapacity());
    try {
      p2.submit("w");
    } catch (IllegalStateException e) {
      System.out.println(e.getMessage());
    }
  }
}
