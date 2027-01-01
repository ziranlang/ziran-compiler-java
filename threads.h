/* Cooperative Java threads are resumable ZX generator frames. A blocked
 * thread keeps its stack of reentrant entries, but releases every hold on
 * the wait target until it is runnable and can reacquire that monitor. */
static const char thread_support[] =
    "let $unnamed = 0; "
    "class $JavaThread { "
    "  task: any; "
    "  started = false; "
    "  alive = false; "
    "  active = false; "
    "  daemon = false; "
    "  interrupted = false; "
    "  waiting: any = null; "
    "  reacquire: any = null; "
    "  interruptedWait = false; "
    "  wake = 0; " /* When a sleeping thread goes on, in milliseconds. */
    "  locks: unknown[] = []; "
    "  name: string; "
    "  constructor(task: any, name: string = 'Thread-' + $unnamed++) { "
    "    this.task = task; "
    "    this.name = name; "
    "    if (task != null) this.daemon = $current.daemon; "
    "  } "
    "  start() { "
    "    if (this.started) throw new Error('IllegalThreadStateException'); "
    "    this.started = true; "
    "    this.alive = true; "
    "    $threads.push(this); "
    "    $frames(); "
    "  } "
    "  join() { "
    "    while (this.alive) $schedule(); "
    "  } "
    "  getName(): string { return this.name; } "
    "  setName(name: string) { this.name = name; } "
    "  isAlive(): boolean { return this.alive; } "
    "  isDaemon(): boolean { return this.daemon; } "
    "  setDaemon(value: boolean) { "
    "    if (this.alive) throw new Error('IllegalThreadStateException'); "
    "    this.daemon = value; "
    "  } "
    "  isInterrupted(): boolean { return this.interrupted; } "
    "  interrupt() { "
    "    this.interrupted = true; "
    "    if (this.waiting != null) { "
    "      this.waiting = null; "
    "      this.interruptedWait = true; "
    "    } "
    "  } "
    "} "
    "const $threads: $JavaThread[] = []; "
    "const $primary = new $JavaThread(null, 'main'); "
    "$primary.started = true; "
    "$primary.alive = true; "
    "let $current = $primary; "
    "function $interrupted(): boolean { "
    "  const previous = $current.interrupted; "
    "  $current.interrupted = false; "
    "  return previous; "
    "} "
    "function $checkInterrupt() { "
    "  if ($interrupted()) throw new Error('InterruptedException'); "
    "} "
    "function $wakeTime(ms: number, nanos: number): number { "
    "  if (ms < 0 || nanos < 0) "
    "throw new Error('IllegalArgumentException: timeout value is negative'); "
    "  $checkInterrupt(); return Date.now() + ms + nanos / 1000000; "
    "} "
    "function* $sleeping(ms: number, nanos: number = 0) { "
    "  $current.wake = $wakeTime(ms, nanos); yield; $checkInterrupt(); "
    "} "
    "function $sleep(ms: number, nanos: number = 0) { "
    "  const end = $wakeTime(ms, nanos); "
    "  do $schedule(false, end); while (Date.now() < end && !$current.interrupted); "
    "  $checkInterrupt(); "
    "} "
    "function $owns(thread: $JavaThread, value: unknown): boolean { "
    "  if (thread.reacquire === value) return false; "
    "  for (let i = 0; i < thread.locks.length; i++) { "
    "    if (thread.locks[i] === value) return true; "
    "  } "
    "  return false; "
    "} "
    "function $holdsLock(value: unknown): boolean { "
    "  if (value == null) throw new Error('NullPointerException'); "
    "  return $owns($current, value); "
    "} "
    "function $blocked(value: unknown): boolean { "
    "  if ($primary !== $current && $owns($primary, value)) return true; "
    "  for (const t of $threads) if (t !== $current && $owns(t, value)) return true; "
    "  return false; "
    "} "
    "function $exit() { $current.locks.pop(); } "
    "function $enter(value: unknown) { "
    "  if (value == null) throw new Error('NullPointerException'); "
    "  while ($blocked(value)) $schedule(); "
    "  $current.locks.push(value); "
    "} "
    "function $notify(value: unknown, all: boolean) { "
    "  if (!$holdsLock(value)) throw new Error('IllegalMonitorStateException'); "
    "  if ($primary.waiting === value) { "
    "    $primary.waiting = null; "
    "    if (!all) return; "
    "  } "
    "  for (const t of $threads) { "
    "    if (t.waiting === value) { "
    "      t.waiting = null; "
    "      if (!all) return; "
    "    } "
    "  } "
    "} "
    "function $suspend(value: unknown) { "
    "  if (!$holdsLock(value)) throw new Error('IllegalMonitorStateException'); "
    "  $checkInterrupt(); "
    "  $current.waiting = value; "
    "  $current.reacquire = value; "
    "} "
    "function $resume() { "
    "  while ($current.waiting != null || $blocked($current.reacquire)) $schedule(); "
    "  $current.reacquire = null; "
    "  if ($current.interruptedWait) { "
    "    $current.interruptedWait = false; "
    "    $checkInterrupt(); "
    "  } "
    "} "
    /* A round of all threads. Nothing to do until UNTIL, or until the next sleeper goes
     * on, lets the processor rest. */
    "function $schedule(required: boolean = true, until: number = 0) { "
    "  const caller = $current; "
    "  let progress = false; "
    "  for (let i = 0; i < $threads.length; i++) { "
    "    const t = $threads[i]; "
    "    if (!t.alive || t.active || t.waiting != null) continue; "
    "    if (t.wake > 0) { "
    "      if (Date.now() < t.wake && !t.interrupted) { "
    "        if (until === 0 || t.wake < until) until = t.wake; continue; } "
    "      t.wake = 0; } "
    "    $current = t; "
    "    if (t.reacquire != null && $blocked(t.reacquire)) { $current = caller; "
    "continue; } "
    "    t.active = true; "
    "    try { "
    "      t.alive = !t.task.next().done; "
    "      progress = true; "
    "    } finally { t.active = false; $current = caller; } "
    "  } "
    "  if (!progress && until > 0) $pause(until - Date.now()); "
    "  else if (required && !progress) throw new Error('No runnable Java thread'); "
    "} "
    "function* $running(task: any) { task.run(); } "
    "function $finishThreads() { "
    "  $primary.alive = false; "
    "  for (const t of $threads) if (!t.daemon) t.join(); "
    "} ";

