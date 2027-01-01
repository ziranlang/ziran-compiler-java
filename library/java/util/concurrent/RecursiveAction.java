package java.util.concurrent;

public abstract class RecursiveAction extends ForkJoinTask<Void> {
  public RecursiveAction() {
    super();
  }

  protected abstract void compute();

  @Override
  Void $compute() {
    compute();
    return null;
  }
}
