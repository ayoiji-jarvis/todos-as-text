package com.todosastext.app;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.RippleDrawable;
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
import java.util.function.Consumer;

public final class MainActivity extends Activity {
    private static final int INK=0xff252b29, MUTED=0xff727970, PAPER=0xfff7f6f2, GREEN=0xff246550, PURPLE=0xff282534;
    private NoteStore store;
    private long selected=-1;
    private FrameLayout root;
    private LinearLayout page, timeline, drawer;
    private ScrollView scroll;
    private HorizontalScrollView toolbarStrip;
    private EditText editor;
    private TextView title, savedLabel;
    private Button cleanButton;
    private View scrim;
    private boolean loading, busy, drawerOpen, dirty;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable autosave=()->save();
    private final java.util.concurrent.ExecutorService io=Executors.newSingleThreadExecutor();

    @Override public void onCreate(Bundle state) {
        super.onCreate(state); store=new NoteStore(this);
        selected=state==null ? -1 : state.getLong("selected",-1);
        build(); refresh(true);
    }
    @Override protected void onResume() {
        super.onResume();
        if(store!=null && !busy) {
            store.resetTodayIfDue(ZonedDateTime.now());
            int count=store.dailySweep();
            if(count>0 || selected==NoteStore.TODAY) refresh(true);
            else if (selected == -1) refresh(false);
            if(count>0) toast("Daily clean-up complete · "+count+" lists");
        }
    }
    @Override protected void onPause() { save(); super.onPause(); }
    @Override protected void onSaveInstanceState(Bundle state) {
        save(); state.putLong("selected",selected);
        super.onSaveInstanceState(state);
    }
    private boolean newestFirst() { return store.setting("newest_first","0").equals("1"); }
    private boolean historyHidden() { return store.setting("hide_history", "0").equals("1"); }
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
        toolbarStrip = new HorizontalScrollView(this);
        toolbarStrip.setHorizontalScrollBarEnabled(false);
        LinearLayout.LayoutParams toolbarParams = new LinearLayout.LayoutParams(-1, -2);
        toolbarParams.setMargins(dp(20), 0, dp(20), 0);
        page.addView(toolbarStrip, toolbarParams);
        scroll=new ScrollView(this); scroll.setFillViewport(true);
        scroll.addOnLayoutChangeListener((v,l,t,r,b,oldL,oldT,oldR,oldB)->{
            if(b-t<oldB-oldT && editor!=null && editor.hasFocus())
                scroll.post(() -> {
                    if (editor != null && editor.hasFocus() && editor.getSelectionEnd() >= 0)
                        editor.bringPointIntoView(editor.getSelectionEnd());
                });
        });
        timeline=column(); pad(timeline,20,20); scroll.addView(timeline); page.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout footer=column(); pad(footer,20,12);
        savedLabel=text("Edits save automatically on this device",11,MUTED); footer.addView(savedLabel);
        LinearLayout actions=new LinearLayout(this); actions.setPadding(0,dp(10),0,0);
        Button snapshot=button("Snapshot",false,()->advance(false)); cleanButton=button("✦  Clean Up",true,()->advance(true));
        LinearLayout.LayoutParams left=new LinearLayout.LayoutParams(0,dp(50),1); left.setMarginEnd(dp(18)); actions.addView(snapshot,left); actions.addView(cleanButton,new LinearLayout.LayoutParams(0,dp(50),1)); footer.addView(actions); page.addView(footer);
        scrim=new View(this); scrim.setBackgroundColor(0x77000000); scrim.setOnClickListener(v->toggleDrawer()); root.addView(scrim,new FrameLayout.LayoutParams(-1,-1));
        drawer=column(); drawer.setBackgroundColor(PURPLE); pad(drawer,20,24);
        FrameLayout.LayoutParams drawerParams=new FrameLayout.LayoutParams(Math.min(dp(310),getResources().getDisplayMetrics().widthPixels-dp(48)),-1,Gravity.START); root.addView(drawer,drawerParams);
        scrim.setVisibility(View.GONE); drawer.setVisibility(View.GONE);
    }
    private void refresh(boolean bottom) {
        loading=true; editor=null; dirty=false;
        List<NoteStore.Channel> lists=store.channels();
        NoteStore.Channel active=null; for(NoteStore.Channel c:lists) if(c.id==selected) active=c;
        if(active==null && selected!=NoteStore.TODAY) selected=-1;
        timeline.removeAllViews();
        toolbarStrip.removeAllViews();
        toolbarStrip.setVisibility(selected == -1 ? View.GONE : View.VISIBLE);
        cleanButton.setText(selected==-1?"✦  Clean All":"✦  Clean Up");
        if(selected==-1) {
            title.setText("Dashboard");
            addDashboard(lists);
            if(lists.isEmpty()) timeline.addView(button("+  New list",true,this::newList));
        } else {
            title.setText(selected==NoteStore.TODAY ? "Today" : "# "+active.name);
            addListTimeline();
            toolbarStrip.addView(noteToolbar(editor));
            toolbarStrip.scrollTo(0, 0);
        }
        store.putSetting("selected",""+selected); if(drawerOpen) rebuildDrawer(lists); loading=false;
        savedLabel.setText(selected==-1?"Read-only overview · actions apply to active lists":"Edits save automatically on this device");
        if(bottom) scroll.post(()->scroll.fullScroll(selected==-1 || newestFirst()?View.FOCUS_UP:View.FOCUS_DOWN));
    }
    private void addListTimeline() {
        if (historyHidden()) {
            addVersion(store.currentVersion(selected));
            TextView notice = text(getString(R.string.history_hidden_message), 14, INK);
            timeline.addView(notice, newestFirst() ? 1 : 0);
            return;
        }
        List<NoteStore.Version> versions = store.versions(selected);
        if (newestFirst()) Collections.reverse(versions);
        TextView intro = text(versions.size() == 1 ? "THE BEGINNING OF THIS LIST" : "YOUR LIST, THROUGH TIME", 10, MUTED);
        intro.setLetterSpacing(.1f);
        timeline.addView(intro);
        for (NoteStore.Version version : versions) addVersion(version);
    }
    private void addDashboard(List<NoteStore.Channel> lists) {
        Map<Long,NoteStore.Version> heads=new HashMap<>();
        for(NoteStore.Version v:store.currentNotes())heads.put(v.channel,v);
        StringBuilder top=new StringBuilder(), critical=new StringBuilder();
        int limit=topLimit();
        for(NoteStore.Channel list:lists) {
            NoteStore.Version head=heads.get(list.id);
            if(head==null) continue;
            TopItems.Summary items=TopItems.summarize(head.text,limit);
            appendList(critical,list.name,items.critical);
            appendList(top,list.name,items.top);
        }
        dashboardSection("Today", "dashboard_today_open", true, content -> {
            String today = store.currentVersion(NoteStore.TODAY).text;
            content.addView(readOnlyBody(today.isEmpty() ? "Today is empty." : today, 0xffe4eee6));
        });
        addSummary("Critical Todos", "dashboard_critical_open", critical.toString(), "No critical tasks.");
        addSummary("Top Items", "dashboard_top_open", top.toString(), "No pending tasks.");
        dashboardSection("All lists", "dashboard_lists_open", false, content -> {
            if (lists.isEmpty()) content.addView(text("No active lists.", 15, MUTED));
            for (NoteStore.Channel list : lists) {
                Button open = button(list.name, false, () -> openList(list.id));
                open.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                content.addView(open);
                String note = heads.get(list.id).text;
                content.addView(readOnlyBody(note.isEmpty() ? "Empty note" : note, Color.WHITE));
            }
        });
    }
    private int topLimit() {
        return Integer.parseInt(store.setting("top_limit","2"));
    }
    private void appendList(StringBuilder summary,String name,String items) {
        if(items.isEmpty()) return;
        if(summary.length()>0) summary.append("\n\n");
        summary.append("# ").append(name).append('\n').append(items);
    }
    private void addSummary(String name, String key, String body, String emptyMessage) {
        dashboardSection(name, key, true, content -> {
            content.addView(readOnlyBody(body.isEmpty() ? emptyMessage : body, 0xffe4eee6));
            content.addView(button("Email " + name, false, () -> email(name, body)));
        });
    }

    private void dashboardSection(String name, String key, boolean openByDefault, Consumer<LinearLayout> fill) {
        Button heading = new Button(this, null, android.R.attr.borderlessButtonStyle);
        heading.setTextSize(22);
        heading.setTextColor(INK);
        heading.setAllCaps(false);
        heading.setTypeface(null, Typeface.BOLD);
        heading.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        heading.setMinHeight(dp(48));
        pad(heading, 0, 6);
        timeline.addView(heading);
        LinearLayout content = column();
        timeline.addView(content);
        boolean expanded = store.setting(key, openByDefault ? "1" : "0").equals("1");
        showDashboardSection(heading, name, content, expanded, fill);
        heading.setOnClickListener(v -> {
            if (busy) return;
            boolean open = content.getVisibility() != View.VISIBLE;
            store.putSetting(key, open ? "1" : "0");
            showDashboardSection(heading, name, content, open, fill);
        });
    }

    private void showDashboardSection(Button heading, String name, LinearLayout content, boolean open,
                                      Consumer<LinearLayout> fill) {
        if (open && content.getChildCount() == 0) fill.accept(content);
        content.setVisibility(open ? View.VISIBLE : View.GONE);
        heading.setText(getString(open ? R.string.section_open : R.string.section_closed, name));
        heading.setContentDescription(getString(open ? R.string.collapse_section : R.string.expand_section, name));
    }
    private TextView readOnlyBody(String value,int color) {
        TextView body=text(value,15,INK); body.setTypeface(Typeface.MONOSPACE); body.setTextIsSelectable(true);
        pad(body,16,16); body.setBackground(shape(color,0,14)); return body;
    }
    private void openList(long id) { save(); selected=id; hideKeyboard(); closeDrawer(); refresh(true); }
    private String listName(long id) { if(id==NoteStore.TODAY)return "Today"; for(NoteStore.Channel c:store.channels())if(c.id==id)return c.name; return "Todos as Text"; }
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
                public void onTextChanged(CharSequence s,int start,int before,int count) { if(!loading) { dirty=true; savedLabel.setText("Saving…"); handler.removeCallbacks(autosave); handler.postDelayed(autosave,300); } }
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
    private LinearLayout noteToolbar(EditText note) {
        LinearLayout tools = new LinearLayout(this);
        tools.setBaselineAligned(false);
        // The visible strip is slimmer than its full-height tap targets.
        tools.setBackground(new InsetDrawable(shape(0xffe8ede7, 0xffd5dcd4, 10), 0, dp(6), 0, dp(6)));
        tools.setPadding(0, 0, 0, 0);
        GradientDrawable divider = shape(0xffcbd4cb, 0, 0);
        divider.setSize(dp(1), dp(16));
        tools.setDividerDrawable(divider);
        tools.setShowDividers(LinearLayout.SHOW_DIVIDER_MIDDLE);
        tools.setDividerPadding(dp(16));

        tools.addView(toolbarAction("p0", "Insert p0 marker at cursor", INK, 14, () -> {
            int cursor = note.getSelectionEnd();
            if (cursor < 0) return;
            note.requestFocus();
            note.getText().insert(cursor, "[p0]");
            note.setSelection(cursor + 4);
        }));
        tools.addView(toolbarAction("✔", "Mark task done", GREEN, 19, () -> markTask(note, 'x')));
        tools.addView(toolbarAction("✖", "Mark task canceled", 0xffb3261e, 21, () -> markTask(note, 'o')));
        tools.addView(toolbarAction("↑", "Move task up", INK, 21, () -> moveTask(note, true)));
        tools.addView(toolbarAction("↓", "Move task down", INK, 21, () -> moveTask(note, false)));
        if (selected != NoteStore.TODAY) {
            Button today = toolbarAction("Do Today", "Do Today", INK, 14, () -> {
                String block = TaskLine.blockAt(note.getText().toString(), note.getSelectionEnd());
                if (block.isEmpty()) { toast("Place the cursor on a task"); return; }
                store.appendToToday(block);
                toast("Copied to Today");
            });
            today.setLayoutParams(new LinearLayout.LayoutParams(-2, dp(48)));
            pad(today, 12, 0);
            tools.addView(today);
        }
        return tools;
    }

    private Button toolbarAction(String label, String description, int color, int size, Runnable action) {
        Button button = new Button(this, null, android.R.attr.borderlessButtonStyle);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextColor(color);
        button.setTextSize(size);
        button.setContentDescription(description);
        button.setGravity(Gravity.CENTER);
        button.setStateListAnimator(null);
        button.setBackgroundTintList(null);
        InsetDrawable mask = new InsetDrawable(shape(Color.WHITE, 0, 8), dp(2), dp(7), dp(2), dp(7));
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x26246550), null, mask));
        button.setPadding(0, 0, 0, 0);
        button.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
        button.setOnClickListener(v -> { if (!busy) action.run(); });
        return button;
    }

    private void moveTask(EditText note, boolean up) {
        Editable text = note.getText();
        TaskLine.Move move = TaskLine.move(text.toString(), note.getSelectionEnd(), up);
        if (move == null) return;
        note.requestFocus();
        text.replace(move.start, move.end, move.replacement);
        note.setSelection(move.cursor);
    }

    private void markTask(EditText note, char marker) {
        Editable text = note.getText();
        int cursor = note.getSelectionEnd();
        int dash = TaskLine.pendingDash(text, cursor);
        if (dash < 0) return;
        note.requestFocus();
        text.replace(dash, dash + 1, String.valueOf(marker));
        note.setSelection(cursor);
    }
    private void save() {
        handler.removeCallbacks(autosave);
        if(dirty && editor!=null && !loading && !busy && selected!=-1) { store.save(selected,editor.getText().toString()); dirty=false; savedLabel.setText("Saved on this device · plain text, always"); }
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
        int todayCount = TopItems.summarize(store.currentVersion(NoteStore.TODAY).text, 1).pendingCount;
        TextView today = text("Today (" + todayCount + ")", 16, Color.WHITE);
        pad(today, 12, 15);
        if (selected == NoteStore.TODAY) today.setBackground(shape(0xff494354,0,10));
        today.setFocusable(true);
        today.setOnClickListener(v -> { if (!busy) openList(NoteStore.TODAY); });
        drawer.addView(today);
        TextView search = text(getString(R.string.search), 16, Color.WHITE);
        pad(search, 12, 15);
        search.setFocusable(true);
        search.setOnClickListener(v -> {
            if (busy) return;
            save();
            closeDrawer();
            startActivity(new Intent(this, SearchActivity.class));
        });
        drawer.addView(search);
        LinearLayout top=new LinearLayout(this); top.setGravity(Gravity.CENTER_VERTICAL); pad(top,0,18);
        TextView caption=text("YOUR LISTS",11,0xffbdb6cd); caption.setLetterSpacing(.12f); top.addView(caption,new LinearLayout.LayoutParams(0,-2,1));
        Button close=button("‹",false,()->closeDrawer()); close.setContentDescription("Close lists"); top.addView(close,new LinearLayout.LayoutParams(dp(44),dp(44))); drawer.addView(top);
        ScrollView channelScroll=new ScrollView(this); channelScroll.setVerticalScrollBarEnabled(false); LinearLayout channelList=column(); channelScroll.addView(channelList);
        Map<Long,Integer> counts = new HashMap<>();
        for (NoteStore.Version head : store.currentNotes()) {
            counts.put(head.channel, TopItems.summarize(head.text, 1).pendingCount);
        }
        for(NoteStore.Channel c:lists) {
            TextView row=text("#   "+c.name+" ("+counts.getOrDefault(c.id,0)+")",16,Color.WHITE); pad(row,12,15); row.setMaxLines(2); row.setEllipsize(TextUtils.TruncateAt.END); if(c.id==selected) row.setBackground(shape(0xff494354,0,10));
            row.setTag(c.id);
            row.setOnLongClickListener(v->!busy && v.startDragAndDrop(null,new View.DragShadowBuilder(v),v,0));
            row.setOnClickListener(v->{ if(busy)return; save(); selected=c.id; hideKeyboard(); closeDrawer(); refresh(true); }); channelList.addView(row);
        }
        channelScroll.setOnDragListener((v,event)->{
            if(!(event.getLocalState() instanceof TextView)) return false;
            TextView dragged=(TextView)event.getLocalState();
            if(dragged.getParent()!=channelList) return false;
            float y=event.getY();
            switch(event.getAction()) {
                case DragEvent.ACTION_DRAG_STARTED:
                    return true;
                case DragEvent.ACTION_DRAG_LOCATION:
                    if(y<dp(40)) channelScroll.scrollBy(0,-dp(12));
                    if(y>channelScroll.getHeight()-dp(40)) channelScroll.scrollBy(0,dp(12));
                    int target=dropIndex(channelList,channelScroll.getScrollY()+y);
                    for(int i=0;i<channelList.getChildCount();i++)
                        channelList.getChildAt(i).setAlpha(i==target?.55f:1f);
                    return true;
                case DragEvent.ACTION_DROP:
                    store.moveChannel((Long)dragged.getTag(),dropIndex(channelList,channelScroll.getScrollY()+y));
                    drawer.post(()->{save(); refresh(false);});
                    return true;
                case DragEvent.ACTION_DRAG_ENDED:
                case DragEvent.ACTION_DRAG_EXITED:
                    for(int i=0;i<channelList.getChildCount();i++) channelList.getChildAt(i).setAlpha(1f);
                    return true;
                default: return true;
            }
        });
        drawer.addView(channelScroll,new LinearLayout.LayoutParams(-1,0,1));
        drawer.addView(button("+  New list",true,()->newList()));
        TextView local=text("LOCAL FIRST. YOUR WORDS STAY YOURS.",9,0xffbdb6cd); pad(local,0,20); drawer.addView(local);
    }
    private int dropIndex(LinearLayout rows,float y) {
        int last=rows.getChildCount()-1;
        for(int i=0;i<last;i++) if(y<rows.getChildAt(i).getBottom()) return i;
        return last;
    }
    private void toggleDrawer() {
        if (drawerOpen) { closeDrawer(); return; }
        save();
        rebuildDrawer(store.channels());
        hideKeyboard();
        drawerOpen=true;
        drawer.setVisibility(View.VISIBLE);
        scrim.setVisibility(View.VISIBLE);
    }
    private void closeDrawer() { drawerOpen=false; drawer.setVisibility(View.GONE); scrim.setVisibility(View.GONE); }
    @Override public void onBackPressed() { if(busy)return; if(drawerOpen)closeDrawer(); else super.onBackPressed(); }
    private void showMenu() {
        List<String> entries=new ArrayList<>(Arrays.asList(selected==-1?"New list":"Rename list","Automatic clean-up: "+(store.setting("auto","0").equals("1")?"on":"off"),"Export SQLite backup","Import SQLite backup","How it works","History order: newest at the "+(newestFirst()?"top":"bottom"),"Top Items per list: "+topLimit(),"Restore archived list"));
        if(selected==NoteStore.TODAY) entries.set(0, "New list");
        if(selected>0) entries.add("Archive list");
        CheckBox hideHistory = new CheckBox(this);
        hideHistory.setText(R.string.hide_history);
        hideHistory.setMinHeight(dp(48));
        hideHistory.setChecked(historyHidden());
        LinearLayout preferences = column();
        pad(preferences, 20, 4);
        preferences.addView(hideHistory);
        AlertDialog settings = new AlertDialog.Builder(this).setTitle(R.string.settings).setView(preferences).setItems(entries.toArray(new String[0]),(d,which)->{
            if(which==6) new AlertDialog.Builder(this).setTitle("Top Items per list")
                    .setSingleChoiceItems(new String[]{"1","2","3","4","5"},topLimit()-1,(dialog,index)->{
                        save(); store.putSetting("top_limit",Integer.toString(index+1)); dialog.dismiss(); refresh(true);
                    }).setNegativeButton("Cancel",null).show();
            if(which==7) restoreList();
            if(which==8) new AlertDialog.Builder(this).setTitle("Archive "+listName(selected)+"?")
                    .setMessage("You can restore this list and its history from the workspace menu.")
                    .setNegativeButton("Cancel",null).setPositiveButton("Archive",(dialog,w)->{
                        save(); store.setArchived(selected,true); selected=-1; refresh(true);
                    }).show();
            if(which==0)rename();
            if(which==1)autoSettings();
            if(which==5)new AlertDialog.Builder(this).setTitle("History order").setSingleChoiceItems(new String[]{"Newest at the top","Newest at the bottom"},newestFirst()?0:1,(dialog,choice)->{
                save(); store.putSetting("newest_first",choice==0?"1":"0"); dialog.dismiss(); refresh(true);
            }).setNegativeButton("Cancel",null).show();
            if(which==2) { save(); Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/octet-stream").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"todos-as-text-"+LocalDate.now()+".sqlite"); launchPicker(intent,20); }
            if(which==3) new AlertDialog.Builder(this).setTitle("Replace this workspace?").setMessage("Import replaces all lists and history on this device. Export a backup first if you want to keep them. The incoming file is validated before anything changes.").setNegativeButton("Cancel",null).setPositiveButton("Choose backup",(a,b)->{save(); launchPicker(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),21);}).show();
            if(which==4)new AlertDialog.Builder(this).setTitle("Just text. With a past.").setMessage("- task to do\n    - indented subtask\nx finished task\no canceled task\n\nUse -[p0] task or - [critical] task to flag a Critical Todo. [p1] also counts. Hold and drag a list in the drawer to reorder it.\n\nMarkers must be followed by a space or end of line. Clean Up removes x/o lines and their indented children. Other text and blank lines stay as written.\n\nEdits save automatically. Clean Up and Snapshot freeze the current note and create a new editable copy. History is read-only.\n\nAutomatic clean-up runs once per local calendar day when the app is opened or brought to the foreground, across every active list. Enabling it starts a sweep now.\n\nBackups contain all list names, current notes, and history. The automatic clean-up preference stays on this device.").setPositiveButton("Got it",null).show();
        }).show();
        hideHistory.setOnCheckedChangeListener((button, checked) -> {
            save();
            store.putSetting("hide_history", checked ? "1" : "0");
            settings.dismiss();
            refresh(true);
        });
    }
    private void restoreList() {
        List<NoteStore.Channel> archived=store.channels(true);
        if(archived.isEmpty()) {toast("No archived lists"); return;}
        String[] names=new String[archived.size()];
        for(int i=0;i<names.length;i++) names[i]=archived.get(i).name;
        new AlertDialog.Builder(this).setTitle("Restore archived list").setItems(names,(dialog,i)->{
            long id=archived.get(i).id;
            store.setArchived(id,false); openList(id);
        }).setNegativeButton("Cancel",null).show();
    }
    private void launchPicker(Intent intent,int request) { try { startActivityForResult(intent,request); } catch(ActivityNotFoundException e) { toast("No file picker is available on this device."); } }
    private void rename() {
        if(selected==-1 || selected==NoteStore.TODAY) { newList(); return; }
        EditText input=new EditText(this); input.setSingleLine(); for(NoteStore.Channel c:store.channels())if(c.id==selected)input.setText(c.name); pad(input,24,12);
        new AlertDialog.Builder(this).setTitle("Rename list").setView(input).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{ save(); store.rename(selected,input.getText().toString()); refresh(false); }).show();
    }
    private void autoSettings() {
        boolean enabled=store.setting("auto","0").equals("1");
        new AlertDialog.Builder(this).setTitle("Automatic clean-up").setMessage("Once each day, the first time you open or return to the app, every active list gets a fresh note. Past notes remain in history. Turning this on runs today’s sweep now.").setNegativeButton("Cancel",null).setPositiveButton(enabled?"Turn off":"Turn on",(d,w)->{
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
