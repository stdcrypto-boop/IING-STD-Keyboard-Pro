package juloo.keyboard2;
import android.app.*;
import android.content.*;
import android.widget.Toast;
import com.google.android.gms.auth.api.signin.*;
import com.google.android.gms.common.api.Scope;
import com.google.android.gms.auth.api.identity.Identity;
import com.google.android.gms.auth.api.identity.AuthorizationRequest;
import com.google.android.gms.tasks.Tasks;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.json.*;

final class DriveBackup {
  static final int REQUEST = 84;
  static final String SCOPE = "https://www.googleapis.com/auth/drive.appdata";
  final Context a;
  static final Object LOCK = new Object();
  DriveBackup(Context activity) { a=activity; }
  GoogleSignInClient client() {
    return GoogleSignIn.getClient(a,new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
      .requestEmail().requestScopes(new Scope(SCOPE)).build());
  }
  void show() {
    GoogleSignInAccount account=GoogleSignIn.getLastSignedInAccount(a);
    if(account==null || !GoogleSignIn.hasPermissions(account,new Scope(SCOPE))) {
      ((Activity)a).startActivityForResult(client().getSignInIntent(),REQUEST); return;
    }
    new AlertDialog.Builder(a).setTitle("Cadangan Google Drive\n"+account.getEmail()+"\nCadangan terakhir: "+a.getSharedPreferences("iing_drive_status",0).getString("last_"+account.getId(),"Belum tercatat"))
      .setItems(new String[]{"Cadangkan sekarang","Pulihkan cadangan","Keluar akun"},(d,i)->{
        if(i==2) client().signOut().addOnCompleteListener(t->message("Akun dilepas"));
        else if(i==0) new AlertDialog.Builder(a).setMessage("Cadangkan data lokal? Cadangan Google sebelumnya akan diganti. Jika baru instal ulang, pulihkan terlebih dahulu.").setNegativeButton("Batal",null).setPositiveButton("Cadangkan",(x,y)->transfer(account,true)).show();
        else new AlertDialog.Builder(a).setMessage("Ganti shortcut dan clipboard lokal dengan cadangan Google?")
          .setNegativeButton("Batal",null).setPositiveButton("Pulihkan",(x,y)->transfer(account,false)).show();
      }).show();
  }
  void result(Intent data) {
    try { GoogleSignIn.getSignedInAccountFromIntent(data).getResult(com.google.android.gms.common.api.ApiException.class); show(); }
    catch(Exception e) { message("Login gagal atau dibatalkan"); }
  }
  void message(String s) { new android.os.Handler(android.os.Looper.getMainLooper()).post(()->Toast.makeText(a,s,Toast.LENGTH_LONG).show()); }
  String request(String token,String method,String url,byte[] body,String type) throws Exception {
    HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
    try {
      c.setConnectTimeout(20000); c.setReadTimeout(30000); c.setRequestMethod(method);
      c.setRequestProperty("Authorization","Bearer "+token);
      if(body!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type",type);try(OutputStream out=c.getOutputStream()){out.write(body);}}
      if(c.getResponseCode()/100!=2) throw new IOException("HTTP "+c.getResponseCode());
      try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
        byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>8*1024*1024)throw new IOException();out.write(b,0,n);}return out.toString("UTF-8");
      }
    } finally {c.disconnect();}
  }
  void transfer(GoogleSignInAccount account,boolean save) {
    new Thread(()->{ runTransfer(account,save,false); },"iing-drive").start();
  }
  static String hash(byte[] bytes) throws Exception { return android.util.Base64.encodeToString(java.security.MessageDigest.getInstance("SHA-256").digest(bytes),android.util.Base64.NO_WRAP); }
  boolean runTransfer(GoogleSignInAccount account,boolean save,boolean automatic) {
    synchronized(LOCK) {
      String stage="Otorisasi Google";
      try {
        AuthorizationRequest authorization=AuthorizationRequest.builder()
          .setAccount(account.getAccount())
          .setRequestedScopes(java.util.Collections.singletonList(new Scope(SCOPE))).build();
        com.google.android.gms.auth.api.identity.AuthorizationResult authorized=Tasks.await(
          Identity.getAuthorizationClient(a).authorize(authorization),30,java.util.concurrent.TimeUnit.SECONDS);
        if(authorized.hasResolution() || authorized.getAccessToken()==null) {
          if(!automatic) message("Izin Drive belum tersedia. Keluar akun lalu masuk kembali.");
          return false;
        }
        String token=authorized.getAccessToken();
        stage="Daftar file Drive";
        String root="https://www.googleapis.com/drive/v3/files";
        String query=URLEncoder.encode("name = 'iing-keyboard.json' and trashed = false","UTF-8");
        JSONArray files=new JSONObject(request(token,"GET",root+"?spaces=appDataFolder&q="+query+"&fields=files(id)&pageSize=100",null,null)).getJSONArray("files");
        String id=files.length()==0?null:files.getJSONObject(0).getString("id");
        if(save){
          stage="Baca data lokal";
          byte[] bytes=new JSONObject().put("format","iing-keyboard-1").put("settings",new JSONObject()).put("clips",ProData.clips(a)).put("shortcuts",new JSONObject(ProData.shortcuts(a).getAll())).toString().getBytes(StandardCharsets.UTF_8);
          String digest=hash(bytes);
          SharedPreferences state=a.getSharedPreferences("iing_drive_status",0);
          String key="hash_"+account.getId();
          if(automatic){
            String previous=state.getString(key,"");
            if(previous.isEmpty() || id==null) return true;
            byte[] remote=request(token,"GET",root+"/"+id+"?alt=media",null,null).getBytes(StandardCharsets.UTF_8);
            if(!hash(remote).equals(previous)) return true;
            if(digest.equals(previous)) return true;
          }
          stage="Unggah Drive";
          if(id==null){
            JSONObject meta=new JSONObject().put("name","iing-keyboard.json").put("parents",new JSONArray().put("appDataFolder"));
            String boundary="iing_"+java.util.UUID.randomUUID();
            String multipart="--"+boundary+"\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n"+meta+"\r\n--"+boundary+"\r\nContent-Type: application/json\r\n\r\n"+new String(bytes,StandardCharsets.UTF_8)+"\r\n--"+boundary+"--\r\n";
            request(token,"POST","https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart",multipart.getBytes(StandardCharsets.UTF_8),"multipart/related; boundary="+boundary);
          } else request(token,"PATCH","https://www.googleapis.com/upload/drive/v3/files/"+id+"?uploadType=media",bytes,"application/json");
          stage="Simpan status lokal";
          a.getSharedPreferences("iing_drive_status",0).edit().putString("last_"+account.getId(),java.text.DateFormat.getDateTimeInstance().format(new java.util.Date())).apply();
          state.edit().putString(key,digest).apply();
          if(!automatic) { try { DriveAuto.schedule(a); } catch(RuntimeException failure) { message("Cadangan berhasil, jadwal otomatis gagal: "+failure.getClass().getSimpleName()); return true; } }
          if(!automatic) message("Cadangan Google berhasil");
        } else {
          if(id==null){message("Belum ada cadangan Google");return true;}
          stage="Unduh Drive";
          String raw=request(token,"GET",root+"/"+id+"?alt=media",null,null);
          stage="Pulihkan data lokal";
          JSONObject restored=new JSONObject(raw); restored.put("settings",new JSONObject()); ProData.restore(a,restored.toString());a.getSharedPreferences("iing_drive_status",0).edit().putString("hash_"+account.getId(),hash(raw.getBytes(StandardCharsets.UTF_8))).apply(); DriveAuto.schedule(a); message("Cadangan Google dipulihkan");
        }
      return true;
      }catch(Exception e){
        Throwable cause=e;
        while(cause.getCause()!=null && cause.getCause()!=cause) cause=cause.getCause();
        String detail=stage+": "+cause.getClass().getSimpleName();
        if(cause instanceof com.google.android.gms.common.api.ApiException)
          detail+=" (Google "+((com.google.android.gms.common.api.ApiException)cause).getStatusCode()+")";
        if(cause instanceof IOException && cause.getMessage()!=null && cause.getMessage().matches("HTTP [0-9]{3}")) detail+=" "+cause.getMessage();
        final String report=detail;
        if(!automatic && a instanceof Activity) new android.os.Handler(android.os.Looper.getMainLooper()).post(()->{
          if(!((Activity)a).isFinishing()) new AlertDialog.Builder(a).setTitle("Diagnostik Drive").setMessage(report).setPositiveButton("Tutup",null).show();
        });
        return false;
      }
    }
  }
}
