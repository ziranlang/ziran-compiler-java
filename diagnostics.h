/* Exception classes with diagnostic fields in addition to message and cause. */
static const char *diagnostic_arities(const char *owner) {
  static const struct {
    const char *name, *arities;
  } types[] = {
      {"java.awt.print.PrinterIOException", "1"},
      {"java.util.regex.PatternSyntaxException", "3"},
      {"javax.script.ScriptException", "134"},
      {"javax.swing.text.BadLocationException", "2"},
      {"javax.swing.text.ChangedCharSetException", "2"},
      {"org.w3c.dom.DOMException", "2"},
      {"org.w3c.dom.events.EventException", "2"},
      {"org.w3c.dom.ls.LSException", "2"},
      {"org.w3c.dom.ranges.RangeException", "2"},
      {"org.w3c.dom.xpath.XPathException", "2"},
      {"com.sun.tools.attach.AgentInitializationException", "012"},
      {"com.sun.jdi.InternalException", "012"},
      {"com.sun.jdi.ClassNotLoadedException", "12"},
  };

  if (!strstr(owner, "Exception")) {
    return NULL;
  }
  for (size_t i = 0; i < sizeof types / sizeof *types; i++) {
    if (!strcmp(owner, types[i].name)) {
      return types[i].arities;
    }
  }
  return NULL;
}
