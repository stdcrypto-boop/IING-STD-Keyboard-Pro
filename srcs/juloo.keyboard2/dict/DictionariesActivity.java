package juloo.keyboard2.dict;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.widget.Toast;
import android.net.Uri;
import java.io.*;
import java.util.zip.GZIPInputStream;
import juloo.cdict.Cdict;
import juloo.keyboard2.R;

public class DictionariesActivity extends Activity
{
  private String pending;

  @Override
  public void onCreate(Bundle savedInstanceState)
  {
    super.onCreate(savedInstanceState);
    if (savedInstanceState != null) pending = savedInstanceState.getString("iing_dictionary");
    setContentView(R.layout.dictionaries_activity);
  }

  void choose(String name)
  {
    pending = name;
    startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*")
      .addCategory(Intent.CATEGORY_OPENABLE), 71);
  }

  @Override protected void onSaveInstanceState(Bundle state)
  {
    state.putString("iing_dictionary", pending);
    super.onSaveInstanceState(state);
  }

  @Override protected void onActivityResult(int request, int result, Intent data)
  {
    super.onActivityResult(request, result, data);
    if (request != 71 || result != RESULT_OK || pending == null || data == null || data.getData() == null) return;
    String name = pending;
    pending = null;
    Uri uri = data.getData();
    new Thread(() -> {
      boolean ok = false;
      try (InputStream stream = getContentResolver().openInputStream(uri))
      {
        if (stream == null) throw new IOException();
        BufferedInputStream buffered = new BufferedInputStream(stream);
        buffered.mark(2);
        boolean gzip = buffered.read() == 0x1f && buffered.read() == 0x8b;
        buffered.reset();
        try (InputStream input = gzip ? new GZIPInputStream(buffered) : buffered)
        {
          ByteArrayOutputStream bytes = new ByteArrayOutputStream();
          byte[] buffer = new byte[8192];
          for (int count; (count = input.read(buffer)) != -1;)
          {
            if (bytes.size() + count > 48 * 1024 * 1024) throw new IOException();
            bytes.write(buffer, 0, count);
          }
          byte[] dictionary = bytes.toByteArray();
          DictionaryListView.checksum(this, name, dictionary);
          Cdict.of_bytes(dictionary);
          Dictionaries.instance(this).install(name, dictionary);
          ok = true;
        }
      }
      catch (Exception invalid) {}
      boolean success = ok;
      runOnUiThread(() -> {
        if (isFinishing() || isDestroyed()) return;
        if (success) setContentView(R.layout.dictionaries_activity);
        Toast.makeText(this, success ? "Kamus dipasang" : "Gagal: file atau checksum kamus tidak cocok", Toast.LENGTH_LONG).show();
      });
    }, "iing-import-dictionary").start();
  }
}
