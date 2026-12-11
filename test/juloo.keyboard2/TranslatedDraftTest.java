package juloo.keyboard2;

import android.view.inputmethod.InputConnection;
import java.lang.reflect.Proxy;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

public final class TranslatedDraftTest
{
  @Test public void replacesOnlyItsOwnTextEvenIfEditorDropsComposingSpans()
  {
    Editor editor = new Editor();
    TranslatedDraft draft = new TranslatedDraft(editor.cursor);
    assertEquals(TranslatedDraft.Result.APPLIED, draft.replace(editor.connection, "Hello"));
    assertEquals(TranslatedDraft.Result.APPLIED, draft.replace(editor.connection, "Hello world"));
    assertEquals("before Hello world after", editor.text.toString());
    assertEquals(TranslatedDraft.Result.APPLIED, draft.replace(editor.connection, ""));
    assertEquals("before  after", editor.text.toString());
  }

  @Test public void leavesChangedChatTextAlone()
  {
    Editor editor = new Editor();
    TranslatedDraft draft = new TranslatedDraft(editor.cursor);
    draft.replace(editor.connection, "Hello");
    editor.text.setCharAt(editor.cursor - 1, '!');
    assertEquals(TranslatedDraft.Result.MOVED, draft.replace(editor.connection, "Hello world"));
    assertEquals("before Hell! after", editor.text.toString());
  }

  @Test public void doesNotAppendIfEditorRejectsRange()
  {
    Editor editor = new Editor();
    TranslatedDraft draft = new TranslatedDraft(editor.cursor);
    draft.replace(editor.connection, "Hi");
    editor.allowRange = false;
    assertEquals(TranslatedDraft.Result.REJECTED, draft.replace(editor.connection, "Hello"));
    assertEquals("before Hi after", editor.text.toString());
  }

  private static final class Editor
  {
    final StringBuilder text = new StringBuilder("before  after");
    int cursor = "before ".length();
    int composingStart = -1;
    int composingEnd = -1;
    boolean allowRange = true;
    final InputConnection connection = (InputConnection)Proxy.newProxyInstance(
        InputConnection.class.getClassLoader(), new Class<?>[] {InputConnection.class},
        (proxy, method, args) -> {
          switch (method.getName())
          {
            case "getSelectedText": return null;
            case "getTextBeforeCursor":
              return text.substring(Math.max(0, cursor - (Integer)args[0]), cursor);
            case "setComposingRegion":
              if (!allowRange)
                return false;
              composingStart = (Integer)args[0];
              composingEnd = (Integer)args[1];
              return true;
            case "setComposingText":
              int start = composingStart < 0 ? cursor : composingStart;
              text.replace(start, composingEnd < 0 ? cursor : composingEnd, args[0].toString());
              cursor = start + args[0].toString().length();
              composingStart = composingEnd = -1;
              return true;
            case "beginBatchEdit": case "endBatchEdit": return true;
            default: throw new AssertionError(method.getName());
          }
        });
  }
}
