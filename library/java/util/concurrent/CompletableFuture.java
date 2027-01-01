package java.util.concurrent;

import java.lang.Turn;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/** A result that somebody completes, and the steps that wait for it. */
public class CompletableFuture<T> implements Future<T>, CompletionStage<T> {
  /** Marks work that an async method gives to an executor. */
  public interface AsynchronousCompletionTask {}

  /** A step that waits. The newest comes first. */
  private static final class Waiting {
    final Runnable step;
    final Waiting next;

    Waiting(Runnable step, Waiting next) {
      this.step = step;
      this.next = next;
    }
  }

  private T value;
  private Throwable error;
  private boolean done;
  private Waiting waiting;

  public CompletableFuture() {}

  // ---- Ends ----

  private boolean end(T result, Throwable failure) {
    if (done) return false;
    value = result;
    error = failure;
    done = true;
    while (waiting != null) {
      Runnable step = waiting.step;
      waiting = waiting.next;
      step.run();
    }
    return true;
  }

  public boolean complete(T result) {
    return end(result, null);
  }

  public boolean completeExceptionally(Throwable failure) {
    if (failure == null) throw new NullPointerException();
    return end(null, failure);
  }

  @Override
  public boolean cancel(boolean interrupt) {
    return end(null, new CancellationException()) || isCancelled();
  }

  public void obtrudeValue(T result) {
    done = false;
    end(result, null);
  }

  public void obtrudeException(Throwable failure) {
    if (failure == null) throw new NullPointerException();
    done = false;
    end(null, failure);
  }

  @Override
  public boolean isDone() {
    return done;
  }

  @Override
  public boolean isCancelled() {
    return error instanceof CancellationException;
  }

  public boolean isCompletedExceptionally() {
    return error != null;
  }

  public int getNumberOfDependents() {
    int count = 0;
    for (Waiting each = waiting; each != null; each = each.next) count++;
    return count;
  }

  // ---- Results ----

  private T answer() throws ExecutionException {
    if (error == null) return value;
    if (error instanceof CancellationException) throw (CancellationException) error;
    Throwable cause = error instanceof CompletionException ? error.getCause() : null;
    throw new ExecutionException(cause == null ? error : cause);
  }

  @Override
  public T get() throws InterruptedException, ExecutionException {
    if (!done) Turn.waits(() -> done, 0);
    return answer();
  }

