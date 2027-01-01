class ExceptionCauses {
  static class Own extends RuntimeException {
    Own(String m, Throwable c) {
      super(m, c);
    }
  }
  static void run(Runnable r) {
    try {
      r.run();
    } catch (RuntimeException e) {
      Throwable c = e.getCause();
      System.out.println(e + " | " + e.getCause() + " | " + (c == null) + " "
          + (c instanceof IllegalArgumentException) + " "
          + (c != null ? c.getMessage() : "-"));
    }
  }
  public static void main(String[] a) {
    run(() -> { throw new RuntimeException("r", new IllegalArgumentException("c")); });
    run(() -> { throw new IllegalStateException("x"); });
    run(() -> { throw new Own("o", new Own("p", null)); });
    run(() -> { throw new RuntimeException(new IllegalStateException("w")); });
    try {
      Object o = null;
      o.toString();
    } catch (NullPointerException e) {
      System.out.println("npe");
    }
    Throwable t = new Exception("a", new Error("b"));
    while (t != null) {
      System.out.println(t);
      t = t.getCause();
    }
  }
}
