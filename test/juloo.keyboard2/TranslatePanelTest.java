package juloo.keyboard2;

import android.text.InputType;
import android.view.inputmethod.EditorInfo;
import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class TranslatePanelTest
{
  @Test public void allowsPlainText()
  {
    assertTrue(TranslatePanel.allowed("id.example.chat", InputType.TYPE_CLASS_TEXT, 0));
  }

  @Test public void blocksTerminalAndPrivateEditors()
  {
    int text = InputType.TYPE_CLASS_TEXT;
    assertFalse(TranslatePanel.allowed("com.termux", text, 0));
    assertFalse(TranslatePanel.allowed("com.termux.debug", text, 0));
    assertFalse(TranslatePanel.allowed(null, text, 0));
    assertFalse(TranslatePanel.allowed("id.example.chat", text,
        EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING));
    for (int variation : new int[] {InputType.TYPE_TEXT_VARIATION_PASSWORD,
        InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD, InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD})
      assertFalse(TranslatePanel.allowed("id.example.chat", text | variation, 0));
    assertFalse(TranslatePanel.allowed("id.example.chat", InputType.TYPE_CLASS_NUMBER |
        InputType.TYPE_NUMBER_VARIATION_PASSWORD, 0));
    assertFalse(TranslatePanel.allowed("id.example.chat", InputType.TYPE_NULL, 0));
  }
}
