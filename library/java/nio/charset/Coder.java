package java.nio.charset;

/** What a decoder and an encoder have in common. */
class Coder {
  static final int RESET = 0, CODING = 1, ENDED = 2, FLUSHED = 3;
  private static final String[] STATES = {"RESET", "CODING", "CODING_END", "FLUSHED"};
  final Charset charset;
  CodingErrorAction malformed = CodingErrorAction.REPORT, unmappable = CodingErrorAction.REPORT;
  int state = RESET;

  Coder(Charset charset) {
    this.charset = charset;
  }

  static CodingErrorAction given(CodingErrorAction action) {
    if (action == null) throw new IllegalArgumentException("Null action");
    return action;
  }

  void move(boolean legal, int to) {
    if (!legal) throw new IllegalStateException("Current state = " + STATES[state] + ", new state = " + STATES[to]);
    state = to;
  }

  /** What to do about an error that RESULT says. */
  CodingErrorAction action(CoderResult result) {
    return result.isMalformed() ? malformed : unmappable;
  }

  /** The next state for input that can be the last. */
  void code(boolean last) {
    move(state == RESET || state == CODING || (last && state == ENDED), last ? ENDED : CODING);
  }
}
