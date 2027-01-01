package java.util.concurrent;

import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;

/** A step that runs when other steps have ended. */
public interface CompletionStage<T> {
  <U> CompletionStage<U> thenApply(Function<? super T, ? extends U> work);

  <U> CompletionStage<U> thenApplyAsync(Function<? super T, ? extends U> work);

  <U> CompletionStage<U> thenApplyAsync(Function<? super T, ? extends U> work, Executor executor);

  CompletionStage<Void> thenAccept(Consumer<? super T> work);

  CompletionStage<Void> thenAcceptAsync(Consumer<? super T> work);

  CompletionStage<Void> thenAcceptAsync(Consumer<? super T> work, Executor executor);

  CompletionStage<Void> thenRun(Runnable work);

  CompletionStage<Void> thenRunAsync(Runnable work);

  CompletionStage<Void> thenRunAsync(Runnable work, Executor executor);

  <U, R> CompletionStage<R> thenCombine(
      CompletionStage<? extends U> other, BiFunction<? super T, ? super U, ? extends R> work);

  <U, R> CompletionStage<R> thenCombineAsync(
      CompletionStage<? extends U> other, BiFunction<? super T, ? super U, ? extends R> work);

  <U, R> CompletionStage<R> thenCombineAsync(
      CompletionStage<? extends U> other, BiFunction<? super T, ? super U, ? extends R> work, Executor executor);

  <U> CompletionStage<Void> thenAcceptBoth(
      CompletionStage<? extends U> other, BiConsumer<? super T, ? super U> work);

  <U> CompletionStage<Void> thenAcceptBothAsync(
      CompletionStage<? extends U> other, BiConsumer<? super T, ? super U> work);

  <U> CompletionStage<Void> thenAcceptBothAsync(
      CompletionStage<? extends U> other, BiConsumer<? super T, ? super U> work, Executor executor);

  CompletionStage<Void> runAfterBoth(CompletionStage<?> other, Runnable work);

  CompletionStage<Void> runAfterBothAsync(CompletionStage<?> other, Runnable work);

  CompletionStage<Void> runAfterBothAsync(CompletionStage<?> other, Runnable work, Executor executor);

  <U> CompletionStage<U> applyToEither(CompletionStage<? extends T> other, Function<? super T, U> work);

  <U> CompletionStage<U> applyToEitherAsync(CompletionStage<? extends T> other, Function<? super T, U> work);

  <U> CompletionStage<U> applyToEitherAsync(
      CompletionStage<? extends T> other, Function<? super T, U> work, Executor executor);

  CompletionStage<Void> acceptEither(CompletionStage<? extends T> other, Consumer<? super T> work);

  CompletionStage<Void> acceptEitherAsync(CompletionStage<? extends T> other, Consumer<? super T> work);

  CompletionStage<Void> acceptEitherAsync(
      CompletionStage<? extends T> other, Consumer<? super T> work, Executor executor);

  CompletionStage<Void> runAfterEither(CompletionStage<?> other, Runnable work);

  CompletionStage<Void> runAfterEitherAsync(CompletionStage<?> other, Runnable work);

  CompletionStage<Void> runAfterEitherAsync(CompletionStage<?> other, Runnable work, Executor executor);

  <U> CompletionStage<U> thenCompose(Function<? super T, ? extends CompletionStage<U>> work);

  <U> CompletionStage<U> thenComposeAsync(Function<? super T, ? extends CompletionStage<U>> work);

  <U> CompletionStage<U> thenComposeAsync(
      Function<? super T, ? extends CompletionStage<U>> work, Executor executor);

  <U> CompletionStage<U> handle(BiFunction<? super T, Throwable, ? extends U> work);

  <U> CompletionStage<U> handleAsync(BiFunction<? super T, Throwable, ? extends U> work);

  <U> CompletionStage<U> handleAsync(BiFunction<? super T, Throwable, ? extends U> work, Executor executor);

  CompletionStage<T> whenComplete(BiConsumer<? super T, ? super Throwable> work);

  CompletionStage<T> whenCompleteAsync(BiConsumer<? super T, ? super Throwable> work);

  CompletionStage<T> whenCompleteAsync(BiConsumer<? super T, ? super Throwable> work, Executor executor);

  CompletionStage<T> exceptionally(Function<Throwable, ? extends T> work);

  CompletionStage<T> exceptionallyAsync(Function<Throwable, ? extends T> work);

  CompletionStage<T> exceptionallyAsync(Function<Throwable, ? extends T> work, Executor executor);

  CompletionStage<T> exceptionallyCompose(Function<Throwable, ? extends CompletionStage<T>> work);

  CompletionStage<T> exceptionallyComposeAsync(Function<Throwable, ? extends CompletionStage<T>> work);

  CompletionStage<T> exceptionallyComposeAsync(
      Function<Throwable, ? extends CompletionStage<T>> work, Executor executor);

  CompletableFuture<T> toCompletableFuture();
}
