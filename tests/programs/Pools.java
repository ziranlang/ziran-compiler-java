import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Executors, queues, futures and the objects that threads wait for. */
public class Pools {
  static final ThreadLocal<Integer> DEPTH = ThreadLocal.withInitial(() -> 7);

  static void executors() throws Exception {
    ExecutorService pool = Executors.newFixedThreadPool(3);
    List<Future<Integer>> squares = new ArrayList<>();
    for (int i = 0; i < 5; i++) {
      final int number = i;
      squares.add(pool.submit(() -> {
        Thread.sleep(5 - number);
        return number * number;
      }));
    }
    int sum = 0;
    for (Future<Integer> square : squares) {
      sum += square.get();
    }
    AtomicInteger ran = new AtomicInteger();
    CountDownLatch done = new CountDownLatch(4);
    for (int i = 0; i < 4; i++) {
      pool.execute(() -> {
        ran.incrementAndGet();
        done.countDown();
      });
    }
    done.await();
    Future<?> broken = pool.submit(() -> {
      throw new IllegalStateException("broken");
    });
    try {
      broken.get();
    } catch (ExecutionException e) {
      System.out.println(e.getMessage() + " | " + e.getCause().getMessage());
    }
    pool.shutdown();
    System.out.println(sum + " " + ran + " " + pool.awaitTermination(1, TimeUnit.SECONDS) + pool.isTerminated());
    try {
      pool.submit(() -> 1);
    } catch (RejectedExecutionException e) {
      System.out.println("rejected");
    }
    FutureTask<Integer> task = new FutureTask<>(() -> 5);
    task.run();
    System.out.println(task.get() + " " + task.isDone() + task.cancel(true));
  }

  static void queues() throws InterruptedException {
    BlockingQueue<String> queue = new LinkedBlockingQueue<>(2);
    new Thread(() -> {
      try {
        for (int i = 0; i < 4; i++) {
          queue.put("m" + i);
        }
        queue.put("end");
      } catch (InterruptedException e) {
        System.out.println(e);
      }
    }).start();
    StringBuilder seen = new StringBuilder();
    for (String message = queue.take(); !message.equals("end"); message = queue.take()) {
      seen.append(message).append(' ');
    }
    System.out.println(seen + "" + queue.poll(3, TimeUnit.MILLISECONDS) + queue.remainingCapacity());
  }

  static void stages() throws Exception {
    CompletableFuture<Integer> product = CompletableFuture.supplyAsync(() -> 20)
        .thenApply(value -> value + 1)
        .thenCombine(CompletableFuture.completedFuture(2), (left, right) -> left * right);
    System.out.println(product.get() + " " + product.join() + product.isDone());
    CompletableFuture<String> failed = CompletableFuture.supplyAsync(() -> {
      throw new IllegalArgumentException("no");
    });
    System.out.println(failed.handle((value, error) -> value + "/" + error.getClass().getSimpleName()).get());
    try {
      failed.join();
    } catch (CompletionException e) {
      System.out.println(e.getCause().getMessage());
    }
    CompletableFuture<Integer> composed = product.thenCompose(value -> CompletableFuture.supplyAsync(() -> value / 2));
    CompletableFuture<Void> all = CompletableFuture.allOf(product, composed);
    all.join();
    System.out.println(composed.getNow(0) + " " + all.isDone() + failed.exceptionally(error -> "other").get());
  }

  static void timers() throws Exception {
    ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor();
    List<String> order = new ArrayList<>();
    ScheduledFuture<String> late = timer.schedule(() -> {
      order.add("late");
      return "value";
    }, 12, TimeUnit.MILLISECONDS);
    timer.schedule(() -> order.add("early"), 3, TimeUnit.MILLISECONDS);
    System.out.println(late.get() + " " + order);
    AtomicInteger ticks = new AtomicInteger();
    CountDownLatch three = new CountDownLatch(3);
    ScheduledFuture<?> ticking = timer.scheduleAtFixedRate(() -> {
      ticks.incrementAndGet();
      three.countDown();
    }, 0, 2, TimeUnit.MILLISECONDS);
    three.await();
    System.out.println(ticking.cancel(false) + " " + ticking.isCancelled() + (ticks.get() >= 3));
    timer.shutdownNow();
    ScheduledExecutorService idle = Executors.newSingleThreadScheduledExecutor();
    idle.schedule(() -> order.add("never"), 1, TimeUnit.HOURS);
    idle.schedule(() -> order.add("never"), 2, TimeUnit.HOURS);
    System.out.println(idle.shutdownNow().size() + " " + idle.isShutdown() + timer.isShutdown());
  }

  static void waiting() throws Exception {
    CountDownLatch latch = new CountDownLatch(1);
    CyclicBarrier barrier = new CyclicBarrier(2, () -> System.out.println("both"));
    Thread other = new Thread(() -> {
      try {
        DEPTH.set(DEPTH.get() + 1);
        Thread.sleep(8);
        latch.countDown();
        barrier.await();
      } catch (Exception e) {
        System.out.println(e);
      }
    });
    other.start();
    System.out.println(latch.await(1, TimeUnit.MILLISECONDS));
    latch.await();
    barrier.await();
    other.join();
    Semaphore permits = new Semaphore(2);
    System.out.println(permits.tryAcquire(3) + " " + permits.tryAcquire() + permits.availablePermits());
    System.out.println(latch.getCount() + " " + DEPTH.get());
  }

  public static void main(String[] args) throws Exception {
    executors();
    queues();
    stages();
    timers();
    waiting();
  }
}
