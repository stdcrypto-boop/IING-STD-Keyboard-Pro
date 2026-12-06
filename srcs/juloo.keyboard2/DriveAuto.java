package juloo.keyboard2;
import android.app.job.*;
import android.content.*;
import com.google.android.gms.auth.api.signin.*;
public final class DriveAuto extends JobService {
  static void schedule(Context c) {
    JobScheduler scheduler=(JobScheduler)c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
    if(scheduler!=null) scheduler.schedule(new JobInfo.Builder(19404,new ComponentName(c,DriveAuto.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(30*60*1000L).setPersisted(true).build());
  }
  @Override public boolean onStartJob(JobParameters p) {
    new Thread(()->{
      GoogleSignInAccount account=GoogleSignIn.getLastSignedInAccount(this);
      boolean ok=account==null || new DriveBackup(this).runTransfer(account,true,true);
      jobFinished(p,!ok);
    },"iing-auto-backup").start();
    return true;
  }
  @Override public boolean onStopJob(JobParameters p) { return true; }
}
