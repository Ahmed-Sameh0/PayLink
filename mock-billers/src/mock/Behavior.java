package mock;

/**
 * Mutable failure-injection settings of one mock biller.
 *
 * <p>Change them at runtime with {@code POST /admin/behavior?mode=REFUSE&delayMs=0}
 * and go back to normal with {@code POST /admin/reset}.
 */
final class Behavior {

  /** What the mock does when it receives a request. */
  enum Mode {
    /** Behave like a healthy biller. */
    NORMAL,
    /** Biller receives the payment but refuses it (hard case 3). */
    REFUSE,
    /** Biller answers HTTP 500 and does not record the payment. */
    ERROR,
    /** Biller records the payment but answers after delayMs (hard case 2). */
    SLOW,
    /** TopUpNet only: send every callback twice (hard case 6). */
    DUPLICATE_CALLBACK,
    /** TopUpNet only: final result is FAILED. */
    CALLBACK_FAILED,
    /** TopUpNet only: never call back. */
    NO_CALLBACK
  }

  private volatile Mode mode = Mode.NORMAL;
  private volatile long delayMs = -1; // -1 means "use the biller default"

  Mode mode() {
    return mode;
  }

  /** Extra delay in ms, or -1 when the default of the biller should be used. */
  long delayMs() {
    return delayMs;
  }

  void set(Mode newMode, long newDelayMs) {
    this.mode = newMode;
    this.delayMs = newDelayMs;
  }

  void reset() {
    set(Mode.NORMAL, -1);
  }
}
