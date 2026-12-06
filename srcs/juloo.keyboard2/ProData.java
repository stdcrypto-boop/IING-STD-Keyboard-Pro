package juloo.keyboard2;

import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;
import java.util.*;
import org.json.*;

final class ProData
{
  static final int LIMIT = 500;
  static final int MAX_TEXT = 4000;
  private static final String PIN_FILE = "pinned_clipboards";

  static SharedPreferences shortcuts(Context context)
  {
    return context.getSharedPreferences("iing_shortcuts", Context.MODE_PRIVATE);
  }

  static String shortCode(String value)
  {
    return value.matches("[\\p{L}\\p{N}]{1,32}") ? value.toLowerCase(Locale.ROOT) : null;
  }

  static String shortcut(Context context, String word)
  {
    if (word.isEmpty() || word.length() > 32) return null;
    try { return shortcuts(context).getString(word.toLowerCase(Locale.ROOT), null); }
    catch (IllegalStateException locked) { return null; }
  }

  static JSONArray clips(Context context) throws JSONException
  {
    return new JSONArray(context.getSharedPreferences(PIN_FILE, Context.MODE_PRIVATE)
      .getString(ClipboardPinView.PERSIST_PREF, "[]"));
  }

  static void pin(Context context, String text) throws JSONException
  {
    JSONArray previous = clips(context);
    JSONArray next = new JSONArray().put(text);
    for (int i = 0; i < previous.length() && next.length() < LIMIT; i++)
    {
      String item = previous.getString(i);
      if (!item.equals(text)) next.put(item);
    }
    writeClips(context, next);
  }

  static void writeClips(Context context, JSONArray clips)
  {
    context.getSharedPreferences(PIN_FILE, Context.MODE_PRIVATE).edit()
      .putString(ClipboardPinView.PERSIST_PREF, clips.toString()).apply();
  }

  static String backup(Context context) throws JSONException
  {
    JSONObject settings = new JSONObject();
    for (Map.Entry<String, ?> entry : PreferenceManager.getDefaultSharedPreferences(context).getAll().entrySet())
    {
      Object value = entry.getValue();
      if (value instanceof Set)
      {
        JSONArray values = new JSONArray();
        for (Object item : (Set<?>)value) values.put(item);
        value = values;
      }
      settings.put(entry.getKey(), value);
    }
    return new JSONObject().put("format", "iing-keyboard-1")
      .put("settings", settings).put("clips", clips(context))
      .put("shortcuts", new JSONObject(shortcuts(context).getAll())).toString();
  }

  static void restore(Context context, String raw) throws JSONException
  {
    JSONObject backup = new JSONObject(raw);
    if (!backup.getString("format").equals("iing-keyboard-1")) throw new JSONException("Format cadangan tidak dikenal");
    JSONArray clips = backup.getJSONArray("clips");
    JSONObject shortcuts = backup.getJSONObject("shortcuts");
    if (shortcuts.length() > LIMIT || clips.length() > LIMIT) throw new JSONException("Terlalu banyak entri");
    for (int i = 0; i < clips.length(); i++) validateText(clips.getString(i));
    SharedPreferences.Editor codes = shortcuts(context).edit().clear();
    Iterator<String> keys = shortcuts.keys();
    while (keys.hasNext())
    {
      String key = keys.next();
      if (!key.equals(shortCode(key))) throw new JSONException("Kode shortcut tidak valid");
      String value = shortcuts.getString(key);
      validateText(value);
      codes.putString(key, value);
    }
    SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
    JSONObject settings = backup.getJSONObject("settings");
    Map<String, ?> types = prefs.getAll();
    SharedPreferences.Editor edit = prefs.edit();
    for (Iterator<String> it = settings.keys(); it.hasNext();)
    {
      String key = it.next();
      Object old = types.get(key), restored = settings.get(key);
      if (key.equals("need_migration") || key.equals("version")) continue;
      if (old instanceof Boolean && restored instanceof Boolean) edit.putBoolean(key, (Boolean)restored);
      else if (old instanceof String && restored instanceof String)
      {
        String value = (String)restored;
        boolean numeric = ((String)old).matches("-?[0-9]+([.][0-9]+)?");
        if (!numeric || value.matches("-?[0-9]{1,5}([.][0-9]{1,5})?")) edit.putString(key, value);
      }
      else if (old instanceof Integer && restored instanceof Integer) edit.putInt(key, (Integer)restored);
      else if (old instanceof Float && restored instanceof Number) edit.putFloat(key, ((Number)restored).floatValue());
      else if (old instanceof Long && restored instanceof Number) edit.putLong(key, ((Number)restored).longValue());
      else if (old instanceof Set && restored instanceof JSONArray)
      {
        JSONArray array = (JSONArray)restored;
        Set<String> values = new HashSet<>();
        for (int i = 0; i < array.length(); i++) values.add(array.getString(i));
        edit.putStringSet(key, values);
      }
    }
    codes.apply();
    edit.apply();
    DirectBootAwarePreferences.copy_preferences_to_protected_storage(context, prefs);
    writeClips(context, clips);
  }

  static void validateText(String value) throws JSONException
  {
    if (value.isEmpty() || value.length() > MAX_TEXT) throw new JSONException("Panjang teks melebihi batas");
  }

  static int importShortcuts(Context context, String raw) throws JSONException
  {
    Map<String, String> items = new LinkedHashMap<>();
    for (String line : raw.split("\\r?\\n"))
    {
      if (line.trim().isEmpty()) continue;
      int tab = line.indexOf('\t');
      String key = tab < 0 ? null : shortCode(line.substring(0, tab).trim());
      if (key == null) throw new JSONException("Setiap baris harus berisi kode, tab, lalu teks");
      String text = line.substring(tab + 1);
      validateText(text);
      items.put(key, text);
    }
    Set<String> keys = new HashSet<>(shortcuts(context).getAll().keySet());
    keys.addAll(items.keySet());
    if (keys.size() > LIMIT) throw new JSONException("Terlalu banyak shortcut");
    SharedPreferences.Editor edit = shortcuts(context).edit();
    for (Map.Entry<String, String> item : items.entrySet()) edit.putString(item.getKey(), item.getValue());
    edit.apply();
    return items.size();
  }
}
