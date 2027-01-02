class WrittenTypes {
    static java.util.function.Function<String, Integer> len = s -> s.length();
    static java.util.function.Supplier<java.time.LocalDate> day =
        () -> java.time.LocalDate.of(2020, 2, 3);
    static java.util.Base64.Encoder enc = java.util.Base64.getEncoder();
    static void t(Runnable r) {
        try {
            r.run();
            System.out.println("ok");
        } catch (ClassCastException e) {
            System.out.println("cast");
        }
    }
    public static void main(String[] a) {
        System.out.println(System.Logger.Level.DEBUG.name());
        System.out.println(java.lang.Thread.State.NEW.name());
        Object o = new int[1], f = len, x = "x";
        java.lang.String s = "abc";
        java.lang.StringBuilder b = new java.lang.StringBuilder(s);
        java.lang.Runnable r = () -> System.out.println("run");
        Object q = r;
        System.out.println(len.apply(s) + " " + day.get() + " "
            + enc.encodeToString(new byte[] {1, 2}) + " " + b);
        t(() -> { Runnable z = (Runnable) o; });
        t(() -> { ((java.lang.Runnable) q).run(); });
        t(() -> { java.util.Comparator<?> z = (java.util.Comparator<?>) o; });
        t(() -> { java.util.function.Function<?, ?> z = (java.util.function.Function < ?, ? >) f;
        });
        t(() -> { int[] z = (int[]) x; });
        t(() -> { int[] z = (int[]) o; });
        t(() -> { String[] z = (String[]) o; });
        t(() -> { java.util.List<String> z = (java.util.List<String>) x; });
        t(() -> { java.util.Base64.Encoder z = (java.util.Base64.Encoder) x; });
        t(() -> {
            java.time.temporal.Temporal z =
                (java.time.temporal.Temporal) (Object) day.get();
        });
        java.nio.file.Path p = java.nio.file.Paths.get("a", "b");
        java.util.regex.Pattern n = java.util.regex.Pattern.compile("a+");
        java.text.DecimalFormat d = new java.text.DecimalFormat("0.00");
        java.util.concurrent.atomic.AtomicInteger i =
            new java.util.concurrent.atomic.AtomicInteger(4);
        System.out.println(p + " " + n + " " + d.format(2) + " " + i + " "
            + (o instanceof java.util.function.Function)
            + (f instanceof java.util.function.Function));
    }
}
