package com.todosastext.app;

import android.app.Instrumentation;
import android.app.Activity;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import java.io.*;
import java.time.LocalDate;
import java.util.List;

/** Device-side integration checks against the real Android SQLite implementation. */
public final class StoreInstrumentation extends Instrumentation {
    @Override public void onCreate(Bundle args) { super.onCreate(args); start(); }
    @Override public void onStart() {
        Bundle result=new Bundle();
        try {
            Context context=getTargetContext();
            // Instrumentation runs against a separate test database directory.
            Context isolated=new android.content.ContextWrapper(context) {
                @Override public File getDatabasePath(String name) { File dir=new File(getCacheDir(),"store-tests"); dir.mkdirs(); return new File(dir,name); }
                @Override public SQLiteDatabase openOrCreateDatabase(String name,int mode,SQLiteDatabase.CursorFactory factory,android.database.DatabaseErrorHandler handler) {
                    return SQLiteDatabase.openOrCreateDatabase(getDatabasePath(name).getPath(),factory,handler);
                }
                @Override public SQLiteDatabase openOrCreateDatabase(String name,int mode,SQLiteDatabase.CursorFactory factory) {
                    return SQLiteDatabase.openOrCreateDatabase(getDatabasePath(name),factory);
                }
            };
            File file=isolated.getDatabasePath(NoteStore.FILE_NAME); file.delete();
            try(NoteStore store=new NoteStore(isolated)) {
                long id=store.createChannel("");
                check(store.channels().get(0).name.equals(LocalDate.now()+" Untitled"),"Default date title");
                store.save(id,"- pending\nx done\n  - child"); store.save(id,"- pending\nx done\n  - child");
                check(store.versions(id).size()==1,"Edits do not create versions");
                store.snapshot(id,true);
                List<NoteStore.Version> rows=store.versions(id);
                check(rows.size()==2 && !rows.get(0).current && rows.get(0).captured!=null,"Snapshot frozen with timestamp");
                check(rows.get(0).text.contains("x done") && rows.get(1).text.equals("- pending"),"Cleanup preserves original");
                boolean blocked=false;
                try { store.getWritableDatabase().execSQL("UPDATE versions SET body='changed' WHERE current=0"); } catch(Exception expected) { blocked=true; }
                check(blocked,"Database blocks edits to history");
                blocked=false;
                try { store.getWritableDatabase().execSQL("DELETE FROM versions WHERE current=0"); } catch(Exception expected) { blocked=true; }
                check(blocked,"Database blocks deleting history");
                store.snapshot(id,false); rows=store.versions(id);
                check(rows.size()==3 && rows.get(1).text.equals(rows.get(2).text),"Snapshot copies text exactly");
                long second=store.createChannel("Another"); store.save(second,"o canceled\n- stay");
                check(store.dailySweep()==0,"Daily sweep disabled by default");
                store.putSetting("auto","1"); check(store.dailySweep()==2,"Daily sweep covers every list");
                int versions=store.versions(id).size(); check(store.dailySweep()==0 && store.versions(id).size()==versions,"Daily sweep once per day");
                store.putSetting("last_sweep","2000-01-01"); check(store.dailySweep()==2,"Next day gets new snapshots");
                ByteArrayOutputStream backup=new ByteArrayOutputStream(); store.exportTo(backup);
                store.save(id,"changed after export");
                store.importFrom(new ByteArrayInputStream(backup.toByteArray()));
                check(store.channels().size()==2 && !last(store,id).text.equals("changed after export"),"Export/import restores heads and history");
                int before=store.versions(id).size();
                boolean rejected=false;
                try { store.importFrom(new ByteArrayInputStream("not sqlite".getBytes())); } catch(IOException expected) { rejected=true; }
                check(rejected && store.versions(id).size()==before,"Bad import leaves workspace intact");
                store.save(id,"still editable"); check(last(store,id).text.equals("still editable"),"Imported head stays editable");
                blocked=false;
                try { store.getWritableDatabase().execSQL("UPDATE versions SET body='changed' WHERE current=0"); } catch(Exception expected) { blocked=true; }
                check(blocked,"Import reinstalls immutability guards");
                store.save(id,"- one\nx done\n  - hidden"); store.save(second,"o canceled\n- two");
                int firstCount=store.versions(id).size(), secondCount=store.versions(second).size();
                check(store.currentNotes().size()==2,"Dashboard reads only current heads");
                check(store.snapshotAll(false)==3,"Snapshot All covers all lists including Today");
                check(store.versions(id).size()==firstCount+1 && store.versions(second).size()==secondCount+1 && last(store,id).text.equals("- one\nx done\n  - hidden"),"Bulk snapshot preserves exact text");
                check(store.snapshotAll(true)==3 && last(store,id).text.equals("- one") && last(store,second).text.equals("- two"),"Clean All cleans every head");
                check(store.versions(id).get(firstCount).text.equals("- one\nx done\n  - hidden"),"Clean All preserves frozen history");
                int countBefore=store.versions(id).size();
                store.getWritableDatabase().execSQL("CREATE TRIGGER fail_bulk BEFORE UPDATE ON versions WHEN OLD.current=1 AND OLD.channel_id="+second+" BEGIN SELECT RAISE(ABORT,'test failure'); END");
                boolean rolledBack=false;
                try { store.snapshotAll(true); } catch(Exception expected) { rolledBack=true; }
                store.getWritableDatabase().execSQL("DROP TRIGGER fail_bulk");
                check(rolledBack && store.versions(id).size()==countBefore && last(store,id).current,"Bulk operation rolls back all lists on failure");
                store.putSetting("newest_first","1");
                ByteArrayOutputStream again=new ByteArrayOutputStream(); store.exportTo(again);
                check(store.setting("newest_first","0").equals("1"),"History order survives database reopen");
                store.moveChannel(second,0);
                check(store.channels().get(0).id==second,"Drag order persisted");
                store.setArchived(second,true);
                int archivedVersions=store.versions(second).size();
                store.putSetting("last_sweep","2000-01-01");
                check(store.snapshotAll(false)==2 && store.snapshotAll(true)==2 && store.dailySweep()==1,"Bulk actions skip archived lists");
                check(store.currentNotes().size()==1 && store.versions(second).size()==archivedVersions,"Archive preserves history");
                ByteArrayOutputStream organized=new ByteArrayOutputStream();
                store.exportTo(organized);
                store.setArchived(second,false);
                store.importFrom(new ByteArrayInputStream(organized.toByteArray()));
                check(store.channels(true).get(0).id==second,"Archive survives backup round trip");
                NoteStore.SearchHit archivedHit = store.search(new NoteSearch("two"), false).get(0);
                check(archivedHit.current && archivedHit.archived && store.versionBody(archivedHit.id).equals("- two"), "Archived current notes are searchable");
                NoteSearch oldText = new NoteSearch("hidden one");
                check(store.search(oldText, false).isEmpty(), "Current search excludes historical text");
                NoteStore.SearchHit oldHit = store.search(oldText, true).get(0);
                check(!oldHit.current && store.versionBody(oldHit.id).contains("hidden"), "History returns the matching snapshot");
                store.setArchived(second,false);
                check(store.channels().get(0).id==second && store.versions(second).size()==archivedVersions,"Restore recovers list order and history");
                checkToday(store);
            }
            result.putString("stream","\nPASS: SQLite integration checks including Today\n"); finish(Activity.RESULT_OK,result);
        } catch(Throwable error) {
            result.putString("stream","\nFAIL: "+android.util.Log.getStackTraceString(error)); finish(Activity.RESULT_CANCELED,result);
        }
    }
    private static void checkToday(NoteStore store) throws IOException {
        long today = NoteStore.TODAY;
        java.time.ZonedDateTime cutoff = java.time.ZonedDateTime.parse("2026-12-31T02:00:00-08:00[America/Los_Angeles]");
        store.putSetting("today_day", "2026-12-30");
        store.appendToToday("- first");
        store.appendToToday("- next\n  - child");
        String expected = "- first\n- next\n  - child";
        int count = store.versions(today).size();
        check(!store.resetTodayIfDue(cutoff.minusSeconds(1)) && last(store,today).text.equals(expected), "Before 2 am retains contents");
        check(store.resetTodayIfDue(cutoff) && last(store,today).text.isEmpty(), "At 2 am starts empty");
        List<NoteStore.Version> rows = store.versions(today);
        check(rows.size()==count+1 && rows.get(count-1).text.equals(expected) && rows.get(count-1).captured!=null, "Reset captures exact old text");
        store.appendToToday("- new day");
        check(!store.resetTodayIfDue(cutoff.plusHours(5)) && last(store,today).text.equals("- new day"), "Same day is retained");
        store.save(today, "");
        check(!store.resetTodayIfDue(cutoff.plusDays(3)) && store.versions(today).size()==count+1, "Missed days and empty head create no snapshots");
        store.appendToToday("- from backup");
        store.putSetting("today_day", NoteStore.todayDate(java.time.ZonedDateTime.now()).toString());
        ByteArrayOutputStream backup = new ByteArrayOutputStream();
        store.exportTo(backup);
        store.save(today,"changed");
        store.importFrom(new ByteArrayInputStream(backup.toByteArray()));
        check(last(store,today).text.equals("- from backup") && store.versions(today).size()==count+1, "Today backup restores current note and history");
    }
    private static NoteStore.Version last(NoteStore store,long id) { List<NoteStore.Version> rows=store.versions(id); return rows.get(rows.size()-1); }
    private static void check(boolean condition,String name) { if(!condition)throw new AssertionError(name); }
}
