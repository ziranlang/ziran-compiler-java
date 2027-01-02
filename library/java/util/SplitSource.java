package java.util;

/** A collection that says itself how its spliterator walks. */
public interface SplitSource {
  /** The characteristics without those of a known size. */
  int $traits();
}
