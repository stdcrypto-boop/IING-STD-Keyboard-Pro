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

    android.preference.ListPreference theme = (android.preference.ListPreference)findPreference("theme");
    theme.setOnPreferenceClickListener(p -> {
      // Use a separate preview dialog rather than immediately saving a theme.
      android.widget.LinearLayout panel = new android.widget.LinearLayout(this);
      panel.setOrientation(android.widget.LinearLayout.VERTICAL);
      int pad = Math.round(12 * getResources().getDisplayMetrics().density);
      panel.setPadding(pad,pad,pad,pad);
      android.widget.Spinner choices = new android.widget.Spinner(this);
      choices.setAdapter(new android.widget.ArrayAdapter<CharSequence>(this, android.R.layout.simple_spinner_dropdown_item, theme.getEntries()));
      choices.setSelection(Math.max(0,theme.findIndexOfValue(theme.getValue())));
      panel.addView(choices);
      android.widget.LinearLayout sample = new android.widget.LinearLayout(this);
      sample.setOrientation(android.widget.LinearLayout.VERTICAL);
      panel.addView(sample);
      choices.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
        public void onNothingSelected(android.widget.AdapterView<?> parent){}
        public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view,int pos,long id){
          String name=theme.getEntries()[pos].toString().toLowerCase(java.util.Locale.ROOT);
          int bg=0xff222431, key=0xff363c4a, fg=0xffffffff;
          if(name.contains("amoled")||name.contains("hitam")){bg=0xff000000;key=0xff222222;}
          else if(name.contains("tosca")){bg=0xff123c38;key=0xff28655d;}
          else if(name.contains("burgundy")){bg=0xff280f20;key=0xff61223f;}
          else if(name.contains("gold")){bg=0xff392c15;key=0xff705526;fg=0xffffe2a0;}
          else if(name.contains("silver")||name.contains("terang")||name.contains("putih")||name.contains("epaper")){bg=0xffa6adb7;key=0xffe1e5eb;fg=0xff26303b;}
          else if(name.contains("hutan")){bg=0xff203626;key=0xff38583c;}
          else if(name.contains("gurun")){bg=0xff69503a;key=0xff947454;}
          sample.removeAllViews();sample.setBackgroundColor(bg);
          for(String letters:new String[]{"1234567890","QWERTYUIOP","ASDFGHJKL","ZXCVBNM"}){
            android.widget.LinearLayout row=new android.widget.LinearLayout(SettingsActivity.this);
            sample.addView(row);
            for(char ch:letters.toCharArray()){
              android.widget.TextView cell=new android.widget.TextView(SettingsActivity.this);
              cell.setText(String.valueOf(ch));cell.setTextColor(fg);cell.setGravity(17);cell.setTextSize(16);
              android.graphics.drawable.GradientDrawable shape=new android.graphics.drawable.GradientDrawable();
              shape.setColor(key);shape.setCornerRadius(pad/2f);cell.setBackground(shape);
              android.widget.LinearLayout.LayoutParams lp=new android.widget.LinearLayout.LayoutParams(0,pad*3,1);
              lp.setMargins(2,2,2,2);row.addView(cell,lp);
            }
          }
        }
      });
      new android.app.AlertDialog.Builder(this).setTitle("Pratinjau warna tema (perkiraan)").setView(panel)
        .setNegativeButton("Batal",null).setPositiveButton("Terapkan",(d,w)->theme.setValueIndex(choices.getSelectedItemPosition())).show();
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
