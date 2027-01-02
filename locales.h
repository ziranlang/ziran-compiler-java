/* Locale fields and factories share descriptor types and canonical constants. */

static const char *locale_type(const char *owner) {
  if (!strcmp(owner, "java.util.Locale")) {
    return "$jdkLocale";
  }
  if (!strcmp(owner, "java.util.Currency")) {
    return "$Currency";
  }
  if (!strcmp(owner, "java.util.Locale.Builder")) {
    return "$LocaleBuilder";
  }
  if (!strcmp(owner, "java.util.Locale.LanguageRange")) {
    return "$LanguageRange";
  }
  return NULL;
}

static const char *locale_call(Java *j) {
  if (j->l.token.kind != TOK_NAME || (strcmp(j->l.token.text, "java") &&
                                      !lookup(j->declared_types, j->l.token.text))) {
    return NULL;
  }
  Lexer look;
  const char *owner = "java.util.Locale";
  const char *name = sdk_call(j, owner, &look);
  if (!name) {
    owner = "java.util.Currency";
    name = sdk_call(j, owner, &look);
    if (!name || strcmp(name, "getInstance")) {
      return NULL;
    }
  } else if (strcmp(name, "of") && strcmp(name, "forLanguageTag") &&
             strcmp(name, "getISOCountries") && strcmp(name, "getISOLanguages") &&
             strcmp(name, "getDefault") && strcmp(name, "setDefault")) {
    return NULL;
  }
  while (j->l.token.start < look.token.start) {
    next(j);
  }
  j->locales = 1;
  write_word(j, format(j, "$locales.%s", name));
  arguments(j);
  return owner;
}
