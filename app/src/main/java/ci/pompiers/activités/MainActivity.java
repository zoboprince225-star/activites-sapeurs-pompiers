package ci.pompiers.activites;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.print.PrintManager;
import android.webkit.*;
import android.widget.Toast;
import java.io.OutputStream;

public class MainActivity extends Activity {
  private WebView web; private String pending, type; private ValueCallback<Uri[]> picker;
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    web = new WebView(this);
    web.getSettings().setJavaScriptEnabled(true);
    web.getSettings().setDomStorageEnabled(true);
    web.addJavascriptInterface(this, "A");
    web.setWebChromeClient(new WebChromeClient() {
      @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
        picker = cb;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(i, 2); return true;
      }
    });
    setContentView(web);
    web.loadUrl("file:///android_asset/index.html");
  }
  @JavascriptInterface public void save(String name, String mime, String data) {
    pending = data; type = mime;
    startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime).putExtra(Intent.EXTRA_TITLE, name), 1);
  }
  @JavascriptInterface public String hash(String password, String salt) {
    try {
      javax.crypto.spec.PBEKeySpec k = new javax.crypto.spec.PBEKeySpec(password.toCharArray(), salt.getBytes("UTF-8"), 60000, 256);
      byte[] h = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(k).getEncoded();
      return android.util.Base64.encodeToString(h, android.util.Base64.NO_WRAP);
    } catch (Exception e) { throw new RuntimeException(e); }
  }
  @JavascriptInterface public void pdf() {
    runOnUiThread(() -> ((PrintManager) getSystemService(PRINT_SERVICE)).print("Bilan", web.createPrintDocumentAdapter("Bilan"), null));
  }
  @Override protected void onActivityResult(int req, int res, Intent d) {
    Uri u = (res == RESULT_OK && d != null) ? d.getData() : null;
    if (req == 2 && picker != null) { picker.onReceiveValue(u == null ? null : new Uri[]{u}); picker = null; }
    if (req == 1 && u != null && pending != null) {
      try (OutputStream o = getContentResolver().openOutputStream(u)) {
        o.write(pending.getBytes("UTF-8")); Toast.makeText(this, "Fichier enregistré", Toast.LENGTH_SHORT).show();
        web.evaluateJavascript("saved('" + type + "')", null);
      } catch (Exception e) { Toast.makeText(this, "Échec de l’enregistrement", Toast.LENGTH_LONG).show(); }
    }
  }
  @Override public void onBackPressed() {
    web.evaluateJavascript("back()", r -> { if (!"true".equals(r)) finish(); });
  }
}
