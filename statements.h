static void synchronized_body(Java *j, const char *receiver) {
  write_word(j, format(j, "{ %s", monitor_call(j, "enter")));
  if (receiver) {
    write_word(j, receiver);
  } else {
    expect(j, "(");
    expression(j, NULL);
    expect(j, ")");
  }
  write_word(j, "); try");
  block_with_parameters(j, receiver ? j->locals : NULL);
  write_word(j, format(j, "finally { %s); } }", monitor_call(j, "exit")));
}

/* Each resource gets its own try, so a failure during construction still
 * closes every earlier resource in reverse order. Save existing variables in
 * a temporary: close must use the value obtained on entry. */
static void resource_block(Java *j) {
  Name *scope = j->locals;
  Name *resources = NULL;
  write_word(j, "{");
  do {
    take(j, "final");
    const char *key, *kind;
    write_word(j, "const");
    if (after(j, ")") || after(j, ";") || after(j, ".")) {
      key = format(j, "$resource%u", ++j->serial);
      write_word(j, key);
      write_word(j, "=");
      kind = operation(j, 2);
    } else {
      kind = type(j);
      key = declare_local(j, identifier(j), kind);
      Name *resource = j->locals;
      write_word(j, key);
      if (strcmp(kind, "var")) {
        annotation(j, kind);
      }
      expect(j, "=");
      write_word(j, "=");
      if (!null_branch(j)) {
        expression(j, kind);
      }
      kind = resource->type;
    }
    Name *close = find_member(j, kind, "close", 1);
    while (close && (strcmp(close->name, "close") || close->arity)) {
      close = close->next;
    }
    declare(j, &resources, key, close ? member_slot(j, close, 1) : "close", 0);
    write_word(j, format(j, "; let $failed%u: any; try {", ++j->serial));
    resources->arity = (int)j->serial;
  } while (take(j, ";") && !token_is(&j->l, ")"));
  expect(j, ")");
  block(j);
  j->closes = 1;
  for (Name *r = resources; r; r = r->next) {
    /* An error while closing is a part of the one that came before it. */
    write_word(
        j, format(j,
                  "} catch ($e: any) { $failed%d = $e; throw $e; } finally { if (%s != "
                  "null) { if ($failed%d === undefined) %s.%s(); else try { %s.%s(); } "
                  "catch ($x: any) { $errorSuppress($failed%d, $x); } } }",
                  r->arity, r->name, r->arity, r->name, r->type, r->name, r->type,
                  r->arity));
  }
  write_word(j, "}");
  j->locals = scope;
}

/* Whether a case of the switch whose body LOOK enters names a pattern or null, and in
 * NULLS whether one takes null. */
static int has_patterns(Lexer look, int *nulls) {
  int depth = 1, found = 0;
  *nulls = 0;
  while (depth && look.token.kind != TOK_END) {
    if (depth == 1 && token_is(&look, "case")) {
      lex_next(&look);
      Lexer path = look;
      if (token_is(&look, "null")) {
        found = *nulls = 1;
      } else if (look.token.kind == TOK_NAME && skip_type(&path)) {
        found |= path.token.kind == TOK_NAME || token_is(&path, "(");
      }
      continue;
    }
    depth += token_is(&look, "{") - token_is(&look, "}");
    lex_next(&look);
  }
  return found;
}

/* One label of a pattern switch over the value SELECTOR of type FROM. */
static void pattern_label(Java *j, const char *selector, const char *from) {
  if (take(j, "default")) {
    write_word(j, "default:");
    return;
  }
  if (take(j, "null")) {
    write_word(j, format(j, "case %s === null:", selector));
    return;
  }
  Lexer path = j->l;
  Name *selected = class_of(j, from);
  if (j->l.token.kind != TOK_NAME || !skip_type(&path) ||
      (path.token.kind != TOK_NAME && !token_is(&path, "("))) {
    write_word(j, format(j, "case %s ===", selector));
    const Name *constant =
        selected && selected->is_enum && j->l.token.kind == TOK_NAME && !after(j, ".")
            ? find_member(j, selected->name, j->l.token.text, 0)
            : NULL;
    if (constant) {
      next(j);
      write_word(j, format(j, "%s.%s", static_name(j, selected), constant->name));
    } else {
      size_t start = j->length;
      const char *kind = operation(j, 3);
      if (!any_kind(j, from)) {
        convert(j, start, from, kind);
      }
    }
    write_word(j, ":");
    return;
  }
  /* The type of the selector is not one that leaves out the test for null. */
  const char *test = pattern_part(j, selector, "");
  write_word(j, format(j, "case ((): boolean => { %s return", test));
  if (take(j, "when")) {
    expression(j, "boolean");
  } else {
    write_word(j, "true");
  }
  write_word(j, "; })():");
}

/* Patterns select the first matching rule. The selector is evaluated once. */
static int pattern_switch(Java *j, int as_expression) {
  Lexer look = j->l;
  if (!token_take(&look, "(")) {
    return 0;
  }
  int depth = 1, nulls;
  while (depth && look.token.kind != TOK_END) {
    if (token_is(&look, "(")) {
      depth++;
    }
    if (token_is(&look, ")")) {
      depth--;
    }
    lex_next(&look);
  }
  if (!token_take(&look, "{") || !has_patterns(look, &nulls)) {
    return 0;
  }
  Name *scope = j->locals;
  const char *selector = format(j, "$selected%u", ++j->serial);
  write_word(j, format(j, "{ const %s: any = ", selector));
  expect(j, "(");
  const char *from = operation(j, 2);
  expect(j, ")");
  expect(j, "{");
  write_word(
      j, nulls ? "; switch(true) {"
               : format(j,
                        "; if (%s == null) throw new Error('NullPointerException'); "
                        "switch(true) {",
                        selector));
  int has_default = 0;
  while (!take(j, "}")) {
    if (!token_is(&j->l, "default")) {
      expect(j, "case");
    }
    do {
      has_default |= token_is(&j->l, "default");
      pattern_label(j, selector, from);
    } while (take(j, ","));
    write_word(j, "{");
    if (take(j, ":")) {
      while (!token_is(&j->l, "case") && !token_is(&j->l, "default") &&
             !token_is(&j->l, "}")) {
        statement(j);
      }
      write_word(j, "}");
      j->locals = scope;
      continue;
    }
    expect(j, "->");
    if (!as_expression) {
      statement(j);
      write_word(j, "break;");
    } else if (token_is(&j->l, "{")) {
      j->in_switch++;
      block(j);
      j->in_switch--;
    } else if (token_is(&j->l, "throw")) {
      statement(j);
    } else {
      write_word(j, "return");
      expression(j, NULL);
      expect(j, ";");
      write_word(j, ";");
    }
    write_word(j, "}");
    j->locals = scope;
  }
  if (!has_default) {
    /* The compiler of Java has seen that the patterns cover every value. */
    write_word(j, "default: throw new Error('MatchException');");
  }
  write_word(j, "} }");
  return 1;
}
