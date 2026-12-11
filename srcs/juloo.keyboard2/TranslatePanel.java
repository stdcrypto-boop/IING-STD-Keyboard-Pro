package juloo.keyboard2;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;
import android.os.RemoteException;
import android.os.UserManager;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputConnectionWrapper;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

final class TranslatePanel
{
  private static final int MAX_TEXT = 2000;
  private static final int DEBOUNCE_MS = 350;
  private static final int DOWNLOAD = 1;
  private static final int TRANSLATE = 2;
  private static final String[] LANGUAGES = {
    "id", "en", "ar", "zh", "ja", "ko", "th", "vi", "fr", "de", "es"
  };
  private static final String[] LABELS = {
    "Indonesia", "Inggris", "Arab", "Mandarin", "Jepang", "Korea", "Thai",
    "Vietnam", "Prancis", "Jerman", "Spanyol"
  };

  private final Keyboard2 ime;
  private final TextView toolbar;
  private final View panel;
  private final EditText sourceText;
  private final Spinner from;
  private final Spinner to;
  private final TextView status;
  private final View retry;
  private final SharedPreferences prefs;
  private final Handler handler = new Handler(Looper.getMainLooper());
  private final Runnable translate = this::translateLatest;
  private final Runnable timeout = () -> failed(R.string.iing_translate_timeout);
  private ServiceConnection service;
  private Messenger remote;
  private InputConnection editor;
  private InputConnection sourceConnection;
  private String preparedPair;
  private boolean busy;
  private boolean retryNeeded;
  private int revision;
  private int selectionStart = -1;
  private int selectionEnd = -1;
  private TranslatedDraft draft;

  TranslatePanel(Keyboard2 ime, View root)
  {
    this.ime = ime;
    prefs = ime.getSharedPreferences("translate_languages", Context.MODE_PRIVATE);
    toolbar = root.findViewById(R.id.translate_toolbar);
    panel = root.findViewById(R.id.live_translate_panel);
    sourceText = root.findViewById(R.id.translate_source_text);
    from = root.findViewById(R.id.translate_from);
    to = root.findViewById(R.id.translate_to);
    status = root.findViewById(R.id.translate_status);
    retry = root.findViewById(R.id.translate_retry);
    toolbar.setOnClickListener(view -> open());
    root.findViewById(R.id.translate_close).setOnClickListener(view -> close());
    retry.setOnClickListener(view -> {
      retryNeeded = false;
      schedule(0);
    });
    configurePicker(from, "source", 0);
    configurePicker(to, "target", 1);
    sourceText.setShowSoftInputOnFocus(false);
    sourceText.setFocusable(false);
    sourceText.setFilters(new InputFilter[] {new InputFilter.LengthFilter(MAX_TEXT)});
    sourceText.addTextChangedListener(new TextWatcher()
    {
      public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
      public void onTextChanged(CharSequence s, int start, int before, int count)
      {
        if (!active())
          return;
        revision++;
        if (s.length() == 0)
          render("");
        schedule(DEBOUNCE_MS);
      }
      public void afterTextChanged(Editable text) {}
    });
  }

