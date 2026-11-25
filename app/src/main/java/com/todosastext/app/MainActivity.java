package com.todosastext.app;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.io.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private static final int INK=0xff252b29, MUTED=0xff727970, PAPER=0xfff7f6f2, GREEN=0xff246550, PURPLE=0xff282534;
    private NoteStore store;
    private long selected=-1;
    private FrameLayout root;
    private LinearLayout page, timeline, drawer;
    private ScrollView scroll;
    private EditText editor;
    private TextView title, savedLabel;
    private Button cleanButton;
    private final Set<Long> collapsed=new HashSet<>();
    private View scrim;
    private boolean loading, busy, drawerOpen;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable autosave=()->save();
    private final java.util.concurrent.ExecutorService io=Executors.newSingleThreadExecutor();

    @Override public void onCreate(Bundle state) {
        super.onCreate(state); store=new NoteStore(this);
        selected=state==null ? -1 : state.getLong("selected",-1);
        if(state!=null) { long[] ids=state.getLongArray("collapsed"); if(ids!=null)for(long id:ids)collapsed.add(id); }
        build(); refresh(true);
    }
    @Override protected void onResume() {
        super.onResume();
        if(store!=null && !busy) {
            save(); int count=store.dailySweep();
            if(count>0) { refresh(true); toast("Daily clean-up complete · "+count+" lists"); }
        }
    }
    @Override protected void onPause() { save(); super.onPause(); }
    @Override protected void onSaveInstanceState(Bundle state) {
        save(); state.putLong("selected",selected);
        long[] ids=new long[collapsed.size()]; int i=0; for(long id:collapsed)ids[i++]=id;
        state.putLongArray("collapsed",ids); super.onSaveInstanceState(state);
    }
    private boolean newestFirst() { return store.setting("newest_first","0").equals("1"); }
    @Override protected void onDestroy() {
        handler.removeCallbacks(autosave); io.shutdown();
        // The transfer owns the store until it finishes, including across a rotation.
        if(!busy) store.close();
        super.onDestroy();
    }
    private int dp(int n) { return Math.round(n*getResources().getDisplayMetrics().density); }
    private LinearLayout column() { LinearLayout v=new LinearLayout(this); v.setOrientation(LinearLayout.VERTICAL); return v; }
    private TextView text(String s,int size,int color) { TextView v=new TextView(this); v.setText(s); v.setTextSize(size); v.setTextColor(color); return v; }
    private void pad(View v,int h,int vertical) { v.setPadding(dp(h),dp(vertical),dp(h),dp(vertical)); }
    private GradientDrawable shape(int color,int stroke,int radius) { GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); if(stroke!=0)d.setStroke(dp(1),stroke); return d; }
    private Button button(String label,boolean primary,Runnable action) {
        Button b=new Button(this); b.setText(label); b.setTextSize(14); b.setAllCaps(false); b.setTextColor(primary?Color.WHITE:INK);
        LinearLayout.LayoutParams spacing=new LinearLayout.LayoutParams(-1,-2);
        spacing.setMargins(0,dp(6),0,dp(6)); b.setLayoutParams(spacing);
        b.setMinHeight(dp(48)); b.setMinimumWidth(0); pad(b,14,0);
        // Theme elevation shadows get clipped by the tightly stacked dashboard rows.
        // Keep buttons flat, with press feedback bounded to the rounded outline.
        b.setStateListAnimator(null); b.setElevation(0); b.setTranslationZ(0);
        b.setBackgroundTintList(null);
        b.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(primary?0x26ffffff:0x18246550),
                shape(primary?GREEN:Color.WHITE,primary?0:0xffdcded6,12),
                shape(Color.WHITE,0,12)));
        b.setOnClickListener(v->{if(!busy) action.run();}); return b;
    }
    private void build() {
        root=new FrameLayout(this); root.setBackgroundColor(PAPER); setContentView(root);
        root.setOnApplyWindowInsetsListener((v,insets)->{
            if(Build.VERSION.SDK_INT>=30) {
                android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.ime());
                v.setPadding(bars.left,bars.top,bars.right,bars.bottom);
            } else v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets;
        });
        page=column(); root.addView(page,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout header=new LinearLayout(this); header.setGravity(Gravity.CENTER_VERTICAL); pad(header,16,12);
        Button menu=button("☰",false,()->toggleDrawer()); menu.setContentDescription("Open lists"); header.addView(menu,new LinearLayout.LayoutParams(dp(48),dp(48)));
        LinearLayout labels=column(); pad(labels,14,0);
        TextView app=text("TODOS AS TEXT",10,MUTED); app.setLetterSpacing(.13f); labels.addView(app);
        title=text("Your lists",21,INK); title.setTypeface(null,Typeface.BOLD); title.setMaxLines(1); title.setEllipsize(TextUtils.TruncateAt.END); labels.addView(title);
        header.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
        Button more=button("⋮",false,()->showMenu()); more.setContentDescription("List and backup settings"); header.addView(more,new LinearLayout.LayoutParams(dp(48),dp(48))); page.addView(header);
        View line=new View(this); line.setBackgroundColor(0xffe4e5dd); page.addView(line,new LinearLayout.LayoutParams(-1,dp(1)));
        scroll=new ScrollView(this); scroll.setFillViewport(true);
        scroll.addOnLayoutChangeListener((v,l,t,r,b,oldL,oldT,oldR,oldB)->{
            if(b-t<oldB-oldT && editor!=null && editor.hasFocus())
                scroll.post(()->scrollToCurrent());
        });
        timeline=column(); pad(timeline,20,20); scroll.addView(timeline); page.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout footer=column(); pad(footer,20,12);
        savedLabel=text("Edits save automatically on this device",11,MUTED); footer.addView(savedLabel);
        LinearLayout actions=new LinearLayout(this); actions.setPadding(0,dp(10),0,0);
        Button snapshot=button("Snapshot",false,()->advance(false)); cleanButton=button("✦  Clean Up",true,()->advance(true));
        LinearLayout.LayoutParams left=new LinearLayout.LayoutParams(0,dp(50),1); left.setMarginEnd(dp(10)); actions.addView(snapshot,left); actions.addView(cleanButton,new LinearLayout.LayoutParams(0,dp(50),1)); footer.addView(actions); page.addView(footer);
        scrim=new View(this); scrim.setBackgroundColor(0x77000000); scrim.setOnClickListener(v->toggleDrawer()); root.addView(scrim,new FrameLayout.LayoutParams(-1,-1));
        drawer=column(); drawer.setBackgroundColor(PURPLE); pad(drawer,20,24);
        FrameLayout.LayoutParams drawerParams=new FrameLayout.LayoutParams(Math.min(dp(310),getResources().getDisplayMetrics().widthPixels-dp(48)),-1,Gravity.START); root.addView(drawer,drawerParams);
        scrim.setVisibility(View.GONE); drawer.setVisibility(View.GONE);
    }
    private void refresh(boolean bottom) {
        loading=true; editor=null;
        List<NoteStore.Channel> lists=store.channels();
        NoteStore.Channel active=null; for(NoteStore.Channel c:lists) if(c.id==selected) active=c;
        if(active==null) selected=-1;
        timeline.removeAllViews();
        cleanButton.setText(selected==-1?"✦  Clean All":"✦  Clean Up");
        if(active==null && !lists.isEmpty()) {
            title.setText("Dashboard"); addDashboard(lists);
        } else if(active==null) {
            selected=-1; title.setText("Dashboard");
            addDashboard(lists);
            TextView mark=text("−",64,GREEN); timeline.addView(mark);
            TextView intro=text("A little less noise.\nA little more done.",30,INK); intro.setTypeface(null,Typeface.BOLD); timeline.addView(intro);
            TextView copy=text("Your lists, in your own words. Write freely, keep a history, and start fresh whenever you need.",16,MUTED); pad(copy,0,20); timeline.addView(copy);
            timeline.addView(button("+  Create your first list",true,()->newList()));
            TextView guide=text("-  something to do\n    -  a smaller step\nx  something finished\no  something canceled",15,INK); guide.setTypeface(Typeface.MONOSPACE); pad(guide,0,28); timeline.addView(guide);
        } else {
            title.setText("# "+active.name);
            List<NoteStore.Version> versions=store.versions(selected);
            if(newestFirst()) Collections.reverse(versions);
            TextView intro=text(versions.size()==1?"THE BEGINNING OF THIS LIST":"YOUR LIST, THROUGH TIME",10,MUTED); intro.setLetterSpacing(.1f); timeline.addView(intro);
            for(NoteStore.Version version:versions) addVersion(version);
        }
        store.putSetting("selected",""+selected); rebuildDrawer(lists); loading=false;
        savedLabel.setText(selected==-1?"Read-only overview · actions apply to all lists":"Edits save automatically on this device");
        if(bottom) scroll.post(()->scroll.fullScroll(selected==-1 || newestFirst()?View.FOCUS_UP:View.FOCUS_DOWN));
    }
    private void scrollToCurrent() {
        if(editor!=null) scroll.fullScroll(newestFirst()?View.FOCUS_UP:View.FOCUS_DOWN);
    }
    private void addDashboard(List<NoteStore.Channel> lists) {
        Map<Long,NoteStore.Version> heads=new HashMap<>();
        for(NoteStore.Version v:store.currentNotes())heads.put(v.channel,v);
        StringBuilder top=new StringBuilder();
        for(NoteStore.Channel c:lists) {
            NoteStore.Version head=heads.get(c.id); if(head==null)continue;
            String items=TopItems.from(head.text);
            if(!items.isEmpty()) { if(top.length()>0)top.append("\n\n"); top.append("# ").append(c.name).append('\n').append(items); }
        }
        TextView heading=text("Top Items",24,INK); heading.setTypeface(null,Typeface.BOLD); timeline.addView(heading);
        TextView hint=text("The first two pending tasks from each list, in text order.",12,MUTED); pad(hint,0,8); timeline.addView(hint);
        String summary=top.toString();
        timeline.addView(readOnlyBody(summary.isEmpty()?"No pending tasks.":summary,0xffe4eee6));
        timeline.addView(button("Email Top Items",false,()->email("Top Items",summary)));
        for(NoteStore.Channel c:lists) {
            NoteStore.Version head=heads.get(c.id); if(head==null)continue;
            LinearLayout card=column(); pad(card,0,12);
            Button toggle=button((collapsed.contains(c.id)?"▸  ":"▾  ")+c.name,false,()->{});
            toggle.setGravity(Gravity.START|Gravity.CENTER_VERTICAL); card.addView(toggle);
            LinearLayout details=column(); details.addView(readOnlyBody(head.text.isEmpty()?"Empty note":head.text,Color.WHITE));
            LinearLayout actions=new LinearLayout(this);
            pad(actions,0,6);
            actions.addView(button("Open list",false,()->openList(c.id)),new LinearLayout.LayoutParams(0,-2,1));
            actions.addView(button("Email note",false,()->email(c.name,head.text)),new LinearLayout.LayoutParams(0,-2,1));
            details.addView(actions); card.addView(details);
            details.setVisibility(collapsed.contains(c.id)?View.GONE:View.VISIBLE);
            toggle.setOnClickListener(v->{
                if(busy)return;
                if(!collapsed.remove(c.id))collapsed.add(c.id);
                details.setVisibility(collapsed.contains(c.id)?View.GONE:View.VISIBLE);
                toggle.setText((collapsed.contains(c.id)?"▸  ":"▾  ")+c.name);
                toggle.setContentDescription(c.name+(collapsed.contains(c.id)?", collapsed":", expanded"));
            });
            toggle.setContentDescription(c.name+(collapsed.contains(c.id)?", collapsed":", expanded"));
            timeline.addView(card);
        }
    }
    private TextView readOnlyBody(String value,int color) {
        TextView body=text(value,15,INK); body.setTypeface(Typeface.MONOSPACE); body.setTextIsSelectable(true);
        pad(body,16,16); body.setBackground(shape(color,0,14)); return body;
    }
    private void openList(long id) { save(); selected=id; hideKeyboard(); closeDrawer(); refresh(true); }
    private String listName(long id) { for(NoteStore.Channel c:store.channels())if(c.id==id)return c.name; return "Todos as Text"; }
    private void email(String listName,String body) {
        Intent intent=new Intent(Intent.ACTION_SENDTO,android.net.Uri.parse("mailto:"));
        intent.putExtra(Intent.EXTRA_SUBJECT,listName+" todos - "+LocalDate.now()); intent.putExtra(Intent.EXTRA_TEXT,body);
        try { startActivity(intent); } catch(ActivityNotFoundException e) { toast("Install or configure an email app to email a note."); }
    }
    private void addVersion(NoteStore.Version version) {
        LinearLayout block=column(); block.setPadding(0,dp(22),0,0);
        LinearLayout byline=new LinearLayout(this); byline.setGravity(Gravity.CENTER_VERTICAL);
        TextView avatar=text(version.current?"T":"↳",14,version.current?GREEN:MUTED); avatar.setGravity(Gravity.CENTER); avatar.setTypeface(null,Typeface.BOLD); avatar.setBackground(shape(version.current?0xffdcebe2:0xffe9e9e2,0,10)); byline.addView(avatar,new LinearLayout.LayoutParams(dp(32),dp(32)));
        LinearLayout meta=column(); pad(meta,10,0);
        TextView label=text(version.current?"Current note":version.reason,13,INK); label.setTypeface(null,Typeface.BOLD); meta.addView(label);
        long time=version.current?version.created:version.captured;
        meta.addView(text(DateTimeFormatter.ofPattern("MMM d, yyyy · h:mm a",Locale.getDefault()).format(Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()))+(version.current?" · editable":" · saved snapshot"),11,MUTED));
        byline.addView(meta); block.addView(byline);
        LinearLayout.LayoutParams bodyParams=new LinearLayout.LayoutParams(-1,-2); bodyParams.topMargin=dp(10);
        if(version.current) {
            editor=new EditText(this); editor.setText(version.text); editor.setTextSize(16); editor.setTextColor(INK); editor.setTypeface(Typeface.MONOSPACE);
            editor.setGravity(Gravity.TOP|Gravity.START); editor.setMinLines(9); editor.setHint("- Write something to do\n    - Add a smaller step\n\nx Finished? Change - to x\no Canceled? Change - to o"); editor.setHintTextColor(0xff969e94);
            editor.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            editor.setTypeface(Typeface.MONOSPACE);
            editor.setBackground(shape(Color.WHITE,0xffd8dfd5,14)); pad(editor,16,16);
            editor.setContentDescription("Current note, free text editor"); editor.setSaveEnabled(false);
            editor.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence s,int st,int count,int after) {}
                public void onTextChanged(CharSequence s,int start,int before,int count) { if(!loading) { savedLabel.setText("Saving…"); handler.removeCallbacks(autosave); handler.postDelayed(autosave,300); } }
                public void afterTextChanged(Editable e) {}
            }); block.addView(editor,bodyParams);
        } else {
            TextView body=text(version.text.isEmpty()?"Empty note":version.text,15,version.text.isEmpty()?MUTED:INK); body.setTypeface(Typeface.MONOSPACE); body.setTextIsSelectable(true); pad(body,16,16); body.setBackground(shape(0xffefefe9,0,14)); block.addView(body,bodyParams);
        }
        block.addView(button("Email note",false,()->{
            save(); email(listName(version.channel),version.current && editor!=null?editor.getText().toString():version.text);
        }));
        timeline.addView(block);
    }
    private void save() {
        handler.removeCallbacks(autosave);
        if(editor!=null && !loading && !busy && selected!=-1) { store.save(selected,editor.getText().toString()); savedLabel.setText("Saved on this device · plain text, always"); }
    }
    private void advance(boolean clean) {
        if(selected==-1) {
            save(); int count=store.snapshotAll(clean); hideKeyboard(); refresh(true);
            toast(count==0?"No lists yet":(clean?"Cleaned ":"Snapshotted ")+count+" lists. History preserved."); return;
        }
        save(); store.snapshot(selected,clean); hideKeyboard(); refresh(true); toast(clean?"Fresh note ready. Previous note saved in history.":"Snapshot saved. Keep writing in the new copy.");
    }
    private void newList() {
        EditText input=new EditText(this); input.setSingleLine(); input.setHint("Name (optional)"); pad(input,24,12);
        new AlertDialog.Builder(this).setTitle("A new text list").setMessage("Leave the name blank to use today’s date + Untitled.").setView(input).setNegativeButton("Cancel",null).setPositiveButton("Create",(d,w)->{
            save(); selected=store.createChannel(input.getText().toString()); closeDrawer(); refresh(true); if(editor!=null)editor.requestFocus();
        }).show();
    }
    private void rebuildDrawer(List<NoteStore.Channel> lists) {
        drawer.removeAllViews();
        TextView brand=text("Todos as Text",23,Color.WHITE); brand.setTypeface(null,Typeface.BOLD); drawer.addView(brand);
        TextView subtitle=text("Room for what’s next.",13,0xffbdb6cd); pad(subtitle,0,8); drawer.addView(subtitle);
        TextView home=text("⌂   Dashboard",16,Color.WHITE); pad(home,12,15);
        if(selected==-1)home.setBackground(shape(0xff494354,0,10));
        home.setOnClickListener(v->{if(!busy)openList(-1);}); drawer.addView(home);
        LinearLayout top=new LinearLayout(this); top.setGravity(Gravity.CENTER_VERTICAL); pad(top,0,18);
        TextView caption=text("YOUR LISTS",11,0xffbdb6cd); caption.setLetterSpacing(.12f); top.addView(caption,new LinearLayout.LayoutParams(0,-2,1));
        Button close=button("‹",false,()->closeDrawer()); close.setContentDescription("Close lists"); top.addView(close,new LinearLayout.LayoutParams(dp(44),dp(44))); drawer.addView(top);
        ScrollView channelScroll=new ScrollView(this); LinearLayout channelList=column(); channelScroll.addView(channelList);
        for(NoteStore.Channel c:lists) {
            TextView row=text("#   "+c.name,16,Color.WHITE); pad(row,12,15); row.setMaxLines(2); row.setEllipsize(TextUtils.TruncateAt.END); if(c.id==selected) row.setBackground(shape(0xff494354,0,10));
            row.setOnClickListener(v->{ if(busy)return; save(); selected=c.id; hideKeyboard(); closeDrawer(); refresh(true); }); channelList.addView(row);
        }
        drawer.addView(channelScroll,new LinearLayout.LayoutParams(-1,0,1));
        drawer.addView(button("+  New list",true,()->newList()));
        TextView local=text("LOCAL FIRST. YOUR WORDS STAY YOURS.",9,0xffbdb6cd); pad(local,0,20); drawer.addView(local);
    }
    private void toggleDrawer() { drawerOpen=!drawerOpen; drawer.setVisibility(drawerOpen?View.VISIBLE:View.GONE); scrim.setVisibility(drawerOpen?View.VISIBLE:View.GONE); if(drawerOpen)hideKeyboard(); }
    private void closeDrawer() { drawerOpen=false; drawer.setVisibility(View.GONE); scrim.setVisibility(View.GONE); }
    @Override public void onBackPressed() { if(busy)return; if(drawerOpen)closeDrawer(); else super.onBackPressed(); }
    private void showMenu() {
        String[] entries={selected==-1?"New list":"Rename list","Automatic clean-up: "+(store.setting("auto","0").equals("1")?"on":"off"),"Export SQLite backup","Import SQLite backup","How it works","History order: newest at the "+(newestFirst()?"top":"bottom")};
        new AlertDialog.Builder(this).setTitle("Your workspace").setItems(entries,(d,which)->{
            if(which==0)rename();
            if(which==1)autoSettings();
            if(which==5)new AlertDialog.Builder(this).setTitle("History order").setSingleChoiceItems(new String[]{"Newest at the top","Newest at the bottom"},newestFirst()?0:1,(dialog,choice)->{
                save(); store.putSetting("newest_first",choice==0?"1":"0"); dialog.dismiss(); refresh(true);
            }).setNegativeButton("Cancel",null).show();
            if(which==2) { save(); Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/octet-stream").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"todos-as-text-"+LocalDate.now()+".sqlite"); launchPicker(intent,20); }
            if(which==3) new AlertDialog.Builder(this).setTitle("Replace this workspace?").setMessage("Import replaces all lists and history on this device. Export a backup first if you want to keep them. The incoming file is validated before anything changes.").setNegativeButton("Cancel",null).setPositiveButton("Choose backup",(a,b)->{save(); launchPicker(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),21);}).show();
            if(which==4)new AlertDialog.Builder(this).setTitle("Just text. With a past.").setMessage("- task to do\n    - indented subtask\nx finished task\no canceled task\n\nMarkers must be followed by a space or end of line. Clean Up removes x/o lines and their indented children. Other text and blank lines stay as written.\n\nEdits save automatically. Clean Up and Snapshot freeze the current note and create a new editable copy. History is read-only.\n\nAutomatic clean-up runs once per local calendar day when the app is opened or brought to the foreground, across every list. Enabling it starts a sweep now.\n\nBackups contain all list names, current notes, and history. The automatic clean-up preference stays on this device.").setPositiveButton("Got it",null).show();
        }).show();
    }
    private void launchPicker(Intent intent,int request) { try { startActivityForResult(intent,request); } catch(ActivityNotFoundException e) { toast("No file picker is available on this device."); } }
    private void rename() {
        if(selected==-1) { newList(); return; }
        EditText input=new EditText(this); input.setSingleLine(); for(NoteStore.Channel c:store.channels())if(c.id==selected)input.setText(c.name); pad(input,24,12);
        new AlertDialog.Builder(this).setTitle("Rename list").setView(input).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{ save(); store.rename(selected,input.getText().toString()); refresh(false); }).show();
    }
    private void autoSettings() {
        boolean enabled=store.setting("auto","0").equals("1");
        new AlertDialog.Builder(this).setTitle("Automatic clean-up").setMessage("Once each day, the first time you open or return to the app, every list gets a fresh note. Past notes remain in history. Turning this on runs today’s sweep now.").setNegativeButton("Cancel",null).setPositiveButton(enabled?"Turn off":"Turn on",(d,w)->{
            save(); store.putSetting("auto",enabled?"0":"1"); int count=store.dailySweep(); refresh(count>0); toast(enabled?"Automatic clean-up off":"Automatic clean-up on");
        }).show();
    }
    @Override protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data);
        if(result!=RESULT_OK || data==null || data.getData()==null || (request!=20 && request!=21))return;
        save(); busy=true; setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LOCKED); editorEnabled(false); savedLabel.setText(request==20?"Exporting backup…":"Validating and importing…");
        android.net.Uri uri=data.getData();
        io.execute(()->{
            String error=null;
            try {
                if(request==20)try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")) { if(out==null)throw new IOException("Cannot open destination"); store.exportTo(out); }
                else try(InputStream in=getContentResolver().openInputStream(uri)) { if(in==null)throw new IOException("Cannot open backup"); store.importFrom(in); }
            } catch(Exception e) { error=e.getMessage()==null?"The file could not be read or written.":e.getMessage(); }
            final String message=error;
            runOnUiThread(()->{
                busy=false;
                if(isDestroyed()) { store.close(); return; }
                editorEnabled(true); setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
                if(message!=null) { savedLabel.setText("File operation failed · your lists are still here"); new AlertDialog.Builder(this).setTitle(request==20?"Export failed":"Import failed").setMessage(message).setPositiveButton("OK",null).show(); }
                else { if(request==21) { selected=-1; refresh(true); } savedLabel.setText("Saved on this device"); toast(request==20?"SQLite backup exported":"Workspace imported"); }
            });
        });
    }
    private void editorEnabled(boolean enabled) { if(editor!=null)editor.setEnabled(enabled); page.setAlpha(enabled?1f:.6f); }
    private void hideKeyboard() { ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(root.getWindowToken(),0); if(editor!=null)editor.clearFocus(); }
    private void toast(String message) { Toast.makeText(this,message,Toast.LENGTH_LONG).show(); }
}
