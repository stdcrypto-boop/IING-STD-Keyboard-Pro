package juloo.keyboard2;

import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.*;

public final class ExtraGestureVisibilityTest {
  @Test public void removingExtraGestureKeepsMainKeyAndGeometry() {
    KeyValue alt = KeyValue.getKeyByName("alt");
    KeyValue dot = KeyValue.getKeyByName(".");
    KeyValue[] values = new KeyValue[9];
    values[0] = alt;
    values[1] = alt;
    values[2] = dot;
    KeyboardData.Key key = new KeyboardData.Key(values, alt, 0, 2f, .5f, null,
        KeyboardData.Key.Role.Action);
    KeyboardData.Key filtered = key.withoutDisabledGestures(Collections.singleton(alt));
    assertSame(alt, filtered.keys[0]);
    assertNull(filtered.keys[1]);
    assertSame(dot, filtered.keys[2]);
    assertNull(filtered.anticircle);
    assertEquals(2f, filtered.width, 0f);
    assertEquals(.5f, filtered.shift, 0f);
    assertSame(alt, key.keys[1]);
    assertSame(key, key.withoutDisabledGestures(Collections.emptySet()));
  }
}
