package juloo.keyboard2;

import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;
import android.os.RemoteException;
import android.os.UserManager;
import android.text.InputType;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

final class TranslatePanel
{
  private static final int MAX_TEXT = 2000;
  private static final String[] LANGUAGES = {
    "id", "en", "ar", "zh", "ja", "ko", "th", "vi", "fr", "de", "es"
  };
  private static final String[] LABELS = {
    "Indonesia", "Inggris", "Arab", "Mandarin", "Jepang", "Korea",
    "Thai", "Vietnam", "Prancis", "Jerman", "Spanyol"
  };

  private final Keyboard2 ime;
  private final View toolbar;
  private AlertDialog dialog;
  private ServiceConnection service;
  private InputConnection connection;
  private String selected;
  private String result;
  private int source = 0;
  private int target = 1;

  TranslatePanel(Keyboard2 ime, View toolbar)
  {
    this.ime = ime;
    this.toolbar = toolbar;
    toolbar.setOnClickListener(view -> open());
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

  void refresh(EditorInfo info)
  {
    close();
    toolbar.setVisibility(allowed(info) ? View.VISIBLE : View.GONE);
  }

  void close()
  {
    AlertDialog previous = dialog;
    dialog = null;
    connection = null;
    selected = null;
    result = null;
    unbind();
    if (previous != null)
      previous.dismiss();
  }

  private void unbind()
  {
    if (service != null)
    {
      ime.unbindService(service);
      service = null;
    }
  }

  private void open()
  {
    close();
    if (!allowed(ime.getCurrentInputEditorInfo()))
      return;

    connection = ime.getCurrentInputConnection();
    CharSequence text = connection == null ? null : connection.getSelectedText(0);
    if (text != null && text.length() <= MAX_TEXT)
      selected = text.toString();

    AlertDialog.Builder builder = new AlertDialog.Builder(toolbar.getContext())
        .setTitle(R.string.iing_translate)
        .setNegativeButton(android.R.string.cancel, null);
    if (selected == null || selected.trim().isEmpty())
    {
      builder.setMessage(text != null && text.length() > MAX_TEXT
          ? R.string.iing_translate_too_long : R.string.iing_translate_select);
      show(builder.create());
      return;
    }

    Context context = builder.getContext();
    LinearLayout content = new LinearLayout(context);
    content.setOrientation(LinearLayout.VERTICAL);
    int padding = Math.round(20 * context.getResources().getDisplayMetrics().density);
    content.setPadding(padding, 0, padding, 0);
    Spinner from = languagePicker(content, R.string.iing_translate_source, source);
    Spinner to = languagePicker(content, R.string.iing_translate_target, target);
    Button download = button(content, R.string.iing_translate_download);
    Button translate = button(content, R.string.iing_translate_action);
    TextView status = new TextView(context);
    status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
    status.setText(R.string.iing_translate_offline);
    content.addView(status);
    TextView preview = new TextView(context);
    preview.setTextSize(17);
    content.addView(preview);
    ImageView attribution = new ImageView(context);
    attribution.setImageResource(R.drawable.iing_google_translate_attribution);
    attribution.setContentDescription(context.getText(R.string.iing_translate_attribution));
    attribution.setBackgroundColor(0xffffffff);
    attribution.setAdjustViewBounds(true);
    attribution.setScaleType(ImageView.ScaleType.FIT_CENTER);
    attribution.setVisibility(View.GONE);
    content.addView(attribution, new LinearLayout.LayoutParams(
        Math.round(176 * context.getResources().getDisplayMetrics().density),
        LinearLayout.LayoutParams.WRAP_CONTENT));
    Button insert = button(content, R.string.iing_translate_insert);
    insert.setEnabled(false);
    Button terms = button(content, R.string.iing_translate_terms);
    terms.setOnClickListener(view -> {
      preview.setText(R.string.iing_translate_disclaimer);
      attribution.setVisibility(View.GONE);
      insert.setEnabled(false);
      result = null;
    });
    ScrollView scroll = new ScrollView(context);
    scroll.addView(content);
    AlertDialog session = builder.setView(scroll).create();
    download.setOnClickListener(view ->
        run(session, from, to, true, download, translate, insert, terms, status, preview, attribution));
    translate.setOnClickListener(view ->
        run(session, from, to, false, download, translate, insert, terms, status, preview, attribution));
    insert.setOnClickListener(view -> {
      if (dialog != session || result == null)
        return;
      if (sameSelection() && connection.commitText(result, 1))
        close();
      else
      {
        status.setText(R.string.iing_translate_changed);
        insert.setEnabled(false);
      }
    });
    show(session);
  }

  private void show(AlertDialog session)
  {
    dialog = session;
    session.setOnDismissListener(ignored -> {
      if (dialog == session)
        close();
    });
    Utils.show_dialog_on_ime(session, toolbar.getWindowToken());
  }

  private boolean sameSelection()
  {
    return selected != null && allowed(ime.getCurrentInputEditorInfo()) &&
        connection == ime.getCurrentInputConnection() &&
        selected.contentEquals(selectedTextOrEmpty());
  }

  private CharSequence selectedTextOrEmpty()
  {
    CharSequence current = connection.getSelectedText(0);
    return current == null ? "" : current;
  }

  private void run(AlertDialog session, Spinner from, Spinner to, boolean downloadModels,
      Button download, Button translate, Button insert, Button terms,
      TextView status, TextView preview, ImageView attribution)
  {
    if (dialog != session || !sameSelection())
    {
      close();
      return;
    }

    result = null;
    insert.setEnabled(false);
    preview.setText("");
    attribution.setVisibility(View.GONE);
    source = from.getSelectedItemPosition();
    target = to.getSelectedItemPosition();
    if (source == target)
    {
      status.setText(R.string.iing_translate_different);
      return;
    }

    download.setEnabled(false);
    translate.setEnabled(false);
    from.setEnabled(false);
    to.setEnabled(false);
    terms.setEnabled(false);
    Runnable done = () -> {
      unbind();
      download.setEnabled(true);
      translate.setEnabled(true);
      from.setEnabled(true);
      to.setEnabled(true);
      terms.setEnabled(true);
    };
    status.setText(downloadModels ? R.string.iing_translate_downloading
        : R.string.iing_translate_running);
    service = new ServiceConnection()
    {
      @Override
      public void onServiceConnected(ComponentName name, IBinder binder)
      {
        if (dialog != session || service != this)
          return;
        Message request = Message.obtain();
        request.what = downloadModels ? 1 : 2;
        Bundle data = new Bundle();
        data.putString("from", LANGUAGES[source]);
        data.putString("to", LANGUAGES[target]);
        if (!downloadModels)
          data.putString("text", selected);
        request.setData(data);
        request.replyTo = new Messenger(new Handler(Looper.getMainLooper(), response -> {
          if (dialog != session || service != this)
            return true;
          done.run();
          boolean success = response.what == 1;
          if (downloadModels)
            status.setText(success ? R.string.iing_translate_downloaded
                : R.string.iing_translate_download_failed);
          else if (!success)
            status.setText(R.string.iing_translate_failed);
          else
          {
            result = response.getData().getString("text");
            status.setText(R.string.iing_translate_preview);
            preview.setText(result);
            attribution.setVisibility(View.VISIBLE);
            insert.setEnabled(result != null && !result.isEmpty());
          }
          return true;
        }));
        try { new Messenger(binder).send(request); }
        catch (RemoteException unavailable) { onServiceDisconnected(name); }
      }

      @Override
      public void onServiceDisconnected(ComponentName name)
      {
        if (dialog == session && service == this)
        {
          done.run();
          status.setText(R.string.iing_translate_service_missing);
        }
      }

      @Override
      public void onBindingDied(ComponentName name) { onServiceDisconnected(name); }

      @Override
      public void onNullBinding(ComponentName name) { onServiceDisconnected(name); }
    };
    Intent intent = new Intent().setClassName("id.iing.translator",
        "id.iing.translator.OfflineTranslationService");
    boolean bound = false;
    try { bound = ime.bindService(intent, service, Context.BIND_AUTO_CREATE); }
    catch (SecurityException unavailable) { /* Companion must use the same signer. */ }
    if (!bound)
    {
      service = null;
      done.run();
      status.setText(R.string.iing_translate_service_missing);
    }
  }

  private static Button button(LinearLayout parent, int label)
  {
    Button button = new Button(parent.getContext());
    button.setText(label);
    parent.addView(button);
    return button;
  }

  private static Spinner languagePicker(LinearLayout parent, int label, int position)
  {
    Context context = parent.getContext();
    TextView description = new TextView(context);
    description.setText(label);
    parent.addView(description);
    Spinner spinner = new Spinner(context);
    spinner.setContentDescription(context.getText(label));
    ArrayAdapter<String> adapter = new ArrayAdapter<>(context,
        android.R.layout.simple_spinner_item, LABELS);
    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
    spinner.setAdapter(adapter);
    spinner.setSelection(position);
    parent.addView(spinner);
    return spinner;
  }
}