  @Override
  public T get(long time, TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException {
    if (!done && !Turn.waits(() -> done, unit.$end(time))) throw new TimeoutException();
    return answer();
  }

  public T join() {
    if (!done) Turn.await(() -> done, 0);
    if (error == null) return value;
    if (error instanceof CancellationException) throw (CancellationException) error;
    throw wrapped(error);
  }

  public T getNow(T other) {
    return done ? join() : other;
  }

  @Override
  public T resultNow() {
    if (!done) throw new IllegalStateException("Task has not completed");
    if (isCancelled()) throw new IllegalStateException("Task was cancelled");
    if (error != null) throw new IllegalStateException("Task completed with exception");
    return value;
  }

  @Override
  public Throwable exceptionNow() {
    if (!done) throw new IllegalStateException("Task has not completed");
    if (isCancelled()) throw new IllegalStateException("Task was cancelled");
    if (error == null) throw new IllegalStateException("Task completed with a result");
    return error instanceof CompletionException && error.getCause() != null ? error.getCause() : error;
  }

  private static CompletionException wrapped(Throwable error) {
    return error instanceof CompletionException ? (CompletionException) error : new CompletionException(error);
  }

  // ---- Start ----

  public static <U> CompletableFuture<U> supplyAsync(Supplier<U> work) {
    return supplyAsync(work, ForkJoinPool.commonPool());
  }

  public static <U> CompletableFuture<U> supplyAsync(Supplier<U> work, Executor executor) {
    return new CompletableFuture<U>().completeAsync(work, executor);
  }

  public static CompletableFuture<Void> runAsync(Runnable work) {
    return runAsync(work, ForkJoinPool.commonPool());
  }

  public static CompletableFuture<Void> runAsync(Runnable work, Executor executor) {
    if (work == null) throw new NullPointerException();
    return new CompletableFuture<Void>().completeAsync(() -> {
      work.run();
      return null;
    }, executor);
  }

  public static <U> CompletableFuture<U> completedFuture(U value) {
    CompletableFuture<U> result = new CompletableFuture<U>();
    result.end(value, null);
    return result;
  }

  public static <U> CompletableFuture<U> failedFuture(Throwable error) {
    CompletableFuture<U> result = new CompletableFuture<U>();
    result.completeExceptionally(error);
    return result;
  }

  public static <U> CompletionStage<U> completedStage(U value) {
    return completedFuture(value);
  }

  public static <U> CompletionStage<U> failedStage(Throwable error) {
    return failedFuture(error);
  }

  public CompletableFuture<T> completeAsync(Supplier<? extends T> work) {
    return completeAsync(work, defaultExecutor());
  }

  public CompletableFuture<T> completeAsync(Supplier<? extends T> work, Executor executor) {
    if (work == null || executor == null) throw new NullPointerException();
    executor.execute(() -> {
      if (done) return;
      try {
        complete(work.get());
      } catch (Throwable failure) {
        end(null, wrapped(failure));
      }
    });
    return this;
  }

  public CompletableFuture<T> orTimeout(long time, TimeUnit unit) {
    later(time, unit, () -> end(null, new TimeoutException()));
    return this;
  }

  public CompletableFuture<T> completeOnTimeout(T value, long time, TimeUnit unit) {
    later(time, unit, () -> end(value, null));
    return this;
  }

  private void later(long time, TimeUnit unit, Runnable step) {
    if (done) return;
    double end = unit.$end(time);
    Turn.begin(() -> {
      Turn.await(() -> done, end);
      if (!done) step.run();
    });
  }

  public static Executor delayedExecutor(long time, TimeUnit unit) {
    return delayedExecutor(time, unit, ForkJoinPool.commonPool());
  }

  public static Executor delayedExecutor(long time, TimeUnit unit, Executor executor) {
    if (executor == null) throw new NullPointerException();
    return work -> {
      double end = unit.$end(time);
      Turn.begin(() -> {
        Turn.await(() -> false, end);
        executor.execute(work);
      });
    };
  }

  public Executor defaultExecutor() {
    return ForkJoinPool.commonPool();
  }

  public <U> CompletableFuture<U> newIncompleteFuture() {
    return new CompletableFuture<U>();
  }

  @Override
  public CompletableFuture<T> toCompletableFuture() {
    return this;
  }

  public CompletableFuture<T> copy() {
    CompletableFuture<T> result = newIncompleteFuture();
    ready(() -> pass(result));
    return result;
  }

  public CompletionStage<T> minimalCompletionStage() {
    return copy();
  }

  // ---- Steps ----

  /** Runs STEP at the end, or now if this has ended. */
  private void ready(Runnable step) {
    if (done) {
      step.run();
    } else {
      waiting = new Waiting(step, waiting);
    }
  }

  private void pass(CompletableFuture<T> next) {
    next.end(value, error == null ? null : wrapped(error));
  }

  /** What a step does with the future that it completes. */
  private interface Step<R> {
    void to(CompletableFuture<R> next);
  }

  /** Runs STEP for NEXT, in EXECUTOR unless it is null. An error of the step ends NEXT. */
  private static <R> void run(Executor executor, CompletableFuture<R> next, Step<R> step) {
    Runnable work = () -> {
      if (next.done) return;
      try {
        step.to(next);
      } catch (Throwable failure) {
        next.end(null, wrapped(failure));
      }
    };
    if (executor == null) {
      work.run();
      return;
    }
    try {
      executor.execute(work);
    } catch (Throwable failure) {
      next.end(null, wrapped(failure));
    }
  }

  /** The future of a step that runs at the end of this one, also after an error if ALWAYS. */
  private <R> CompletableFuture<R> after(Executor executor, boolean always, Step<R> step) {
    CompletableFuture<R> next = newIncompleteFuture();
    ready(() -> {
      if (error != null && !always) {
        next.end(null, wrapped(error));
      } else {
        run(executor, next, step);
      }
    });
    return next;
  }

  /** The future of a step that runs when this and OTHER have ended. */
  private <U, R> CompletableFuture<R> both(
      CompletionStage<? extends U> other, Executor executor, Step<R> step) {
    CompletableFuture<R> next = newIncompleteFuture();
    CompletableFuture<?> second = other.toCompletableFuture();
    boolean[] ran = new boolean[1];
    Runnable ready = () -> {
      if (ran[0] || !done || !second.done) return;
      ran[0] = true;
      Throwable failure = error != null ? error : second.error;
      if (failure != null) {
        next.end(null, wrapped(failure));
      } else {
        run(executor, next, step);
      }
    };
    ready(ready);
    second.ready(ready);
    return next;
  }

  /** The future of a step for the first of this and OTHER to end. */
  private <R> CompletableFuture<R> either(
      CompletionStage<?> other, Executor executor, BiConsumer<Object, CompletableFuture<R>> step) {
    CompletableFuture<R> next = newIncompleteFuture();
    CompletableFuture<?> second = other.toCompletableFuture();
    boolean[] ran = new boolean[1];
    Runnable ready = () -> {
      if (ran[0]) return;
      ran[0] = true;
      CompletableFuture<?> first = done ? this : second;
      if (first.error != null) {
        next.end(null, wrapped(first.error));
      } else {
        run(executor, next, to -> step.accept(first.value, to));
      }
    };
    ready(ready);
    if (!ran[0]) second.ready(ready);
    return next;
  }

  private static <T> T given(T work) {
    if (work == null) throw new NullPointerException();
    return work;
  }

  private <U> CompletableFuture<U> thenApplyOn(
      Function<? super T, ? extends U> work, Executor executor) {
    given(work);
    return after(executor, false, next -> next.end(work.apply(value), null));
  }

  @Override
  public <U> CompletableFuture<U> thenApply(Function<? super T, ? extends U> work) {
    return thenApplyOn(work, null);
  }

  @Override
  public <U> CompletableFuture<U> thenApplyAsync(Function<? super T, ? extends U> work) {
    return thenApplyOn(work, defaultExecutor());
  }

  @Override
  public <U> CompletableFuture<U> thenApplyAsync(Function<? super T, ? extends U> work, Executor executor) {
    return thenApplyOn(work, given(executor));
  }

  private CompletableFuture<Void> thenAcceptOn(
      Consumer<? super T> work, Executor executor) {
    given(work);
    return after(executor, false, next -> {
      work.accept(value);
      next.end(null, null);
    });
  }

  @Override
  public CompletableFuture<Void> thenAccept(Consumer<? super T> work) {
    return thenAcceptOn(work, null);
  }

  @Override
  public CompletableFuture<Void> thenAcceptAsync(Consumer<? super T> work) {
    return thenAcceptOn(work, defaultExecutor());
  }

  @Override
  public CompletableFuture<Void> thenAcceptAsync(Consumer<? super T> work, Executor executor) {
    return thenAcceptOn(work, given(executor));
  }

  private CompletableFuture<Void> thenRunOn(
      Runnable work, Executor executor) {
    given(work);
    return after(executor, false, next -> {
      work.run();
      next.end(null, null);
    });
  }

  @Override
  public CompletableFuture<Void> thenRun(Runnable work) {
    return thenRunOn(work, null);
  }

  @Override
  public CompletableFuture<Void> thenRunAsync(Runnable work) {
    return thenRunOn(work, defaultExecutor());
  }

  @Override
  public CompletableFuture<Void> thenRunAsync(Runnable work, Executor executor) {
    return thenRunOn(work, given(executor));
  }

  private <U, R> CompletableFuture<R> thenCombineOn(
      CompletionStage<? extends U> other, BiFunction<? super T, ? super U, ? extends R> work, Executor executor) {
    given(work);
    return both(other, executor, next -> next.end(work.apply(value, other.toCompletableFuture().value), null));
  }

  @Override
  public <U, R> CompletableFuture<R> thenCombine(
      CompletionStage<? extends U> other, BiFunction<? super T, ? super U, ? extends R> work) {
    return thenCombineOn(other, work, null);
  }

  @Override
  public <U, R> CompletableFuture<R> thenCombineAsync(
      CompletionStage<? extends U> other, BiFunction<? super T, ? super U, ? extends R> work) {
    return thenCombineOn(other, work, defaultExecutor());
  }

  @Override
  public <U, R> CompletableFuture<R> thenCombineAsync(
      CompletionStage<? extends U> other, BiFunction<? super T, ? super U, ? extends R> work, Executor executor) {
    return thenCombineOn(other, work, given(executor));
  }

  private <U> CompletableFuture<Void> thenAcceptBothOn(
      CompletionStage<? extends U> other, BiConsumer<? super T, ? super U> work, Executor executor) {
    given(work);
    return both(other, executor, next -> {
      work.accept(value, other.toCompletableFuture().value);
      next.end(null, null);
    });
  }

  @Override
  public <U> CompletableFuture<Void> thenAcceptBoth(
      CompletionStage<? extends U> other, BiConsumer<? super T, ? super U> work) {
    return thenAcceptBothOn(other, work, null);
  }

  @Override
  public <U> CompletableFuture<Void> thenAcceptBothAsync(
      CompletionStage<? extends U> other, BiConsumer<? super T, ? super U> work) {
    return thenAcceptBothOn(other, work, defaultExecutor());
  }

  @Override
  public <U> CompletableFuture<Void> thenAcceptBothAsync(
      CompletionStage<? extends U> other, BiConsumer<? super T, ? super U> work, Executor executor) {
    return thenAcceptBothOn(other, work, given(executor));
  }

  private CompletableFuture<Void> runAfterBothOn(
      CompletionStage<?> other, Runnable work, Executor executor) {
    given(work);
    return both(other, executor, next -> {
      work.run();
      next.end(null, null);
    });
  }

  @Override
  public CompletableFuture<Void> runAfterBoth(CompletionStage<?> other, Runnable work) {
    return runAfterBothOn(other, work, null);
  }

  @Override
  public CompletableFuture<Void> runAfterBothAsync(CompletionStage<?> other, Runnable work) {
    return runAfterBothOn(other, work, defaultExecutor());
  }

  @Override
  public CompletableFuture<Void> runAfterBothAsync(
      CompletionStage<?> other, Runnable work, Executor executor) {
    return runAfterBothOn(other, work, given(executor));
  }

  private <U> CompletableFuture<U> applyToEitherOn(
      CompletionStage<? extends T> other, Function<? super T, U> work, Executor executor) {
    given(work);
    return either(other, executor, (first, next) -> next.end(work.apply((T) first), null));
  }

  @Override
  public <U> CompletableFuture<U> applyToEither(
      CompletionStage<? extends T> other, Function<? super T, U> work) {
    return applyToEitherOn(other, work, null);
  }

  @Override
  public <U> CompletableFuture<U> applyToEitherAsync(
      CompletionStage<? extends T> other, Function<? super T, U> work) {
    return applyToEitherOn(other, work, defaultExecutor());
  }

  @Override
  public <U> CompletableFuture<U> applyToEitherAsync(
      CompletionStage<? extends T> other, Function<? super T, U> work, Executor executor) {
    return applyToEitherOn(other, work, given(executor));
  }

  private CompletableFuture<Void> acceptEitherOn(
      CompletionStage<? extends T> other, Consumer<? super T> work, Executor executor) {
    given(work);
    return either(other, executor, (first, next) -> {
      work.accept((T) first);
      next.end(null, null);
    });
  }

  @Override
  public CompletableFuture<Void> acceptEither(CompletionStage<? extends T> other, Consumer<? super T> work) {
    return acceptEitherOn(other, work, null);
  }

  @Override
  public CompletableFuture<Void> acceptEitherAsync(
      CompletionStage<? extends T> other, Consumer<? super T> work) {
    return acceptEitherOn(other, work, defaultExecutor());
  }

  @Override
  public CompletableFuture<Void> acceptEitherAsync(
      CompletionStage<? extends T> other, Consumer<? super T> work, Executor executor) {
    return acceptEitherOn(other, work, given(executor));
  }

  private CompletableFuture<Void> runAfterEitherOn(
      CompletionStage<?> other, Runnable work, Executor executor) {
    given(work);
    return either(other, executor, (first, next) -> {
      work.run();
      next.end(null, null);
    });
  }

  @Override
  public CompletableFuture<Void> runAfterEither(CompletionStage<?> other, Runnable work) {
    return runAfterEitherOn(other, work, null);
  }

  @Override
  public CompletableFuture<Void> runAfterEitherAsync(CompletionStage<?> other, Runnable work) {
    return runAfterEitherOn(other, work, defaultExecutor());
  }

  @Override
  public CompletableFuture<Void> runAfterEitherAsync(
      CompletionStage<?> other, Runnable work, Executor executor) {
    return runAfterEitherOn(other, work, given(executor));
  }

  private <U> CompletableFuture<U> thenComposeOn(
      Function<? super T, ? extends CompletionStage<U>> work, Executor executor) {
    given(work);
    return after(executor, false, next -> {
      CompletableFuture<U> inner = work.apply(value).toCompletableFuture();
      inner.ready(() -> inner.pass(next));
    });
  }

  @Override
  public <U> CompletableFuture<U> thenCompose(Function<? super T, ? extends CompletionStage<U>> work) {
    return thenComposeOn(work, null);
  }

  @Override
  public <U> CompletableFuture<U> thenComposeAsync(Function<? super T, ? extends CompletionStage<U>> work) {
    return thenComposeOn(work, defaultExecutor());
  }

  @Override
  public <U> CompletableFuture<U> thenComposeAsync(
      Function<? super T, ? extends CompletionStage<U>> work, Executor executor) {
    return thenComposeOn(work, given(executor));
  }

  private <U> CompletableFuture<U> handleOn(
      BiFunction<? super T, Throwable, ? extends U> work, Executor executor) {
    given(work);
    return after(executor, true, next -> next.end(work.apply(value, error), null));
  }

  @Override
  public <U> CompletableFuture<U> handle(BiFunction<? super T, Throwable, ? extends U> work) {
    return handleOn(work, null);
  }

  @Override
  public <U> CompletableFuture<U> handleAsync(BiFunction<? super T, Throwable, ? extends U> work) {
    return handleOn(work, defaultExecutor());
  }

  @Override
  public <U> CompletableFuture<U> handleAsync(
      BiFunction<? super T, Throwable, ? extends U> work, Executor executor) {
    return handleOn(work, given(executor));
  }

  private CompletableFuture<T> whenCompleteOn(
      BiConsumer<? super T, ? super Throwable> work, Executor executor) {
    given(work);
    return after(executor, true, next -> {
      try {
        work.accept(value, error);
      } catch (Throwable failure) {
        if (error == null) throw failure;
      }
      pass(next);
    });
  }

  @Override
  public CompletableFuture<T> whenComplete(BiConsumer<? super T, ? super Throwable> work) {
    return whenCompleteOn(work, null);
  }

  @Override
  public CompletableFuture<T> whenCompleteAsync(BiConsumer<? super T, ? super Throwable> work) {
    return whenCompleteOn(work, defaultExecutor());
  }

  @Override
  public CompletableFuture<T> whenCompleteAsync(
      BiConsumer<? super T, ? super Throwable> work, Executor executor) {
    return whenCompleteOn(work, given(executor));
  }

  private CompletableFuture<T> exceptionallyOn(
      Function<Throwable, ? extends T> work, Executor executor) {
    given(work);
    return after(executor, true, next -> next.end(error == null ? value : work.apply(error), null));
  }

  @Override
  public CompletableFuture<T> exceptionally(Function<Throwable, ? extends T> work) {
    return exceptionallyOn(work, null);
  }

  @Override
  public CompletableFuture<T> exceptionallyAsync(Function<Throwable, ? extends T> work) {
    return exceptionallyOn(work, defaultExecutor());
  }

  @Override
  public CompletableFuture<T> exceptionallyAsync(Function<Throwable, ? extends T> work, Executor executor) {
    return exceptionallyOn(work, given(executor));
  }

  private CompletableFuture<T> exceptionallyComposeOn(
      Function<Throwable, ? extends CompletionStage<T>> work, Executor executor) {
    given(work);
    return after(executor, true, next -> {
      if (error == null) {
        pass(next);
        return;
      }
      CompletableFuture<T> inner = work.apply(error).toCompletableFuture();
      inner.ready(() -> inner.pass(next));
    });
  }

  @Override
  public CompletableFuture<T> exceptionallyCompose(Function<Throwable, ? extends CompletionStage<T>> work) {
    return exceptionallyComposeOn(work, null);
  }

  @Override
  public CompletableFuture<T> exceptionallyComposeAsync(
      Function<Throwable, ? extends CompletionStage<T>> work) {
    return exceptionallyComposeOn(work, defaultExecutor());
  }

  @Override
  public CompletableFuture<T> exceptionallyComposeAsync(
      Function<Throwable, ? extends CompletionStage<T>> work, Executor executor) {
    return exceptionallyComposeOn(work, given(executor));
  }

  // ---- Several futures ----

  public static CompletableFuture<Void> allOf(CompletableFuture<?>... futures) {
    CompletableFuture<Void> all = new CompletableFuture<Void>();
    int[] left = {futures.length};
    Runnable ready = () -> {
      if (--left[0] > 0) return;
      for (CompletableFuture<?> each : futures) {
        if (each.error != null) {
          all.end(null, wrapped(each.error));
          return;
        }
      }
      all.end(null, null);
    };
    if (futures.length == 0) all.end(null, null);
    for (CompletableFuture<?> each : futures) each.ready(ready);
    return all;
  }

  public static CompletableFuture<Object> anyOf(CompletableFuture<?>... futures) {
    CompletableFuture<Object> any = new CompletableFuture<Object>();
    for (CompletableFuture<?> each : futures) {
      each.ready(() -> any.end(each.value, each.error == null ? null : wrapped(each.error)));
    }
    return any;
  }

  @Override
  public String toString() {
    int count = getNumberOfDependents();
    return "java.util.concurrent.CompletableFuture@" + Integer.toHexString(hashCode())
        + (done ? error == null ? "[Completed normally]" : "[Completed exceptionally: " + error + "]"
            : count == 0 ? "[Not completed]" : "[Not completed, " + count + " dependents]");
  }
}
