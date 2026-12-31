package com.todosastext.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.io.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

public final class NoteStore extends SQLiteOpenHelper {
    public static final String FILE_NAME = "todos-as-text.sqlite";
    private static final int APP_ID = 0x54415431;
    static final long TODAY = 0;
    private static final String TODAY_DAY = "today_day";
    private final Context context;

    public static final class Channel {
        public final long id;
        public final String name;
        public Channel(long id, String name) { this.id = id; this.name = name; }
    }
    public static final class Version {
        public final long id, channel, created;
        public final Long captured;
        public final String text, reason;
        public final boolean current;
        Version(long id, long channel, String text, long created, Long captured, String reason, boolean current) {
            this.id=id; this.channel=channel; this.text=text; this.created=created;
            this.captured=captured; this.reason=reason; this.current=current;
        }
    }

    public NoteStore(Context context) { super(context, FILE_NAME, null, 3); this.context=context; }
    @Override public void onConfigure(SQLiteDatabase db) { db.setForeignKeyConstraintsEnabled(true); }
    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("PRAGMA application_id=" + APP_ID);
        db.execSQL("CREATE TABLE channels(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,created_at INTEGER NOT NULL)");
        addOrganizationColumns(db);
        db.execSQL("CREATE TABLE versions(id INTEGER PRIMARY KEY AUTOINCREMENT,channel_id INTEGER NOT NULL REFERENCES channels(id),body TEXT NOT NULL,created_at INTEGER NOT NULL,captured_at INTEGER,reason TEXT NOT NULL,current INTEGER NOT NULL CHECK(current IN(0,1)),CHECK((current=1 AND captured_at IS NULL) OR (current=0 AND captured_at IS NOT NULL)))");
        db.execSQL("CREATE UNIQUE INDEX one_head ON versions(channel_id) WHERE current=1");
        db.execSQL("CREATE INDEX timeline ON versions(channel_id,id)");
        db.execSQL("CREATE TABLE settings(key TEXT PRIMARY KEY,value TEXT NOT NULL)");
        createGuards(db);
        createToday(db);
    }
    private static void createGuards(SQLiteDatabase db) {
        db.execSQL("CREATE TRIGGER immutable_update BEFORE UPDATE ON versions WHEN OLD.current=0 BEGIN SELECT RAISE(ABORT,'Snapshots are immutable'); END");
        db.execSQL("CREATE TRIGGER immutable_delete BEFORE DELETE ON versions WHEN OLD.current=0 BEGIN SELECT RAISE(ABORT,'Snapshots are immutable'); END");
    }
    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 1 || oldVersion > 2 || newVersion != 3) throw new IllegalStateException("Unsupported database version");
        if (oldVersion == 1) addOrganizationColumns(db);
        createToday(db);
    }
    private static void createToday(SQLiteDatabase db) {
        ZonedDateTime now = ZonedDateTime.now();
        long millis = now.toInstant().toEpochMilli();
        db.execSQL("INSERT INTO channels(id,name,created_at) VALUES(?, 'Today', ?)", new Object[]{TODAY, millis});
        insertHead(db, TODAY, "", millis);
        db.execSQL("INSERT OR REPLACE INTO settings(key,value) VALUES(?,?)", new Object[]{TODAY_DAY, todayDate(now).toString()});
    }
    static LocalDate todayDate(ZonedDateTime now) {
        LocalDate date = now.toLocalDate();
        ZonedDateTime boundary = date.atTime(LocalTime.of(2, 0)).atZone(now.getZone());
        return now.isBefore(boundary) ? date.minusDays(1) : date;
    }
    synchronized boolean resetTodayIfDue(ZonedDateTime now) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            LocalDate date = todayDate(now);
            boolean snapshot = false;
            if (date.isAfter(LocalDate.parse(setting(TODAY_DAY, date.toString())))) {
                Version head = currentVersion(db, TODAY);
                snapshot = !head.text.isEmpty();
                if (snapshot) replaceHead(db, head, "Today reset", "", now.toInstant().toEpochMilli());
                putSetting(TODAY_DAY, date.toString());
            }
            db.setTransactionSuccessful();
            return snapshot;
        } finally { db.endTransaction(); }
    }
    synchronized void appendToToday(String block) {
        if (block.isEmpty()) return;
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            String body = currentVersion(db, TODAY).text;
            save(TODAY, body + (body.isEmpty() || body.endsWith("\n") ? "" : "\n") + block);
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
    }
    private static void addOrganizationColumns(SQLiteDatabase db) {
        db.execSQL("ALTER TABLE channels ADD COLUMN archived INTEGER NOT NULL DEFAULT 0 CHECK(archived IN (0,1))");
        db.execSQL("ALTER TABLE channels ADD COLUMN position INTEGER NOT NULL DEFAULT 0");
    }
    public synchronized List<Channel> channels() {
        return channels(false);
    }
    public synchronized List<Channel> channels(boolean archived) {
        List<Channel> result = new ArrayList<>();
        try (Cursor c=getReadableDatabase().rawQuery("SELECT id,name FROM channels WHERE id<>0 AND archived=? ORDER BY position,created_at,id",new String[]{archived?"1":"0"})) {
            while(c.moveToNext()) result.add(new Channel(c.getLong(0),c.getString(1)));
        }
        return result;
    }
    public synchronized void setArchived(long id, boolean archived) {
        if (id == TODAY) return;
        getWritableDatabase().execSQL("UPDATE channels SET archived=? WHERE id=?",new Object[]{archived?1:0,id});
    }
    public synchronized void moveChannel(long id, int index) {
        SQLiteDatabase db=getWritableDatabase();
        db.beginTransaction();
        try {
            List<Channel> active=channels();
            int from=0;
            while(from<active.size() && active.get(from).id!=id) from++;
            if(from==active.size() || from==index) return;
            Channel moved=active.remove(from);
            active.add(index,moved);
            for(int i=0;i<active.size();i++) {
                db.execSQL("UPDATE channels SET position=? WHERE id=?",new Object[]{i,active.get(i).id});
            }
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
    }
    public synchronized long createChannel(String name) {
        SQLiteDatabase db=getWritableDatabase(); db.beginTransaction();
        try {
            long now=System.currentTimeMillis();
            ContentValues values=new ContentValues();
            values.put("name", name.trim().isEmpty() ? LocalDate.now()+" Untitled" : name.trim());
            values.put("created_at",now);
            values.put("position",Long.parseLong(scalar(db,"SELECT COALESCE(MAX(position),-1)+1 FROM channels")));
            long id=db.insertOrThrow("channels",null,values);
            insertHead(db,id,"",now);
            db.setTransactionSuccessful(); return id;
        } finally { db.endTransaction(); }
    }
    public synchronized void rename(long channel,String name) {
        if(channel == TODAY || name.trim().isEmpty()) return;
        ContentValues v=new ContentValues(); v.put("name",name.trim());
        getWritableDatabase().update("channels",v,"id=?",new String[]{""+channel});
    }
    public synchronized List<Version> versions(long channel) {
        return readVersions(getReadableDatabase()," WHERE channel_id=? ORDER BY id",new String[]{""+channel});
    }
    public synchronized Version currentVersion(long channel) {
        return currentVersion(getReadableDatabase(), channel);
    }
    private static Version currentVersion(SQLiteDatabase db, long channel) {
        List<Version> rows = readVersions(db, " WHERE channel_id=? AND current=1", new String[]{Long.toString(channel)});
        if (rows.size() != 1) throw new IllegalStateException("List has no current note");
        return rows.get(0);
    }
    public synchronized List<Version> currentNotes() {
        return readVersions(getReadableDatabase()," WHERE current=1 AND channel_id<>0 AND channel_id IN (SELECT id FROM channels WHERE archived=0) ORDER BY channel_id",null);
    }
    static final class SearchHit {
        final long id, captured;
        final boolean archived, current;
        final String name, preview;

        SearchHit(Cursor row, String preview) {
            id = row.getLong(0);
            name = row.getString(1);
            archived = row.getInt(2) != 0;
            current = row.getInt(3) != 0;
            captured = row.getLong(4);
            this.preview = preview;
        }
    }

    synchronized List<SearchHit> search(NoteSearch query, boolean includeHistory) {
        List<SearchHit> hits = new ArrayList<>();
        if (query.isEmpty()) return hits;
        String sql = "SELECT v.id,c.name,c.archived,v.current,v.captured_at,v.body "
                + "FROM channels c JOIN versions v ON v.channel_id=c.id "
                + (includeHistory ? "" : "WHERE v.current=1 ")
                + "ORDER BY c.archived,c.position,c.created_at,c.id,v.current DESC,v.id DESC";
        try (Cursor rows = getReadableDatabase().rawQuery(sql, null)) {
            while (!Thread.currentThread().isInterrupted() && rows.moveToNext()) {
                String preview = query.preview(rows.getString(5));
                if (preview != null) hits.add(new SearchHit(rows, preview));
            }
        }
        return hits;
    }

    synchronized String versionBody(long versionId) {
        try (Cursor row = getReadableDatabase().rawQuery("SELECT body FROM versions WHERE id=?",
                new String[]{Long.toString(versionId)})) {
            return row.moveToFirst() ? row.getString(0) : null;
        }
    }
    private static List<Version> readVersions(SQLiteDatabase db,String clause,String[] args) {
        List<Version> result=new ArrayList<>();
        try(Cursor c=db.rawQuery("SELECT id,channel_id,body,created_at,captured_at,reason,current FROM versions"+clause,args)) {
            while(c.moveToNext()) result.add(new Version(c.getLong(0),c.getLong(1),c.getString(2),c.getLong(3),c.isNull(4)?null:c.getLong(4),c.getString(5),c.getInt(6)==1));
        }
        return result;
    }
    public synchronized void save(long channel,String text) {
        ContentValues v=new ContentValues(); v.put("body",text);
        getWritableDatabase().update("versions",v,"channel_id=? AND current=1",new String[]{""+channel});
    }
    public synchronized void snapshot(long channel,boolean clean) {
        SQLiteDatabase db=getWritableDatabase(); db.beginTransaction();
        try { advance(db,channel,clean?"Clean-up":"Snapshot",clean,System.currentTimeMillis()); db.setTransactionSuccessful(); }
        finally { db.endTransaction(); }
    }
    public synchronized int snapshotAll(boolean clean) {
        SQLiteDatabase db=getWritableDatabase(); db.beginTransaction();
        try {
            List<Channel> lists=channels(); long now=System.currentTimeMillis();
            lists.add(new Channel(TODAY,"Today"));
            for(Channel c:lists) advance(db,c.id,clean?"Clean-up":"Snapshot",clean,now);
            db.setTransactionSuccessful(); return lists.size();
        } finally { db.endTransaction(); }
    }
    private static void advance(SQLiteDatabase db,long channel,String reason,boolean clean,long now) {
        Version old=currentVersion(db,channel);
        replaceHead(db, old, reason, clean ? Cleanup.clean(old.text) : old.text, now);
    }
    private static void replaceHead(SQLiteDatabase db, Version old, String reason, String body, long now) {
        ContentValues frozen=new ContentValues(); frozen.put("current",0); frozen.put("captured_at",now); frozen.put("reason",reason);
        db.update("versions",frozen,"id=?",new String[]{""+old.id});
        insertHead(db,old.channel,body,now);
    }
    private static void insertHead(SQLiteDatabase db,long channel,String text,long now) {
        ContentValues v=new ContentValues(); v.put("channel_id",channel); v.put("body",text); v.put("created_at",now); v.putNull("captured_at"); v.put("reason","Current"); v.put("current",1);
        db.insertOrThrow("versions",null,v);
    }
    public synchronized String setting(String key,String fallback) {
        try(Cursor c=getReadableDatabase().rawQuery("SELECT value FROM settings WHERE key=?",new String[]{key})) { return c.moveToFirst()?c.getString(0):fallback; }
    }
    public synchronized void putSetting(String key,String value) {
        ContentValues v=new ContentValues(); v.put("key",key); v.put("value",value);
        getWritableDatabase().insertWithOnConflict("settings",null,v,SQLiteDatabase.CONFLICT_REPLACE);
    }
    public synchronized int dailySweep() {
        String today=LocalDate.now().toString();
        if(!setting("auto","0").equals("1") || setting("last_sweep","").equals(today)) return 0;
        SQLiteDatabase db=getWritableDatabase(); db.beginTransaction();
        try {
            List<Channel> lists=channels(); long now=System.currentTimeMillis();
            for(Channel c:lists) advance(db,c.id,"Daily clean-up",true,now);
            putSetting("last_sweep",today); db.setTransactionSuccessful(); return lists.size();
        } finally { db.endTransaction(); }
    }

    public synchronized void exportTo(OutputStream output) throws IOException {
        // Default rollback journaling, closed connection: one consistent portable SQLite file.
        getWritableDatabase(); close();
        try(InputStream input=new FileInputStream(context.getDatabasePath(FILE_NAME))) { copy(input,output,Long.MAX_VALUE); }
    }
    public synchronized void importFrom(InputStream input) throws IOException {
        File incoming=File.createTempFile("incoming-", ".sqlite",context.getCacheDir());
        try {
            try(OutputStream output=new FileOutputStream(incoming)) { copy(input,output,50L*1024*1024); }
            try(SQLiteDatabase source=SQLiteDatabase.openDatabase(incoming.getPath(),null,SQLiteDatabase.OPEN_READONLY)) {
                require(scalar(source,"PRAGMA application_id").equals(""+APP_ID),"This is not a Todos as Text database.");
                int backupVersion=source.getVersion();
                require(backupVersion>=1 && backupVersion<=3,"Unsupported backup version.");
                require(scalar(source,"PRAGMA integrity_check").equals("ok"),"The database is damaged.");
                try(Cursor c=source.rawQuery("PRAGMA foreign_key_check",null)) { require(!c.moveToFirst(),"Broken list references."); }
                require(Long.parseLong(scalar(source,"SELECT count(*) FROM versions"))<=100000,"Backup contains too many versions.");
                List<Version> versions=readVersions(source," ORDER BY id",null);
                String importedDay = null;
                if (backupVersion == 3) {
                    require(scalar(source,"SELECT count(*) FROM channels WHERE id=0 AND name='Today' AND archived=0").equals("1"),"Missing Today list.");
                    importedDay = LocalDate.parse(scalar(source,"SELECT value FROM settings WHERE key='today_day'")).toString();
                }
                List<ContentValues> channels=new ArrayList<>();
                String organization=backupVersion==1?"0,0":"archived,position";
                try(Cursor c=source.rawQuery("SELECT id,name,created_at,"+organization+" FROM channels",null)) {
                    while(c.moveToNext()) {
                        ContentValues v=new ContentValues(); v.put("id",c.getLong(0)); v.put("name",c.getString(1)); v.put("created_at",c.getLong(2)); channels.add(v);
                        require(c.getString(1)!=null,"List name is missing.");
                        v.put("archived",c.getLong(3)); v.put("position",c.getLong(4));
                    }
                }
                require(scalar(source,"SELECT count(*) FROM channels c WHERE (SELECT count(*) FROM versions v WHERE v.channel_id=c.id AND v.current=1) != 1").equals("0"),"Each list must have one current note.");
                require(scalar(source,"SELECT count(*) FROM versions v LEFT JOIN channels c ON c.id=v.channel_id WHERE c.id IS NULL OR v.body IS NULL OR v.reason IS NULL OR v.current NOT IN(0,1) OR v.current IS NULL OR v.created_at IS NULL OR (v.current=1 AND v.captured_at IS NOT NULL) OR (v.current=0 AND v.captured_at IS NULL)").equals("0"),"Invalid note history.");
                // Only data is imported. No SQL, views, or triggers from the incoming file are executed.
                SQLiteDatabase target=getWritableDatabase(); target.beginTransaction();
                try {
                    target.execSQL("DROP TRIGGER immutable_update"); target.execSQL("DROP TRIGGER immutable_delete");
                    target.delete("versions",null,null); target.delete("channels",null,null);
                    for(ContentValues c:channels) target.insertOrThrow("channels",null,c);
                    for(Version row:versions) {
                        ContentValues v=new ContentValues(); v.put("id",row.id); v.put("channel_id",row.channel); v.put("body",row.text); v.put("created_at",row.created); v.put("captured_at",row.captured); v.put("reason",row.reason); v.put("current",row.current?1:0); target.insertOrThrow("versions",null,v);
                    }
                    createGuards(target);
                    if (importedDay == null) createToday(target);
                    else {
                        putSetting(TODAY_DAY, importedDay);
                        resetTodayIfDue(ZonedDateTime.now());
                    }
                    // Device-local preference stays local; don't immediately clean imported heads.
                    putSetting("last_sweep",LocalDate.now().toString());
                    dbSelectionReset();
                    target.setTransactionSuccessful();
                } finally { target.endTransaction(); }
            }
        } catch(RuntimeException e) { throw new IOException("Import rejected: "+e.getMessage(),e); }
        finally { if(!incoming.delete()) incoming.deleteOnExit(); }
    }
    private void dbSelectionReset() { putSetting("selected", "-1"); }
    private static String scalar(SQLiteDatabase db,String sql) {
        try(Cursor c=db.rawQuery(sql,null)) { if(!c.moveToFirst()) throw new IllegalArgumentException("Invalid database"); return c.getString(0); }
    }
    private static void require(boolean valid,String message) { if(!valid) throw new IllegalArgumentException(message); }
    private static void copy(InputStream in,OutputStream out,long max) throws IOException {
        byte[] buffer=new byte[32768]; long size=0; int count;
        while((count=in.read(buffer))!=-1) { size+=count; if(size>max) throw new IOException("Backup exceeds 50 MB."); out.write(buffer,0,count); }
        out.flush();
    }
}
