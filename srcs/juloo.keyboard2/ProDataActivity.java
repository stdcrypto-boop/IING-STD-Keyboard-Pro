package juloo.keyboard2;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.TreeMap;

public final class ProDataActivity extends Activity
{
  private static final int SAVE = 61, RESTORE = 62, TSV = 63;

  @Override public void onCreate(Bundle state)
  {
    super.onCreate(state);
    ScrollView scroll = new ScrollView(this);
    LinearLayout content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);
    int space = (int)(16 * getResources().getDisplayMetrics().density);
    content.setPadding(space, space, space, space);
    scroll.addView(content);
    TextView title = new TextView(this);
    title.setText("Clipboard dan Text Shortcut");
    title.setTextSize(23);
    content.addView(title);
    button(content, "Tambah shortcut", () -> edit(null));
    button(content, "Kelola shortcut", this::list);
    button(content, "Simpan teks yang disalin", this::importClip);
    button(content, "Pecahan & simbol", this::symbols);
    LinearLayout advanced = new LinearLayout(this);
    advanced.setOrientation(LinearLayout.VERTICAL);
    advanced.setVisibility(View.GONE);
    button(content, "Cadangan otomatis Android", () -> new AlertDialog.Builder(this)
      .setTitle("Cadangan otomatis Android")
      .setMessage("Shortcut dan clipboard yang disematkan dapat dicadangkan oleh Android jika cadangan Google dan enkripsi perangkat aktif. Jadwal dan pemulihan ditentukan Android. Ekspor JSON tetap disarankan sebelum uninstall.")
      .setPositiveButton("Pengaturan", (d,w) -> {
        try { startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS)); }
        catch (Exception unavailable) { message("Buka pengaturan cadangan Android"); }
      }).setNegativeButton("Tutup", null).show());
    button(content, "Cadangan otomatis Android", () -> new AlertDialog.Builder(this)
      .setTitle("Cadangan otomatis Android")
      .setMessage("Shortcut dan clipboard yang disematkan dapat dicadangkan oleh Android jika cadangan Google dan enkripsi perangkat aktif. Jadwal dan pemulihan ditentukan Android. Ekspor JSON tetap disarankan sebelum uninstall.")
      .setPositiveButton("Pengaturan", (d,w) -> {
        try { startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS)); }
        catch (Exception unavailable) { message("Buka pengaturan cadangan Android"); }
      }).setNegativeButton("Tutup", null).show());
    button(content, "Google Drive — cadangan", () -> new DriveBackup(this).show());
    button(content, "Pengaturan lanjutan", () -> advanced.setVisibility(advanced.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));
    content.addView(advanced);
    button(advanced, "Impor shortcut dari TSV", () -> new AlertDialog.Builder(this)
      .setTitle("Impor shortcut")
      .setMessage("Sediakan satu kode, tab, dan teks per baris. Kode yang sama akan diperbarui.")
      .setNegativeButton("Batal", null).setPositiveButton("Pilih file", (d,w) -> document(TSV)).show());
    button(advanced, "Ekspor cadangan JSON", () -> new AlertDialog.Builder(this)
      .setTitle("Ekspor cadangan")
      .setMessage("File JSON berisi teks clipboard, shortcut dan pengaturan dalam bentuk terbaca.")
      .setNegativeButton("Batal", null).setPositiveButton("Pilih lokasi", (d,w) -> document(SAVE)).show());
    button(advanced, "Pulihkan cadangan JSON", () -> new AlertDialog.Builder(this)
      .setTitle("Pulihkan cadangan")
      .setMessage("Daftar clipboard dan shortcut saat ini akan diganti dengan isi file yang dipilih.")
      .setNegativeButton("Batal", null).setPositiveButton("Pilih file", (d,w) -> document(RESTORE)).show());
    setContentView(scroll);
  }

  private void button(LinearLayout parent, String label, Runnable action)
  {
    Button button = new Button(this);
    button.setAllCaps(false);
    button.setText(label);
    button.setOnClickListener(view -> action.run());
    parent.addView(button);
  }

  private void message(String text) { Toast.makeText(this, text, Toast.LENGTH_SHORT).show(); }

  private void list()
  {
    String[] codes = new TreeMap<>(ProData.shortcuts(this).getAll()).keySet().toArray(new String[0]);
    if (codes.length == 0) { edit(null); return; }
    new AlertDialog.Builder(this).setTitle("Pilih shortcut").setItems(codes, (dialog, index) -> edit(codes[index]))
      .setPositiveButton("+ Tambah", (d,w) -> edit(null)).setNegativeButton("Tutup", null).show();
  }

  private void edit(String original)
  {
    LinearLayout form = new LinearLayout(this);
    form.setOrientation(LinearLayout.VERTICAL);
    EditText code = new EditText(this), expansion = new EditText(this);
    code.setHint("Kode, misalnya alamat"); code.setSingleLine(true);
    expansion.setHint("Teks pengganti");
    if (original != null)
    {
      code.setText(original);
      expansion.setText(ProData.shortcuts(this).getString(original, ""));
    }
    TextView codeLabel = new TextView(this); codeLabel.setText("Kode singkatan");
    TextView textLabel = new TextView(this); textLabel.setText("Teks lengkap");
    form.addView(codeLabel); form.addView(code); form.addView(textLabel); form.addView(expansion);
    AlertDialog.Builder builder = new AlertDialog.Builder(this).setTitle("Text Shortcut").setView(form)
      .setNegativeButton("Batal", null).setPositiveButton("Simpan", null);
    if (original != null) builder.setNeutralButton("Hapus", (d,w) -> ProData.shortcuts(this).edit().remove(original).apply());
    AlertDialog dialog = builder.create();
    dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
      String key = ProData.shortCode(code.getText().toString().trim());
      String text = expansion.getText().toString();
      if (key == null) { code.setError("Gunakan 1–32 huruf atau angka"); return; }
      if (text.isEmpty() || text.length() > ProData.MAX_TEXT) { expansion.setError("Masukkan 1–4000 karakter"); return; }
      android.content.SharedPreferences current = ProData.shortcuts(this);
      if (!current.contains(key) && original == null && current.getAll().size() >= ProData.LIMIT) {
        code.setError("Batas shortcut tercapai"); return;
      }
      android.content.SharedPreferences.Editor editor = current.edit();
      if (original != null && !original.equals(key)) editor.remove(original);
      editor.putString(key, text).apply();
      dialog.dismiss();
    }));
    dialog.show();
  }

  private void symbols()
  {
    String[] values = "½ ¼ ¾ ⅓ ⅔ ⅛ ⅜ ⅝ ⅞ ⅕ ⁰ ¹ ² ³ ⁴ ⁵ ⁶ ⁷ ⁸ ⁹ ₀ ₁ ₂ ₃ ₄ ₅ ₆ ₇ ₈ ₉ ᵃ ᵇ ᶜ ᵈ ᵉ ᶠ ᵍ ʰ ⁱ ʲ ᵏ ° ℃ ℉ ± × ÷ √ ∞ Rp".split(" ");
    new AlertDialog.Builder(this).setTitle("Pecahan & simbol — salin")
      .setItems(values, (d,i) -> {
        ClipboardManager manager = (ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
        manager.setPrimaryClip(ClipData.newPlainText("Simbol", values[i]));
        message("Simbol disalin");
      }).setNegativeButton("Tutup", null).show();
  }

  private void importClip()
  {
    ClipboardManager manager = (ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
    ClipData clip = manager.getPrimaryClip();
    if (clip == null || clip.getItemCount() == 0) { message("Clipboard kosong"); return; }
    if (clip.getDescription().getExtras() != null &&
        clip.getDescription().getExtras().getBoolean("android.content.extra.IS_SENSITIVE"))
    { message("Clipboard ditandai sensitif"); return; }
    CharSequence text = clip.getItemAt(0).getText();
    if (text == null) { message("Isi clipboard bukan teks"); return; }
    try { ProData.validateText(text.toString()); ProData.pin(this, text.toString()); message("Teks disimpan permanen"); }
    catch (Exception invalid) { message("Teks tidak dapat disimpan"); }
  }

  private void document(int request)
  {
    Intent intent = new Intent(request == SAVE ? Intent.ACTION_CREATE_DOCUMENT : Intent.ACTION_OPEN_DOCUMENT)
      .addCategory(Intent.CATEGORY_OPENABLE).setType(request == SAVE ? "application/json" : "*/*");
    if (request == SAVE) intent.putExtra(Intent.EXTRA_TITLE, "IING-STD-Keyboard-Backup.json");
    startActivityForResult(intent, request);
  }

  @Override protected void onActivityResult(int request, int status, Intent data)
  {
    super.onActivityResult(request, status, data);
    if (request == DriveBackup.REQUEST) { new DriveBackup(this).result(data); return; }
    if (status != RESULT_OK || data == null || data.getData() == null) return;
    try
    {
      if (request == SAVE)
      {
        try (OutputStream out = getContentResolver().openOutputStream(data.getData(), "wt"))
        {
          if (out == null) throw new IOException();
          out.write(ProData.backup(this).getBytes(StandardCharsets.UTF_8));
        }
        message("Cadangan disimpan");
      }
      else if (request == RESTORE || request == TSV)
      {
        try (InputStream in = getContentResolver().openInputStream(data.getData()))
        {
          if (in == null) throw new IOException();
          ByteArrayOutputStream bytes = new ByteArrayOutputStream();
          byte[] buffer = new byte[8192];
          int count;
          while ((count = in.read(buffer)) != -1)
          {
            if (bytes.size() + count > 8 * 1024 * 1024) throw new IOException();
            bytes.write(buffer, 0, count);
          }
          String raw = bytes.toString("UTF-8");
          if (request == RESTORE) { ProData.restore(this, raw); message("Cadangan dipulihkan"); }
          else message(ProData.importShortcuts(this, raw) + " shortcut diimpor");
        }
      }
    }
    catch (Exception invalid) { message("Gagal. Periksa format, ukuran file dan izin penyimpanan."); }
  }
}
