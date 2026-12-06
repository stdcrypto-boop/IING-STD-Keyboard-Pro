package juloo.keyboard2;

import org.junit.Test;
import static org.junit.Assert.*;

public final class ProWordsTest {
  @Test public void terminalMatchesOnlyTermuxFamily() {
    assertTrue(ProWords.terminal("com.termux"));
    assertTrue(ProWords.terminal("com.termux.debug"));
    assertFalse(ProWords.terminal("com.termuxfake"));
    assertFalse(ProWords.terminal(null));
  }

  @Test public void predictionsAndCorrectionsRespectLimitsAndCase() {
    assertEquals("sekarang", ProWords.correction("sekrang"));
    assertEquals("Terima kasih", ProWords.correction("Terimakasih"));
    assertNull(ProWords.correction("sudah"));
    assertTrue(ProWords.suggest("sem", 3).contains("semoga"));
    assertEquals(1, ProWords.suggest("se", 1).size());
    assertTrue(ProWords.suggest("s", 3).isEmpty());
  }
}
