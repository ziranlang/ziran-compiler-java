package java.util.concurrent;

/** A task that ends when a number of others have, and then counts for the one above it. */
public abstract class CountedCompleter<T> extends ForkJoinTask<T> {
  private final CountedCompleter<?> $above;
  private int $pending;

  protected CountedCompleter() {
    this(null, 0);
  }

  protected CountedCompleter(CountedCompleter<?> above) {
    this(above, 0);
  }

  protected CountedCompleter(CountedCompleter<?> above, int pending) {
    $above = above;
    $pending = pending;
  }

  public abstract void compute();

  public void onCompletion(CountedCompleter<?> caller) {}

  public boolean onExceptionalCompletion(Throwable error, CountedCompleter<?> caller) {
    return true;
  }

  public final CountedCompleter<?> getCompleter() {
    return $above;
  }

  public final CountedCompleter<?> getRoot() {
    CountedCompleter<?> root = this;
    while (root.$above != null) root = root.$above;
    return root;
  }

  public final int getPendingCount() {
    return $pending;
  }

  public final void setPendingCount(int count) {
    $pending = count;
  }

  public final void addToPendingCount(int count) {
    $pending += count;
  }

  public final boolean compareAndSetPendingCount(int expected, int count) {
    if ($pending != expected) return false;
    $pending = count;
    return true;
  }

  public final int decrementPendingCountUnlessZero() {
    return $pending == 0 ? 0 : $pending--;
  }

  /** Counts for this task and those above it. CALLS says whether each hears of its end. */
  private void $counts(boolean calls) {
    CountedCompleter<?> at = this, caller = this;
    while (at.$pending == 0) {
      if (calls) at.onCompletion(caller);
      caller = at;
      at = at.$above;
      if (at == null) {
        caller.quietlyComplete();
        return;
      }
    }
    at.$pending--;
  }

  public final void tryComplete() {
    $counts(true);
  }

  public final void propagateCompletion() {
    $counts(false);
  }

  @Override
  public void complete(T value) {
    setRawResult(value);
    onCompletion(this);
    quietlyComplete();
    if ($above != null) $above.tryComplete();
  }

  public final CountedCompleter<?> firstComplete() {
    if ($pending == 0) return this;
    $pending--;
    return null;
  }

  public final CountedCompleter<?> nextComplete() {
    if ($above != null) return $above.firstComplete();
    quietlyComplete();
    return null;
  }

  public final void quietlyCompleteRoot() {
    getRoot().quietlyComplete();
  }

  public final void helpComplete(int most) {
    for (int i = 0; i < most && !isDone(); i++) {
      if (!ForkJoinPool.$current().$runForked()) return;
    }
  }

  @Override
  public void completeExceptionally(Throwable error) {
    CountedCompleter<?> at = this, caller = this;
    if (!at.$fails(error)) return;
    while (at.onExceptionalCompletion(error, caller)) {
      caller = at;
      at = at.$above;
      if (at == null || !at.$fails(error)) return;
    }
  }

  @Override
  protected final boolean exec() {
    compute();
    return false;
  }

  @Override
  public T getRawResult() {
    return null;
  }

  @Override
  protected void setRawResult(T value) {}
}
