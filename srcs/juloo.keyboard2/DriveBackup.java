package juloo.keyboard2;
import android.app.*;
import android.content.*;
import android.widget.Toast;
import com.google.android.gms.auth.api.signin.*;
import com.google.android.gms.common.api.Scope;
import com.google.android.gms.auth.GoogleAuthUtil;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.json.*;

final class DriveBackup {
  static final int REQUEST = 84;
  static final String SCOPE = "https://www.googleapis.com/auth/drive.appdata";
  final Activity a;
  DriveBackup(Activity activity) { a=activity; }
  GoogleSignInClient client() {
    return GoogleSignIn.getClient(a,new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
      .requestEmail().requestScopes(new Scope(SCOPE)).build());
  }
  void show() {
    GoogleSignInAccount account=GoogleSignIn.getLastSignedInAccount(a);
    if(account==null || !GoogleSignIn.hasPermissions(account,new Scope(SCOPE))) {
      a.startActivityForResult(client().getSignInIntent(),REQUEST); return;
    }
    new AlertDialog.Builder(a).setTitle("Cadangan Google Drive").setMessage(account.getEmail())
      .setItems(new String[]{"Cadangkan sekarang","Pulihkan cadangan","Keluar akun"},(d,i)->{
        if(i==2) client().signOut().addOnCompleteListener(t->message("Akun dilepas"));
        else if(i==0) transfer(account,true);
        else new AlertDialog.Builder(a).setMessage("Ganti shortcut dan clipboard lokal dengan cadangan Google?")
          .setNegativeButton("Batal",null).setPositiveButton("Pulihkan",(x,y)->transfer(account,false)).show();
      }).show();
  }
  void result(Intent data) {
    try { GoogleSignIn.getSignedInAccountFromIntent(data).getResult(com.google.android.gms.common.api.ApiException.class); show(); }
    catch(Exception e) { message("Login gagal atau dibatalkan"); }
  }
  void message(String s) { a.runOnUiThread(()->Toast.makeText(a,s,Toast.LENGTH_LONG).show()); }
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
    new Thread(()->{
      try {
        String token=GoogleAuthUtil.getToken(a,account.getAccount(),"oauth2:"+SCOPE);
        String root="https://www.googleapis.com/drive/v3/files";
        String query=URLEncoder.encode("name = 'iing-keyboard.json' and trashed = false","UTF-8");
        JSONArray files=new JSONObject(request(token,"GET",root+"?spaces=appDataFolder&q="+query+"&fields=files(id)&pageSize=100",null,null)).getJSONArray("files");
        String id=files.length()==0?null:files.getJSONObject(0).getString("id");
        if(save){
          byte[] bytes=ProData.backup(a).getBytes(StandardCharsets.UTF_8);
          if(id==null){
            JSONObject meta=new JSONObject().put("name","iing-keyboard.json").put("parents",new JSONArray().put("appDataFolder"));
            String boundary="iing_"+java.util.UUID.randomUUID();
            String multipart="--"+boundary+"\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n"+meta+"\r\n--"+boundary+"\r\nContent-Type: application/json\r\n\r\n"+new String(bytes,StandardCharsets.UTF_8)+"\r\n--"+boundary+"--\r\n";
            request(token,"POST","https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart",multipart.getBytes(StandardCharsets.UTF_8),"multipart/related; boundary="+boundary);
          } else request(token,"PATCH","https://www.googleapis.com/upload/drive/v3/files/"+id+"?uploadType=media",bytes,"application/json");
          message("Cadangan Google berhasil");
        } else {
          if(id==null){message("Belum ada cadangan Google");return;}
          String raw=request(token,"GET",root+"/"+id+"?alt=media",null,null);
          ProData.restore(a,raw);message("Cadangan Google dipulihkan");
        }
      }catch(Exception e){message("Google Drive gagal: "+e.getClass().getSimpleName());}
    },"iing-drive").start();
  }
}
