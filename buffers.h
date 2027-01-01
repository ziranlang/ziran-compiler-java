/* The buffers of java.nio are classes of library/. An order of bytes is its name. */
static const char *buffer_call(Java *j) {
  if (j->l.token.kind != TOK_NAME) {
    return NULL;
  }
  Lexer order;
  const char *field = sdk_member(j, "java.nio.ByteOrder", &order);
  if (field && (!strcmp(field, "BIG_ENDIAN") || !strcmp(field, "LITTLE_ENDIAN") ||
                !strcmp(field, "nativeOrder"))) {
    while (j->l.token.start < order.token.start) {
      next(j);
    }
    if (!strcmp(field, "nativeOrder")) {
      expect(j, "(");
      expect(j, ")");
      write_word(j, "$nativeOrder()");
    } else {
      write_word(j, format(j, "'%s'", field));
    }
    j->buffers = 1;
    return "java.nio.ByteOrder";
  }
  return NULL;
}

static const char buffer_support[] =
    "function $nativeOrder():string{const a=new Uint16Array(1);a[0]=1;return new "
    "Uint8Array(a.buffer)[0]===1?'LITTLE_ENDIAN':'BIG_ENDIAN';} ";
