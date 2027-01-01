package java.util.concurrent;

public abstract class RecursiveTask<V> extends ForkJoinTask<V> {
  public RecursiveTask() {
    super();
  }

  protected abstract V compute();

  @Override
  V $compute() {
    return compute();
  }
}
