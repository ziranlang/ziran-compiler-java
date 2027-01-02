/* Stateful java.util text consumers. Matcher offsets and scanner positions use UTF-16
 * units. */
static const char *scan_type(const char *owner) {
  if (!strcmp(owner, "java.util.StringJoiner")) {
    return "$StringJoiner";
  }
  if (!strcmp(owner, "java.util.StringTokenizer")) {
    return "$Tokens";
  }
  if (!strcmp(owner, "java.util.Scanner")) {
    return "$Scanner";
  }
  if (!strcmp(owner, "java.util.regex.Pattern")) {
    return "$Pattern";
  }
  if (!strcmp(owner, "java.util.regex.Matcher") ||
      !strcmp(owner, "java.util.regex.MatchResult")) {
    return "$Matcher";
  }
  return NULL;
}

static const char *scan_call(Java *j) {
  if (j->l.token.kind != TOK_NAME || (strcmp(j->l.token.text, "java") &&
                                      !lookup(j->declared_types, j->l.token.text))) {
    return NULL;
  }
  Lexer l;
  const char *owner = "java.util.regex.Pattern", *m = sdk_call(j, owner, &l);
  const char *fn = NULL;
  if (m) {
    if (!strcmp(m, "compile")) {
      fn = "new $Pattern";
    } else if (!strcmp(m, "matches")) {
      fn = "$rxMatches";
    } else if (!strcmp(m, "quote")) {
      fn = "$rxQuote";
    }
  } else {
    m = sdk_call(j, "java.util.regex.Matcher", &l);
    if (m && !strcmp(m, "quoteReplacement")) {
      fn = "$rxReplacement";
    }
  }
  if (!fn) {
    return NULL;
  }
  while (j->l.token.start < l.token.start) {
    next(j);
  }
  j->scan = 1;
  write_word(j, fn);
  arguments(j);
  return !strcmp(m, "compile") ? owner : !strcmp(m, "matches") ? "boolean" : "String";
}