  static boolean allowed(String packageName, int inputType, int imeOptions)
  {
    if (packageName == null || ProWords.terminal(packageName) ||
        (inputType & InputType.TYPE_MASK_CLASS) != InputType.TYPE_CLASS_TEXT ||
        (imeOptions & EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0)
      return false;
    int variation = inputType & InputType.TYPE_MASK_VARIATION;
    return variation != InputType.TYPE_TEXT_VARIATION_PASSWORD &&
        variation != InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD &&
        variation != InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD;
  }

  private boolean allowed(EditorInfo info)
  {
    UserManager user = (UserManager)ime.getSystemService(Context.USER_SERVICE);
    return info != null && android.os.Build.VERSION.SDK_INT >= 23 &&
        (android.os.Build.VERSION.SDK_INT < 24 || (user != null && user.isUserUnlocked())) &&
        allowed(info.packageName, info.inputType, info.imeOptions);
  }

  void refresh(EditorInfo info, boolean resetSelection)
  {
    close();
    if (resetSelection)
    {
      selectionStart = info == null ? -1 : info.initialSelStart;
      selectionEnd = info == null ? -1 : info.initialSelEnd;
    }
    toolbar.setText(R.string.iing_translate);
    toolbar.setVisibility(allowed(info) ? View.VISIBLE : View.GONE);
  }

  boolean active() { return editor != null; }

  InputConnection keyboardConnection(InputConnection current)
  {
    return active() ? sourceConnection : current;
  }

  void selectionChanged(int start, int end)
  {
    selectionStart = start;
    selectionEnd = end;
    if (!active() && start >= 0 && start == end)
      toolbar.setText(R.string.iing_translate);
    if (active() && (start != end || end != draft.end()))
      close();
  }

  private void open()
  {
    if (active() || !allowed(ime.getCurrentInputEditorInfo()))
      return;
    InputConnection current = ime.getCurrentInputConnection();
    if (current == null || selectionStart < 0 || selectionStart != selectionEnd)
    {
      toolbar.setText(R.string.iing_translate_cursor);
      return;
    }

    InputConnection local = sourceText.onCreateInputConnection(new EditorInfo());
    if (local == null)
      return;
    sourceConnection = new InputConnectionWrapper(local, false)
    {
      @Override
      public boolean sendKeyEvent(KeyEvent event)
      {
        if (event.getAction() == KeyEvent.ACTION_DOWN)
          return sourceText.onKeyDown(event.getKeyCode(), event);
        return sourceText.onKeyUp(event.getKeyCode(), event);
      }
    };
    sourceText.setSelection(0);
    if (!current.finishComposingText())
      return;
    draft = new TranslatedDraft(selectionEnd);
    editor = current;
    toolbar.setVisibility(View.GONE);
    panel.setVisibility(View.VISIBLE);
    ime.onTranslateModeChanged();
    schedule(0);
  }

  void close()
  {
    if (!active())
      return;
    InputConnection previous = editor;
    editor = null;
    sourceConnection = null;
    if (previous == ime.getCurrentInputConnection() && draft.hasText())
      previous.finishComposingText();
    draft = null;
    handler.removeCallbacks(translate);
    disconnect();
    retryNeeded = false;
    preparedPair = null;
    sourceText.setText("");
    retry.setVisibility(View.GONE);
    panel.setVisibility(View.GONE);
    toolbar.setVisibility(allowed(ime.getCurrentInputEditorInfo()) ? View.VISIBLE : View.GONE);
    ime.onTranslateModeChanged();
  }

  private void configurePicker(Spinner spinner, String key, int fallback)
  {
    ArrayAdapter<String> adapter = new ArrayAdapter<>(spinner.getContext(),
        android.R.layout.simple_spinner_item, LABELS);
    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
    spinner.setAdapter(adapter);
    int index = java.util.Arrays.asList(LANGUAGES).indexOf(prefs.getString(key, ""));
    spinner.setSelection(index < 0 ? fallback : index);
    spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener()
    {
      public void onNothingSelected(AdapterView<?> parent) {}
      public void onItemSelected(AdapterView<?> parent, View view, int position, long id)
      {
        prefs.edit().putString(key, LANGUAGES[position]).apply();
        if (active())
        {
          revision++;
          retryNeeded = false;
          schedule(DEBOUNCE_MS);
        }
      }
    });
  }

  private void schedule(int delay)
  {
    handler.removeCallbacks(translate);
    if (active() && !retryNeeded)
      handler.postDelayed(translate, delay);
  }

