package java.nio.file;

import java.util.regex.PatternSyntaxException;

/** Patterns for names with * and ?, as regular expressions. */
class Glob {
  static String regex(String glob) {
    StringBuilder text = new StringBuilder("^");
    boolean group = false;
    for (int i = 0; i < glob.length(); i++) {
      char c = glob.charAt(i);
      switch (c) {
        case '\\':
          if (++i == glob.length()) throw new PatternSyntaxException("No character to escape", glob, i - 1);
          plain(text, glob.charAt(i));
          break;
        case '[':
          i = set(text, glob, i + 1);
          break;
        case '{':
          if (group) throw new PatternSyntaxException("Cannot nest groups", glob, i);
          group = true;
          text.append("(?:(?:");
          break;
        case '}':
          text.append(group ? "))" : "\\}");
          group = false;
          break;
        case ',':
          text.append(group ? ")|(?:" : ",");
          break;
        case '*':
          if (i + 1 < glob.length() && glob.charAt(i + 1) == '*') {
            text.append(".*");
            i++;
          } else text.append("[^/]*");
          break;
        case '?':
          text.append("[^/]");
          break;
        default:
          plain(text, c);
      }
    }
    if (group) throw new PatternSyntaxException("Missing '}", glob, glob.length() - 1);
    return text.append('$').toString();
  }

  private static void plain(StringBuilder text, char c) {
    if (".^$+{[]|()\\*?}".indexOf(c) >= 0) text.append('\\');
    text.append(c);
  }

  /** The characters in brackets from AT. Answers where they end. */
  private static int set(StringBuilder text, String glob, int at) {
    text.append("(?!/)[");
    int i = at;
    if (i < glob.length() && (glob.charAt(i) == '^' || glob.charAt(i) == '!')) {
      text.append(glob.charAt(i) == '^' ? "\\^" : "^");
      i++;
    }
    if (i < glob.length() && glob.charAt(i) == '-') {
      text.append("\\-");
      i++;
    }
    boolean range = false;
    char last = 0;
    for (; i < glob.length() && glob.charAt(i) != ']'; i++) {
      char c = glob.charAt(i);
      if (c == '/') throw new PatternSyntaxException("Explicit 'name separator' in class", glob, i);
      if (c == '-' && !range && i + 1 < glob.length() && glob.charAt(i + 1) != ']') {
        if (last == 0) throw new PatternSyntaxException("Invalid range", glob, i);
        range = true;
        text.append('-');
        continue;
      }
      if (range && c < last) throw new PatternSyntaxException("Invalid range", glob, i - 2);
      if ("\\[]&^-".indexOf(c) >= 0) text.append('\\');
      text.append(c);
      last = range ? 0 : c;
      range = false;
    }
    if (i == glob.length()) throw new PatternSyntaxException("Missing ']", glob, i);
    text.append(']');
    return i;
  }
}