/* A program without frames runs its threads where it waits and at its end. */
static const char frameless_threads[] = "function $frames() {} ";

/* The threads of a game go on once in each frame, before it draws. */
static const char frame_threads[] =
    "let $posted = false, $posting = false; "
    "function $frames() { "
    "  const app: any = $Gdx.app; "
    "  if ($posted || app == null) return; "
    "  $posted = $posting = true; app.postRunnable($frame); $posting = false; "
    "} "
    "function $frame() { "
    "  $posted = false; "
    "  if ($posting) return; " /* This application does not wait for a frame. */
    "  $schedule(false); "
    "  for (const t of $threads) if (t.alive) { $frames(); return; } "
    "} ";

static void write_thread_support(Java *j) {
  Name *game = lookup(j->libraries->classes, "com.badlogic.gdx.Gdx");
  int frames = game && game->type && binds_library(j);
  wrap(j, 0, frames ? frame_threads : frameless_threads, "");
  wrap(j, 0, thread_support, "");
  if (frames) {
    wrap(j, 0, format(j, "import { Gdx as $Gdx } from \"%s\"; ", game->type), "");
  }
}

/* ---- Creation ---- */

static int name_part(char c) {
  return (c >= '0' && c <= '9') || (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') ||
         c == '_' || c == '$';
}

/* Whether the generated text uses the instance around it. */
static int uses_instance(const char *text, size_t length) {
  char quote = 0;
  for (size_t i = 0; i < length; i++) {
    char c = text[i];
    if (quote) {
      if (c == '\\') {
        i++;
      } else if (c == quote) {
        quote = 0;
      }
    } else if (c == '\'' || c == '"' || c == '`') {
      quote = c;
    } else if (c == 't' && length - i > 4 && !strncmp(text + i, "this", 4) &&
               !name_part(text[i + 4]) && (!i || !name_part(text[i - 1]))) {
      return 1;
    }
  }
  return 0;
}

/* The body of a task as a generator, so that the thread can pause in it. A generator
 * has an instance of its own, unlike the arrow function that it stands for. */
static void thread_task(Java *j) {
  size_t start = j->length;
  int worker = j->worker;
  j->worker = 1;
  if (token_is(&j->l, "{")) {
    block(j);
  } else {
    write_word(j, "{");
    expression(j, NULL);
    write_word(j, "; }");
  }
  j->worker = worker;
  if (uses_instance(j->buffer + start, j->length - start)) {
    Name *around = j->descriptor;
    int unnamed = !j->in_instance ||
                  (around->simple && !strncmp(around->simple, "$anonymous", 10));
    wrap(j, start,
         format(j, "(function* (this: %s) ",
                unnamed ? "any" : mapped_type(j, around->name)),
         ").call(this)");
  } else {
    wrap(j, start, "(function* () ", ")()");
  }
}

/* new Runnable() { public void run() {...} }, a class with this one method. */
static int runnable_body(Java *j) {
  static const char *const words[] = {"new", "Runnable", "(", ")", "{"};
  if (!token_is(&j->l, "new") || lookup(j->declared_types, "Runnable")) {
    return 0;
  }
  Lexer look = j->l;
  for (size_t i = 0; i < sizeof words / sizeof *words; i++) {
    if (!token_take(&look, words[i])) {
      return 0;
    }
  }
  if (token_take(&look, "@") && !token_take(&look, "Override")) {
    return 0;
  }
  if (!token_take(&look, "public") || !token_take(&look, "void") ||
      !token_take(&look, "run") || !token_take(&look, "(") || !token_take(&look, ")") ||
      !token_is(&look, "{")) {
    return 0;
  }
  size_t body = look.token.start;
  for (int depth = 0; look.token.kind != TOK_END; lex_next(&look)) {
    depth += token_is(&look, "{") - token_is(&look, "}");
    if (!depth) {
      lex_next(&look);
      break;
    }
  }
  if (!token_is(&look, "}")) {
    return 0;
  }
  while (j->l.token.start < body) {
    next(j);
  }
  return 1;
}

/* new Thread(task, name), after the opening parenthesis. */
static void new_thread(Java *j) {
  j->threads = 1;
  write_word(j, "new $JavaThread(");
  if (token_is(&j->l, "(") && after(j, ")")) {
    Lexer look = j->l;
    lex_next(&look);
    lex_next(&look);
    if (token_is(&look, "->")) {
      next(j);
      next(j);
      next(j);
      thread_task(j);
      goto named;
    }
  }
  if (runnable_body(j)) {
    thread_task(j);
    expect(j, "}");
  } else {
    write_word(j, "$running(");
    expression(j, "java.lang.Runnable");
    write_word(j, ")");
  }
named:
  if (take(j, ",")) {
    write_word(j, ",");
    expression(j, "String");
  }
  expect(j, ")");
  write_word(j, ")");
}