  private void translateLatest()
  {
    if (!active() || retryNeeded || busy)
      return;
    int source = from.getSelectedItemPosition();
    int target = to.getSelectedItemPosition();
    if (source < 0 || target < 0)
      return;
    retry.setVisibility(View.GONE);
    if (source == target)
    {
      status.setText(R.string.iing_translate_different);
      return;
    }
    if (remote == null)
    {
      if (service == null)
        bind();
      return;
    }
    String pair = LANGUAGES[source] + ":" + LANGUAGES[target];
    boolean download = !pair.equals(preparedPair);
    String textToTranslate = sourceText.getText().toString();
    if (!download && textToTranslate.isEmpty())
    {
      status.setText(R.string.iing_translate_ready);
      return;
    }

    int sentRevision = revision;
    ServiceConnection requestBinding = service;
    Message request = Message.obtain();
    request.what = download ? DOWNLOAD : TRANSLATE;
    Bundle data = new Bundle();
    data.putString("from", LANGUAGES[source]);
    data.putString("to", LANGUAGES[target]);
    if (!download)
      data.putString("text", textToTranslate);
    request.setData(data);
    request.replyTo = new Messenger(new Handler(Looper.getMainLooper(), response -> {
      if (!active() || requestBinding != service)
        return true;
      handler.removeCallbacks(timeout);
      busy = false;
      if (sentRevision != revision && !download)
      {
        schedule(DEBOUNCE_MS);
        return true;
      }
      if (response.what != 1)
      {
        if (download && !pair.equals(currentPair()))
          schedule(0);
        else
          failed(download ? R.string.iing_translate_download_failed : R.string.iing_translate_failed);
        return true;
      }
      if (download)
      {
        preparedPair = pair;
        schedule(0);
      }
      else
      {
        String translated = response.getData().getString("text");
        if (translated != null && render(translated) && active())
          status.setText(R.string.iing_translate_ready);
      }
      return true;
    }));
    busy = true;
    status.setText(download ? R.string.iing_translate_downloading : R.string.iing_translate_running);
    handler.postDelayed(timeout, download ? 180_000 : 20_000);
    try { remote.send(request); }
    catch (RemoteException unavailable) { failed(R.string.iing_translate_service_missing); }
  }

  private String currentPair()
  {
    return LANGUAGES[from.getSelectedItemPosition()] + ":" + LANGUAGES[to.getSelectedItemPosition()];
  }

  private void bind()
  {
    service = new ServiceConnection()
    {
      @Override public void onServiceConnected(ComponentName name, IBinder binder)
      {
        if (service != this)
          return;
        handler.removeCallbacks(timeout);
        remote = new Messenger(binder);
        schedule(0);
      }
      @Override public void onServiceDisconnected(ComponentName name)
      {
        if (service == this)
          failed(R.string.iing_translate_service_missing);
      }
      @Override public void onBindingDied(ComponentName name) { onServiceDisconnected(name); }
      @Override public void onNullBinding(ComponentName name) { onServiceDisconnected(name); }
    };
    Intent intent = new Intent().setClassName("id.iing.translator",
        "id.iing.translator.OfflineTranslationService");
    boolean bound = false;
    try { bound = ime.bindService(intent, service, Context.BIND_AUTO_CREATE); }
    catch (SecurityException unavailable) { /* Companion must have the same signer. */ }
    if (bound)
      handler.postDelayed(timeout, 10_000);
    else
    {
      service = null;
      failed(R.string.iing_translate_service_missing);
    }
  }

  private void disconnect()
  {
    handler.removeCallbacks(timeout);
    if (service != null)
      ime.unbindService(service);
    service = null;
    remote = null;
    busy = false;
  }

  private void failed(int message)
  {
    disconnect();
    preparedPair = null;
    retryNeeded = true;
    status.setText(message);
    retry.setVisibility(View.VISIBLE);
  }

  private boolean render(String translated)
  {
    if (editor != ime.getCurrentInputConnection() || !allowed(ime.getCurrentInputEditorInfo()))
    {
      close();
      return false;
    }
    TranslatedDraft.Result result = draft.replace(editor, translated);
    if (result == TranslatedDraft.Result.MOVED)
      close();
    else if (result == TranslatedDraft.Result.REJECTED)
      failed(R.string.iing_translate_editor_failed);
    return result == TranslatedDraft.Result.APPLIED;
  }
}
