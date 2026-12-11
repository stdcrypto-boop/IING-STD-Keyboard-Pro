// SPDX-License-Identifier: Apache-2.0
package id.iing.translator;

import android.app.Service;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;
import android.os.RemoteException;

import com.google.android.gms.tasks.Task;
import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;

public final class OfflineTranslationService extends Service
{
  private static final int DOWNLOAD = 1;
  private static final int TRANSLATE = 2;
  private Translator client;
  private String pair;
  private boolean busy;
  private final Messenger endpoint = new Messenger(new Handler(Looper.getMainLooper(),
      this::handleRequest));

  @Override
  public IBinder onBind(Intent intent)
  {
    return endpoint.getBinder();
  }

  private boolean handleRequest(Message request)
  {
    Messenger reply = request.replyTo;
    if (reply == null)
      return true;

    Bundle data = request.getData();
    String from = data.getString("from", "");
    String to = data.getString("to", "");
    String text = data.getString("text");
    if (busy || from.equals(to) ||
        !TranslateLanguage.getAllLanguages().contains(from) ||
        !TranslateLanguage.getAllLanguages().contains(to) ||
        (request.what != DOWNLOAD && request.what != TRANSLATE) ||
        (request.what == TRANSLATE && (text == null || text.length() > 2000)))
    {
      send(reply, false, null);
      return true;
    }

    String requestedPair = from + ":" + to;
    if (!requestedPair.equals(pair))
    {
      if (client != null)
        client.close();
      client = Translation.getClient(new TranslatorOptions.Builder()
          .setSourceLanguage(from).setTargetLanguage(to).build());
      pair = requestedPair;
    }
    busy = true;
    Translator requestClient = client;
    Task<?> task = request.what == DOWNLOAD
        ? client.downloadModelIfNeeded(new DownloadConditions.Builder().build())
        : client.translate(text);
    task.addOnCompleteListener(completed -> {
      if (client != requestClient)
        return;
      busy = false;
      Object result = completed.isSuccessful() ? completed.getResult() : null;
      send(reply, completed.isSuccessful(), result instanceof String ? (String)result : null);
    });
    return true;
  }

  private static void send(Messenger reply, boolean success, String result)
  {
    Message response = Message.obtain();
    response.what = success ? 1 : 0;
    if (result != null)
    {
      Bundle data = new Bundle();
      data.putString("text", result);
      response.setData(data);
    }
    try { reply.send(response); }
    catch (RemoteException ignored) { /* The caller closed its session. */ }
  }

  @Override
  public void onDestroy()
  {
    if (client != null)
      client.close();
    client = null;
    super.onDestroy();
  }
}
