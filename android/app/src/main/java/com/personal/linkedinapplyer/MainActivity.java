package com.personal.linkedinapplyer;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PersistableBundle;
import android.text.InputType;
import android.view.WindowManager;
import android.widget.*;

public final class MainActivity extends Activity {
    private PairingStore store;
    private EditText endpoint;
    private CheckBox automatic;
    private TextView status;
    private String key;
    private boolean initializing;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        store = new PairingStore(this);
        String old = "";
        try { old = store.key(); } catch (Exception ignored) { }
        key = old.isEmpty() ? ShareProtocol.randomHex(32) : old;
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        int p = dp(22); root.setPadding(p,p,p,p); scroll.addView(root); setContentView(scroll);
        scroll.setOnApplyWindowInsetsListener((v, insets) -> {
            int top = insets.getSystemWindowInsetTop(), bottom = insets.getSystemWindowInsetBottom();
            root.setPadding(p,p+top,p,p+bottom); return insets;
        });
        TextView title = text(root, "LinkedIn Applyer", 26); title.setTextColor(0xff1266b1);
        text(root, "One-time pairing · v2.2.0", 15);
        text(root, "1. Paste the private Apps Script deployment URL (/exec).", 16);
        endpoint = new EditText(this); endpoint.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI); endpoint.setSingleLine(true); endpoint.setHint("https://script.google.com/macros/s/…/exec"); endpoint.setText(store.endpoint()); root.addView(endpoint);
        text(root, "2. Copy the pairing key below and add it to Apps Script → Project Settings → Script Properties as ANDROID_SHARE_KEY.", 16);
        button(root, "Copy pairing key", () -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("Private Applyer pairing key", key);
            if (Build.VERSION.SDK_INT >= 33) { PersistableBundle b = new PersistableBundle(); b.putBoolean(ClipDescription.EXTRA_IS_SENSITIVE,true); clip.getDescription().setExtras(b); }
            cm.setPrimaryClip(clip); Toast.makeText(this,"Key copied. Keep it private.",Toast.LENGTH_SHORT).show();
        });
        button(root, "Generate new key (optional)", () -> new AlertDialog.Builder(this).setTitle("Replace pairing key?").setMessage("You must also replace ANDROID_SHARE_KEY in Apps Script and save these settings.").setNegativeButton("Cancel",null).setPositiveButton("Generate",(d,w)->{ key=ShareProtocol.randomHex(32); status.setText("New key generated. Copy it and save pairing."); }).show());
        automatic = new CheckBox(this); automatic.setText("Auto-apply immediately when shared (no confirmation)"); initializing=true; automatic.setChecked(store.auto()); initializing=false; root.addView(automatic);
        automatic.setOnCheckedChangeListener((b,checked)->{ if (!initializing && checked) new AlertDialog.Builder(this).setTitle("Enable one-tap sending?").setMessage("Sharing a link may send a real application immediately. Android also allows other installed apps to invoke share receivers. Enable this only if you trust the apps on your phone. Leave disabled for a confirmation on each share.").setNegativeButton("Keep confirmation",(d,w)->automatic.setChecked(false)).setPositiveButton("Enable",(d,w)->{}).setOnCancelListener(d->automatic.setChecked(false)).show(); });
        text(root,"3. Save pairing. Then share a LinkedIn link to LinkedIn Applyer. The signed-in browser shows the result.",16);
        button(root,"Save pairing",()->{ try { store.save(ShareProtocol.deployment(endpoint.getText().toString()),key,automatic.isChecked()); status.setText("Saved. Make sure ANDROID_SHARE_KEY matches in Apps Script."); } catch(Exception e){ status.setText("Could not save. Check the deployment URL and try again."); } });
        button(root,"Open private web app",()->{ try { startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(ShareProtocol.deployment(store.endpoint())))); } catch(Exception e){ status.setText("Save a valid deployment URL first and ensure a browser is installed."); } });
        status=text(root,old.isEmpty()?"Not paired yet.":"Pairing saved on this phone.",14);
        text(root,"No LinkedIn password, Gmail password, or Gemini key is needed in this Android app.",13);
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView text(LinearLayout root,String s,int size){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setPadding(0,dp(8),0,dp(8));root.addView(v);return v;}
    private void button(LinearLayout root,String label,Runnable action){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setOnClickListener(v->action.run());root.addView(b);}
}
