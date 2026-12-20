package ch.go2deovr;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.widget.Toast;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {
    static final Pattern URL = Pattern.compile("(https?://\\S+)", Pattern.CASE_INSENSITIVE);
    private boolean done = false;
    private final StringBuilder log = new StringBuilder();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Intent in = getIntent();
        if (Intent.ACTION_SEND.equals(in.getAction())) handle(in.getStringExtra(Intent.EXTRA_TEXT));
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && !done) {
            new Handler().postDelayed(new Runnable() { public void run() { handle(readClipboard()); } }, 200);
        }
    }

    private String readClipboard() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm == null || !cm.hasPrimaryClip()) { log.append("Zwischenablage: leer\n"); return null; }
            ClipData c = cm.getPrimaryClip();
            if (c == null || c.getItemCount() == 0) { log.append("Zwischenablage: leer\n"); return null; }
            CharSequence t = c.getItemAt(0).coerceToText(this);
            log.append("Zwischenablage: ").append(t).append("\n");
            return t == null ? null : t.toString();
        } catch (Exception e) { log.append("Zwischenablage-Fehler: ").append(e).append("\n"); return null; }
    }

    /** Sucht DeoVR unter allen installierten Apps (Paketname oder App-Name enthält "deo"). */
    private String findDeoVR() {
        PackageManager pm = getPackageManager();
        List<ApplicationInfo> apps = pm.getInstalledApplications(0);
        String found = null;
        for (ApplicationInfo a : apps) {
            String label = String.valueOf(pm.getApplicationLabel(a));
            if (a.packageName.toLowerCase().contains("deo") || label.toLowerCase().contains("deo")) {
                log.append("Gefunden: ").append(label).append(" (").append(a.packageName).append(")\n");
                if (found == null) found = a.packageName;
            }
        }
        if (found == null) log.append("Keine App mit \"deo\" im Namen gefunden.\n");
        return found;
    }

    private void handle(String text) {
        if (done) return;
        done = true;
        String url = extractUrl(text);
        if (url == null) { showReport("Kein Link in der Zwischenablage gefunden.", null); return; }
        log.append("Link: ").append(url).append("\n");
        String pkg = findDeoVR();
        if (pkg != null && openIn(pkg, url)) {
            Toast.makeText(this, "Öffne in DeoVR:\n" + url, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        showReport("DeoVR hat den Link nicht angenommen.", url);
    }

    static String extractUrl(String text) {
        if (text == null) return null;
        Matcher m = URL.matcher(text.trim());
        if (!m.find()) return null;
        return m.group(1).replaceAll("[)\\]>\"',.;]+$", "");
    }

    private boolean openIn(String pkg, String url) {
        Uri uri = Uri.parse(url);
        String mime = guessMime(url);
        Intent a = new Intent(Intent.ACTION_VIEW); a.setPackage(pkg); a.setDataAndType(uri, mime);
        if (tryStart(a, "VIEW " + mime)) return true;
        Intent b = new Intent(Intent.ACTION_VIEW); b.setPackage(pkg); b.setDataAndType(uri, "video/*");
        if (tryStart(b, "VIEW video/*")) return true;
        Intent c = new Intent(Intent.ACTION_VIEW, uri); c.setPackage(pkg);
        if (tryStart(c, "VIEW ohne Typ")) return true;
        Intent d = new Intent(Intent.ACTION_SEND); d.setPackage(pkg); d.setType("text/plain");
        d.putExtra(Intent.EXTRA_TEXT, url);
        if (tryStart(d, "SEND text")) return true;
        Intent e = getPackageManager().getLaunchIntentForPackage(pkg);
        if (e != null) {
            e.setData(uri); e.putExtra("url", url); e.putExtra(Intent.EXTRA_TEXT, url);
            if (tryStart(e, "Start mit URL-Extra")) return true;
        }
        return false;
    }

    private boolean tryStart(Intent i, String name) {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        List<ResolveInfo> r = getPackageManager().queryIntentActivities(i, 0);
        if (r == null || r.isEmpty()) { log.append("✗ ").append(name).append(": nicht unterstützt\n"); return false; }
        try {
            startActivity(i);
            log.append("✓ ").append(name).append("\n");
            return true;
        } catch (Exception ex) { log.append("✗ ").append(name).append(": ").append(ex.getMessage()).append("\n"); return false; }
    }

    static String guessMime(String url) {
        String u = url.toLowerCase().split("\\?")[0];
        if (u.endsWith(".webm")) return "video/webm";
        if (u.endsWith(".mkv")) return "video/x-matroska";
        if (u.endsWith(".m3u8")) return "application/x-mpegURL";
        return "video/mp4";
    }

    /** Zeigt, was passiert ist, und bietet an, den Link mit einer anderen App zu öffnen. */
    private void showReport(String title, final String url) {
        AlertDialog.Builder d = new AlertDialog.Builder(this)
            .setTitle("Go2DeoVR: " + title)
            .setMessage(log.toString())
            .setOnDismissListener(new DialogInterface.OnDismissListener() {
                public void onDismiss(DialogInterface x) { finish(); } })
            .setNegativeButton("Schließen", null);
        if (url != null) {
            d.setPositiveButton("Andere App wählen", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface x, int w) {
                    Intent v = new Intent(Intent.ACTION_VIEW);
                    v.setDataAndType(Uri.parse(url), "video/*");
                    v.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    try { startActivity(Intent.createChooser(v, "Video öffnen mit")); }
                    catch (Exception e) { Toast.makeText(MainActivity.this, "Keine passende App", Toast.LENGTH_LONG).show(); }
                } });
        }
        d.show();
    }
}
