/* ---- Branches of one value ----
 * The branches of x ? y : z and the arms of a switch expression have one type. */

typedef struct Arm {
  size_t start, end;
  const char *kind;
  struct Arm *next;
} Arm;

/* The arms of the switch expression that is being read, and the type they get. */
typedef struct Arms {
  const char *target;
  Arm *last;
} Arms;

static void move_arms(Java *j, size_t from, size_t added) {
  for (Arm *arm = j->arms ? j->arms->last : NULL; arm; arm = arm->next) {
    arm->start += arm->start >= from ? added : 0;
    arm->end += arm->end > from ? added : 0;
  }
}

/* A byte, short or char keeps its type beside constants that fit into it, and a byte
 * beside a short is a short. Returns nothing for other ARMS. */
static const char *narrow_kind(Java *j, const Arm *arms) {
  const char *found = NULL;
  for (const Arm *arm = arms; arm; arm = arm->next) {
    const char *kind = arm->kind;
    if (!strcmp(kind, "byte") || !strcmp(kind, "short") || !strcmp(kind, "char")) {
      if (found && strcmp(found, kind)) {
        found = !strcmp(found, "char") || !strcmp(kind, "char") ? "int" : "short";
      }
      found = found ? found : kind;
    } else if (strcmp(kind, "int")) {
      return NULL;
    }
  }
  long most = !found                    ? 0
              : !strcmp(found, "byte")  ? 127
              : !strcmp(found, "short") ? 32767
              : !strcmp(found, "char")  ? 65535
                                        : 2147483647L;
  for (const Arm *arm = arms; found && arm; arm = arm->next) {
    const char *text = trimmed(j, arm->start, arm->end);
    int minus = *text == '-' && strcmp(found, "char");
    size_t digits = strspn(text + minus, "0123456789");
    if (!strcmp(arm->kind, "int") &&
        (!digits || text[minus + digits] || strtol(text + minus, NULL, 10) > most)) {
      return "int";
    }
  }
  return found;
}

/* The type of all these ARMS: a promoted number, a box or any object. */
static const char *common_kind(Java *j, const Arm *arms) {
  const char *kind = NULL;
  int nulls = 0, same = 1, numbers = 1, known = 1, held = 0;
  for (const Arm *arm = arms; arm; arm = arm->next) {
    if (!strcmp(arm->kind, "null")) {
      nulls = 1;
      continue;
    }
    const char *object = box_object(j, arm->kind);
    const char *plain = unboxed_kind(j, object ? object : arm->kind);
    plain = plain ? plain : arm->kind;
    known &= *arm->kind != 0;
    held |= holds_number(j, arm->kind) || object;
    numbers &= numeric_rank(plain) != 0;
    if (!kind) {
      kind = arm->kind;
    } else if (strcmp(kind, arm->kind)) {
      same = 0;
    }
  }
  if (!kind || !known) {
    return "";
  }
  if (same) {
    return nulls ? boxed(kind) : kind;
  }
  const char *most = NULL;
  int booleans = 1;
  for (const Arm *arm = arms; arm; arm = arm->next) {
    const char *object = box_object(j, arm->kind);
    const char *plain = unboxed_kind(j, object ? object : arm->kind);
    plain = plain ? plain : arm->kind;
    booleans &= !strcmp(plain, "boolean") || !strcmp(plain, "null");
    if (numbers && strcmp(plain, "null")) {
      most = !most || !strcmp(most, plain)                       ? plain
             : numeric_rank(most) < 4 && numeric_rank(plain) < 4 ? "int"
             : numeric_rank(most) < numeric_rank(plain)          ? plain
                                                                 : most;
    }
  }
  most = booleans ? "boolean" : most;
  return most ? nulls ? boxed(most) : most : held ? "Object" : "";
}

/* Gives each of ARMS their common type, which it returns. */
static const char *settle_arms(Java *j, Arm *arms) {
  const char *kind = narrow_kind(j, arms);
  kind = kind ? kind : common_kind(j, arms);
  for (Arm *arm = arms; arm && *kind; arm = arm->next) {
    int boxes = holds_box(j, arm->kind) || holds_box(j, kind) || any_kind(j, kind);
    if (!strcmp(arm->kind, kind) || !strcmp(arm->kind, "null") ||
        (!boxes && !(big_longs(j) && !strcmp(arm->kind, "long")))) {
      continue;
    }
    /* Convert a copy at the end of the output, then put it into its place. */
    size_t end = j->length, size = arm->end - arm->start;
    const char *text = piece(j, j->buffer + arm->start, size);
    wrap(j, end, text, "");
    convert(j, end, kind, arm->kind);
    size_t made = j->length - end;
    text = piece(j, j->buffer + end, made);
    j->length = end;
    if (made > size) {
      wrap(j, arm->start, piece(j, text, made - size), "");
      memcpy(j->buffer + arm->start, text, made);
      for (Arm *i = arms; i; i = i->next) {
        i->start += i->start > arm->start ? made - size : 0;
        i->end += i->end > arm->start ? made - size : 0;
      }
    }
  }
  return kind;
}

/* The value behind yield or behind the arrow of a case. */
static void yield_arm(Java *j) {
  write_word(j, "return");
  Arms *arms = j->arms;
  size_t start = j->length;
  if (arms->target) {
    if (!null_branch(j)) {
      expression(j, arms->target);
    }
    return;
  }
  const char *kind = null_branch(j) ? "null" : operation(j, 2);
  Arm *arm = source_alloc(j->l.source->arena, sizeof *arm);
  *arm = (Arm){start, j->length, kind, arms->last};
  arms->last = arm;
}

/* What follows the arrow of a case in a switch expression. */
static void switch_arm(Java *j) {
  if (token_is(&j->l, "{")) {
    j->in_switch++;
    block(j);
    j->in_switch--;
  } else if (token_is(&j->l, "throw")) {
    statement(j);
  } else {
    yield_arm(j);
    expect(j, ";");
    write_word(j, ";");
  }
}

/* A switch expression from the token at START on. Returns the type of its value. */
static const char *switch_value(Java *j, size_t start) {
  Arms *around = j->arms, arms = {NULL, NULL};
  const char *target = j->whole == start + 1 ? j->expected : NULL;
  arms.target = target && *target && strcmp(target, "var") ? target : NULL;
  j->arms = &arms;
  switch_body(j, 1);
  j->arms = around;
  return arms.target ? arms.target : settle_arms(j, arms.last);
}
