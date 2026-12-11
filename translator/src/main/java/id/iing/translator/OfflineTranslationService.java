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

import java.util.HashSet;
import java.util.Set;

public final class OfflineTranslationService extends Service
{
  private static final int DOWNLOAD = 1;
  private static final int TRANSLATE = 2;
  private final Set<Translator> clients = new HashSet<>();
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
    if (clients.size() >= 2 || from.equals(to) ||
        !TranslateLanguage.getAllLanguages().contains(from) ||
        !TranslateLanguage.getAllLanguages().contains(to) ||
        (request.what != DOWNLOAD && request.what != TRANSLATE) ||
        (request.what == TRANSLATE && (text == null || text.length() > 2000)))
    {
      send(reply, false, null);
      return true;
    }

    Translator client = Translation.getClient(new TranslatorOptions.Builder()
        .setSourceLanguage(from).setTargetLanguage(to).build());
    clients.add(client);
    Task<?> task = request.what == DOWNLOAD
        ? client.downloadModelIfNeeded(new DownloadConditions.Builder().requireWifi().build())
        : client.translate(text);
    task.addOnCompleteListener(completed -> {
      if (!clients.remove(client))
        return;
      client.close();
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
    for (Translator client : clients)
      client.close();
    clients.clear();
    super.onDestroy();
  }
}
