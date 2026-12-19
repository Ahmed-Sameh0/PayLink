package mock;

import java.io.IOException;

/**
 * Starts the three mock billers in one process (ports match docker-compose.yml).
 *
 * <p>Environment variables (all optional): ELECTROCO_PORT=9001, AQUACO_PORT=9002,
 * TOPUPNET_PORT=9003, AQUACO_MIN_DELAY_MS=2000, AQUACO_MAX_DELAY_MS=4000,
 * TOPUPNET_CALLBACK_DELAY_MS=3000.
 */
public final class MockBillers {

  private MockBillers() {}

  static long env(String name, long fallback) {
    String value = System.getenv(name);
    return value == null || value.isBlank() ? fallback : Long.parseLong(value);
  }

  public static void main(String[] args) throws IOException {
    int electro = (int) env("ELECTROCO_PORT", 9001);
    int aqua = (int) env("AQUACO_PORT", 9002);
    int topup = (int) env("TOPUPNET_PORT", 9003);

    new ElectroCoMock().start(electro);
    new AquaCoMock(env("AQUACO_MIN_DELAY_MS", 2000), env("AQUACO_MAX_DELAY_MS", 4000))
        .start(aqua);
    new TopUpNetMock(
        env("TOPUPNET_CALLBACK_DELAY_MS", 3000), System.getenv("TOPUPNET_CALLBACK_SECRET"))
        .start(topup);

    System.out.println("Mock billers up: ElectroCo=" + electro + " AquaCo=" + aqua
        + " TopUpNet=" + topup);
  }
}
