package juloo.keyboard2;

import android.view.inputmethod.InputConnection;

/** Owns just the text inserted by the current translation session. */
final class TranslatedDraft
{
  enum Result { APPLIED, MOVED, REJECTED }

  private final int start;
  private String text = "";

  TranslatedDraft(int start) { this.start = start; }

  int end() { return start + text.length(); }
  boolean hasText() { return !text.isEmpty(); }

  Result replace(InputConnection editor, String next)
  {
    if (next.equals(text))
      return Result.APPLIED;
    CharSequence selection = editor.getSelectedText(0);
    CharSequence previous = hasText() ? editor.getTextBeforeCursor(text.length(), 0) : "";
    if ((selection != null && selection.length() > 0) ||
        previous == null || !text.contentEquals(previous))
      return Result.MOVED;

    editor.beginBatchEdit();
    try
    {
      if ((hasText() && !editor.setComposingRegion(start, end())) ||
          !editor.setComposingText(next, 1))
        return Result.REJECTED;
      text = next;
      return Result.APPLIED;
    }
    finally { editor.endBatchEdit(); }
  }
}
