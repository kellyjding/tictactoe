import java.util.*;

/** Tiny test harness: no libraries. Run with ../run_tests.sh */
public class TestRunner {
  static int passed = 0, failed = 0;
  static String current = "";

  static void check(boolean cond, String msg) {
    if (cond) {
      passed++;
    } else {
      failed++;
      System.out.println("    FAIL: " + msg);
    }
  }

  static void eq(Object expected, Object actual, String msg) {
    check(Objects.equals(expected, actual), msg + " (expected " + expected + ", got " + actual + ")");
  }

  static void test(String name, Runnable body) {
    current = name;
    int before = failed;
    try {
      body.run();
    } catch (Throwable t) {
      failed++;
      System.out.println("    ERROR: " + t);
      for (StackTraceElement e : t.getStackTrace()) {
        if (e.getClassName().startsWith("java.")) break;
        System.out.println("      at " + e);
      }
    }
    System.out.println((failed == before ? "  ok    " : "  FAIL  ") + name);
  }

  public static void main(String[] args) {
    System.out.println("Game");
    GameTests.run();
    System.out.println("Bot");
    BotTests.run();
    System.out.println("Parser");
    ParserTests.run();
    System.out.println("Board");
    BoardTests.run();
    System.out.println();
    System.out.println(failed == 0
        ? "ALL PASSED (" + passed + " checks)"
        : failed + " FAILED, " + passed + " passed");
    System.exit(failed == 0 ? 0 : 1);
  }
}
