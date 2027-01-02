static const char *character_call(Java *j, const char *op, Lexer look) {
  static const char *const names[] = {"isAlphabetic",
                                      "isDefined",
                                      "isDigit",
                                      "isIdentifierIgnorable",
                                      "isIdeographic",
                                      "isJavaIdentifierPart",
                                      "isJavaIdentifierStart",
                                      "isLetter",
                                      "isLetterOrDigit",
                                      "isLowerCase",
                                      "isMirrored",
                                      "isTitleCase",
                                      "isUnicodeIdentifierPart",
                                      "isUnicodeIdentifierStart",
                                      "isUpperCase",
                                      "isEmoji",
                                      "isEmojiComponent",
                                      "isEmojiModifier",
                                      "isEmojiModifierBase",
                                      "isEmojiPresentation",
                                      "isExtendedPictographic",
                                      "getType",
                                      "getDirectionality",
                                      "getNumericValue",
                                      "digit",
                                      "toLowerCase",
                                      "toUpperCase",
                                      "toTitleCase",
                                      NULL};
  if (!strcmp(op, "isJavaLetter")) {
    op = "isJavaIdentifierStart";
  }
  if (!strcmp(op, "isJavaLetterOrDigit")) {
    op = "isJavaIdentifierPart";
  }
  int code = 0;
  while (names[code] && strcmp(names[code], op)) {
    code++;
  }
  if (!names[code]) {
    return NULL;
  }
  while (j->l.token.start < look.token.start) {
    next(j);
  }
  expect(j, "(");
  write_word(j, format(j, "$javaCharacter(%d,", code));
  size_t at = j->length;
  const char *type = operation(j, 2);
  if (holds_box(j, type)) {
    type = unbox(j, at, type);
  }
  if (!strcmp(op, "digit")) {
    expect(j, ",");
    write_word(j, ",");
    expression(j, "int");
  }
  expect(j, ")");
  write_word(j, ")");
  if (!strncmp(op, "is", 2)) {
    return "boolean";
  }
  if (!strncmp(op, "to", 2) && !strcmp(type, "char")) {
    return "char";
  }
  return !strcmp(op, "getDirectionality") ? "byte" : "int";
}
