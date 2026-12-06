package juloo.keyboard2;

import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.preference.PreferenceActivity;
import android.preference.PreferenceManager;

public class SettingsActivity extends PreferenceActivity
{
  private final SharedPreferences.OnSharedPreferenceChangeListener liveSettings =
    (preferences, key) -> DirectBootAwarePreferences.copy_preferences_to_protected_storage(this, preferences);

  @Override
  public void onCreate(Bundle savedInstanceState)
  {
    super.onCreate(savedInstanceState);
    // The preferences can't be read when in direct-boot mode. Avoid crashing
    // and don't allow changing the settings.
    // Run the config migration on this prefs as it might be different from the
    // one used by the keyboard, which have been migrated.
    try
    {
      Config.migrate(getPreferenceManager().getSharedPreferences());
    }
    catch (Exception _e) { fallbackEncrypted(); return; }
    addPreferencesFromResource(R.xml.settings);
    int margin = Math.round(16 * getResources().getDisplayMetrics().density);
    android.widget.ListView list = getListView();
    list.setPadding(margin, list.getPaddingTop(), margin, list.getPaddingBottom());
    list.setClipToPadding(true);
    android.preference.Preference preview = new android.preference.Preference(this);
    preview.setTitle("Pratinjau langsung keyboard");
    preview.setSummary("Uji tema, tinggi, ukuran dan ketebalan dengan keyboard asli.");
    preview.setOrder(Integer.MIN_VALUE);
    getPreferenceScreen().addPreference(preview);
    preview.setOnPreferenceClickListener(p -> {
      android.widget.EditText sample = new android.widget.EditText(this);
      sample.setHint("Coba ketik di sini...");
      sample.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
      android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this)
        .setTitle("Pratinjau keyboard asli")
        .setView(sample).setPositiveButton("Selesai", null).create();
      dialog.setOnShowListener(d -> {
        sample.requestFocus();
        if (dialog.getWindow() != null) {
          dialog.getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
          dialog.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE | android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        sample.post(() -> ((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(sample, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT));
      });
      dialog.show();
      return true;
    });
    findPreference("iing_data").setOnPreferenceClickListener(preference -> {
      startActivity(new android.content.Intent(this, ProDataActivity.class));
      return true;
    });

    boolean foldableDevice = FoldStateTracker.isFoldableDevice(this);
    findPreference("margin_bottom_portrait_unfolded").setEnabled(foldableDevice);
    findPreference("margin_bottom_landscape_unfolded").setEnabled(foldableDevice);
    findPreference("horizontal_margin_portrait_unfolded").setEnabled(foldableDevice);
    findPreference("horizontal_margin_landscape_unfolded").setEnabled(foldableDevice);
    findPreference("keyboard_height_unfolded").setEnabled(foldableDevice);
    findPreference("keyboard_height_landscape_unfolded").setEnabled(foldableDevice);
  }

  void fallbackEncrypted()
  {
    // Can't communicate with the user here.
    finish();
  }

  @Override
  protected void onStart()
  {
    super.onStart();
    SharedPreferences preferences = getPreferenceManager().getSharedPreferences();
    if (!isFinishing() && preferences != null)
      preferences.registerOnSharedPreferenceChangeListener(liveSettings);
  }

  @Override
  protected void onStop()
  {
    SharedPreferences preferences = getPreferenceManager().getSharedPreferences();
    if (preferences != null)
    {
      preferences.unregisterOnSharedPreferenceChangeListener(liveSettings);
      DirectBootAwarePreferences.copy_preferences_to_protected_storage(this, preferences);
    }
    super.onStop();
  }
}
