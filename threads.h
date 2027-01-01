/* ---- Threads ----
 * java.lang.Thread and the scheduler, Turn, come as Java source in library/. What the
 * language itself has of threads asks Turn: synchronized, wait and notify, the end of
 * main and the locks and futures of this frontend. */

static const char waiting_support[] =
    "function $until(ready: () => boolean, stops: boolean): void { "
    "  const turn = $Turn.now(); "
    "  $Turn.await({ is: () => ready() || (stops && turn.interrupted) }, 0); "
    "  if (stops) $Turn.checkInterrupted(null as any); "
    "} ";

/* Whether some file of the program names Thread or the scheduler. */
static int program_threads(Java *j) {
  const char *file = library_path(j, "java/lang/Turn");
  return file && known_file(j, file);
}

/* Whether the source from START to the last token names NAME. */
static int body_names(Java *j, size_t start, const char *name) {
  const char *text = j->original->text, *end = text + j->l.token.start;
  size_t length = strlen(name);
  for (const char *at = text + start; (at = strstr(at, name)) && at < end; at++) {
    if (!name_character(at[-1]) && !name_character(at[length])) {
      return 1;
    }
  }
  return 0;
}

/* Whether the program can have something that still runs at its end. */
static int program_ending(Java *j) {
  const char *file = library_path(j, "java/lang/Ending");
  return file && known_file(j, file);
}

/* The start of a call that ends the program with a status. */
static const char *exit_call(Java *j) {
  if (program_ending(j)) {
    j->ending = 1;
    return "$Ending.leave(";
  }
  return format(j, "%s(", native_call(j, "exit"));
}

/* The class Gdx, if this source uses libGDX. */
static const Name *game_class(Java *j) {
  const Name *game = lookup(j->libraries->classes, "com.badlogic.gdx.Gdx");
  return game && game->type && binds_library(j) ? game : NULL;
}

/* What runs main of the class OWNER, then the threads that it has started, and at last
 * what waits for the end, in a game after its last frame. */
static const char *run_main(Java *j, const char *owner) {
  const char *arguments =
      j->reads_arguments ? format(j, "%s()", native_call(j, "arguments")) : "[]";
  const char *ending = "";
  if (program_ending(j)) {
    j->ending = 1;
    ending = game_class(j)
                 ? "{ const app: any = $Gdx.app; if (app == null) $Ending.run(); else "
                   "app.addLifecycleListener({ pause() {}, resume() {}, dispose() { "
                   "$Ending.run(); } }); } "
                 : "$Ending.run(); ";
  }
  if (!program_threads(j)) {
    return format(j, *ending ? "try { %s.main(%s); } finally { %s}" : "%s.main(%s);",
                  owner, arguments, ending);
  }
  j->threads = 1;
  return format(
      j,
      "let error: any = null, taken = false; "
      "try { %s.main(%s); } catch (e) { error = e; taken = $Turn.handles(e); } "
      "$Turn.finish(); if (taken) %s1); %sif (error !== null) throw error;",
      owner, arguments, exit_call(j), ending);
}

/* The start of a call that enters, leaves or wakes a monitor. */
static const char *monitor_call(Java *j, const char *name) {
  if (program_threads(j)) {
    j->threads = 1;
    return format(j, "$Turn.%s(", name);
  }
  j->monitors = 1;
  return format(j, "$%s(", !strcmp(name, "wake") ? "notify" : name);
}

/* The threads of a game go on once in each frame, before it draws. */
static const char frame_support[] =
    "$Turn.follow({ next: (work: any) => { const app: any = $Gdx.app; "
    "if (app == null) return false; "
    "app.postRunnable({ run: () => work.go() }); return true; } }); "
    "($Gdx as any).$uncaught = (error: any): boolean => { "
    "if (!$Turn.handles(error)) throw error; %s1); return false; }; ";

/* Imports the scheduler for the helpers that this module uses. */
static void emit_threads(Java *j) {
  const Name *game = game_class(j);
  j->threads |= (j->entry || j->view || game) && program_threads(j);
  if (game && (j->threads || j->ending)) {
    wrap(j, 0, j->threads ? format(j, frame_support, exit_call(j)) : "", "");
    wrap(j, 0, format(j, "import { Gdx as $Gdx } from \"%s\"; ", game->type), "");
  }
  if (j->ending) {
    language_import(j, "java/lang/Ending", "$Ending");
  }
  if (!j->threads) {
    return;
  }
  if (j->futures || j->synchronizers) {
    wrap(j, 0, waiting_support, "");
  }
  language_import(j, "java/lang/Turn", "$Turn");
}
