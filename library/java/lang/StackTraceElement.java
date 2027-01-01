package java.lang;

import java.io.Serializable;

public final class StackTraceElement implements Serializable {
  private final String loader, module, version, type, method, file;
  private final int line;

  public StackTraceElement(String type, String method, String file, int line) {
    this(null, null, null, type, method, file, line);
  }

  public StackTraceElement(String loader, String module, String version, String type, String method, String file, int line) {
    if (type == null) throw new NullPointerException("Declaring class is null");
    if (method == null) throw new NullPointerException("Method name is null");
    this.loader = loader;
    this.module = module;
    this.version = version;
    this.type = type;
    this.method = method;
    this.file = file;
    this.line = line;
  }

  public String getFileName() {
    return file;
  }

  public int getLineNumber() {
    return line;
  }

  public String getModuleName() {
    return module;
  }

  public String getModuleVersion() {
    return version;
  }

  public String getClassLoaderName() {
    return loader;
  }

  public String getClassName() {
    return type;
  }

  public String getMethodName() {
    return method;
  }

  public boolean isNativeMethod() {
    return line == -2;
  }

  public String toString() {
    String owner = loader == null || loader.isEmpty() ? "" : loader + "/";
    if (module != null && !module.isEmpty()) owner += version == null || version.isEmpty() ? module : module + "@" + version;
    String place = isNativeMethod() ? "Native Method" : file == null ? "Unknown Source" : line < 0 ? file : file + ":" + line;
    return (owner.isEmpty() ? "" : owner + "/") + type + "." + method + "(" + place + ")";
  }

  private static boolean same(String one, String other) {
    return one == null ? other == null : one.equals(other);
  }

  public boolean equals(Object other) {
    if (!(other instanceof StackTraceElement)) return false;
    StackTraceElement e = (StackTraceElement) other;
    return line == e.line && type.equals(e.type) && method.equals(e.method) && same(file, e.file)
        && same(loader, e.loader) && same(module, e.module) && same(version, e.version);
  }

  public int hashCode() {
    int hash = 31 * type.hashCode() + method.hashCode();
    for (String part : new String[] {loader, module, version, file}) hash = 31 * hash + (part == null ? 0 : part.hashCode());
    return 31 * hash + line;
  }
}
