package com.todosastext.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

/** Device QA receiver: previews the actual email intent without sending a message. */
public final class EmailPreviewActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        TextView preview=new TextView(this);
        preview.setText("Test email preview\nSubject: "+getIntent().getStringExtra(Intent.EXTRA_SUBJECT)
                +"\n\n"+getIntent().getStringExtra(Intent.EXTRA_TEXT));
        preview.setTextIsSelectable(true); preview.setTextSize(16); setContentView(preview);
    }
}
