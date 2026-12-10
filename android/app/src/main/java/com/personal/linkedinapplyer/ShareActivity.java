package com.personal.linkedinapplyer;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

/** Android Sharesheet entry. No network access or credentials beyond a locally stored pairing key. */
public final class ShareActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null && state.getBoolean("dispatched")) { finish(); return; }
        Intent in = getIntent();
        if (!Intent.ACTION_SEND.equals(in.getAction()) || !"text/plain".equals(in.getType())) { finish(); return; }
        final String link;
        try {
            CharSequence text = in.getCharSequenceExtra(Intent.EXTRA_TEXT);
            link = ShareProtocol.link(text == null ? null : text.toString());
        } catch (Exception e) { fail("No usable LinkedIn link found. Share one hiring post or job link."); return; }
        PairingStore store = new PairingStore(this);
        final String endpoint, key;
        try {
            endpoint = ShareProtocol.deployment(store.endpoint());
            key = store.key();
            if (!key.matches("[a-f0-9]{64}")) throw new IllegalStateException();
        } catch (Exception e) {
            new AlertDialog.Builder(this).setTitle("Pair LinkedIn Applyer first").setMessage("Open settings, enter the private web app URL, and pair the key. Then share your link again.")
                .setNegativeButton("Cancel", (d,w)->finish()).setPositiveButton("Settings",(d,w)->{startActivity(new Intent(this,MainActivity.class));finish();}).setOnCancelListener(d->finish()).show(); return;
        }
        if (store.auto()) dispatch(endpoint,key,link);
        else new AlertDialog.Builder(this).setTitle("Apply using your resume?").setMessage(link+"\n\nThis may send a real email application automatically.")
            .setNegativeButton("Cancel",(d,w)->finish()).setPositiveButton("Apply",(d,w)->dispatch(endpoint,key,link)).setOnCancelListener(d->finish()).show();
    }
    private boolean dispatched;
    private void dispatch(String endpoint,String key,String link){
        if(dispatched)return;
        dispatched=true;
        try {
            String request=ShareProtocol.request(endpoint,key,link);
            startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(request)).addCategory(Intent.CATEGORY_BROWSABLE));
            finish();
        } catch(Exception e){fail("Could not open your private web app. No application was submitted by this app. Check your browser and pairing.");}
    }
    @Override protected void onSaveInstanceState(Bundle out){out.putBoolean("dispatched",dispatched);super.onSaveInstanceState(out);}
    private void fail(String msg){new AlertDialog.Builder(this).setTitle("LinkedIn Applyer").setMessage(msg).setPositiveButton("OK",(d,w)->finish()).setOnCancelListener(d->finish()).show();}
}
