package com.omwaghmare.signlearn.data;

import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import com.omwaghmare.signlearn.util.AuthUtil;
import java.util.*;

public class SignDb extends SQLiteOpenHelper {
    public static final class QuizAttempt {
        public final String level; public final int score, total; public final long createdAt;
        QuizAttempt(String level, int score, int total, long createdAt) { this.level = level; this.score = score; this.total = total; this.createdAt = createdAt; }
    }

    public SignDb(Context c){super(c,"signlearn.db",null,2);}

    @Override public void onCreate(SQLiteDatabase d){
        d.execSQL("CREATE TABLE users(id INTEGER PRIMARY KEY, first_name TEXT NOT NULL,last_name TEXT NOT NULL,username TEXT NOT NULL UNIQUE COLLATE NOCASE,salt TEXT NOT NULL,password_hash TEXT NOT NULL)");
        d.execSQL("CREATE TABLE progress(id INTEGER PRIMARY KEY,user_id INTEGER NOT NULL,lesson_key TEXT NOT NULL,completed_at INTEGER NOT NULL,UNIQUE(user_id,lesson_key),FOREIGN KEY(user_id) REFERENCES users(id))");
        // Version 2 schema: the level column is created here too, so fresh installs match upgraded ones.
        d.execSQL("CREATE TABLE quiz_attempts(id INTEGER PRIMARY KEY,user_id INTEGER NOT NULL,score INTEGER NOT NULL,total INTEGER NOT NULL,created_at INTEGER NOT NULL,level TEXT NOT NULL DEFAULT 'General')");
        d.execSQL("CREATE TABLE quiz_scores(id INTEGER PRIMARY KEY,user_id INTEGER NOT NULL,score INTEGER NOT NULL,total INTEGER NOT NULL,created_at INTEGER NOT NULL,level TEXT NOT NULL DEFAULT 'General')");
    }

    @Override public void onUpgrade(SQLiteDatabase d,int oldVersion,int newVersion){
        if(oldVersion<2){ensureLevelColumn(d,"quiz_attempts");ensureLevelColumn(d,"quiz_scores");}
    }

    /** Repairs v2 databases that a fresh install created before onCreate added the level column. Additive only. */
    @Override public void onOpen(SQLiteDatabase d){
        super.onOpen(d);
        if(!d.isReadOnly()){ensureLevelColumn(d,"quiz_attempts");ensureLevelColumn(d,"quiz_scores");}
    }

    private static void ensureLevelColumn(SQLiteDatabase d,String table){
        try(Cursor c=d.rawQuery("PRAGMA table_info("+table+")",null)){
            while(c.moveToNext())if("level".equalsIgnoreCase(c.getString(1)))return;
        }
        d.execSQL("ALTER TABLE "+table+" ADD COLUMN level TEXT NOT NULL DEFAULT 'General'");
    }

    public boolean register(String first,String last,String username,String password){
        String salt=AuthUtil.newSalt();ContentValues v=new ContentValues();v.put("first_name",first.trim());v.put("last_name",last.trim());v.put("username",username.trim());v.put("salt",salt);v.put("password_hash",AuthUtil.hash(password,salt));
        try{return getWritableDatabase().insertOrThrow("users",null,v)>0;}catch(SQLiteConstraintException e){return false;}
    }
    public long userId(String username,String password){try(Cursor c=getReadableDatabase().rawQuery("SELECT id,salt,password_hash FROM users WHERE username=? COLLATE NOCASE",new String[]{username.trim()})){if(c.moveToFirst()&&AuthUtil.verify(password,c.getString(1),c.getString(2)))return c.getLong(0);}return -1;}
    public String displayName(long id){try(Cursor c=getReadableDatabase().rawQuery("SELECT first_name FROM users WHERE id=?",new String[]{String.valueOf(id)})){return c.moveToFirst()?c.getString(0):"Learner";}}
    public void complete(long user,String key){ContentValues v=new ContentValues();v.put("user_id",user);v.put("lesson_key",key);v.put("completed_at",System.currentTimeMillis());getWritableDatabase().insertWithOnConflict("progress",null,v,SQLiteDatabase.CONFLICT_REPLACE);}
    public List<String> completed(long user){List<String> r=new ArrayList<>();try(Cursor c=getReadableDatabase().rawQuery("SELECT lesson_key FROM progress WHERE user_id=? ORDER BY completed_at DESC",new String[]{String.valueOf(user)})){while(c.moveToNext())r.add(c.getString(0));}return r;}
    public void saveQuiz(long user,int score,int total){saveQuiz(user,"General",score,total);}
    public void saveQuiz(long user,String level,int score,int total){ContentValues v=new ContentValues();v.put("user_id",user);v.put("level",level);v.put("score",score);v.put("total",total);v.put("created_at",System.currentTimeMillis());getWritableDatabase().insert("quiz_attempts",null,v);getWritableDatabase().insert("quiz_scores",null,v);}

    public List<QuizAttempt> quizAttempts(long user,int limit){
        List<QuizAttempt> r=new ArrayList<>();
        try(Cursor c=getReadableDatabase().rawQuery("SELECT level,score,total,created_at FROM quiz_attempts WHERE user_id=? ORDER BY created_at DESC LIMIT "+Math.max(1,limit),new String[]{String.valueOf(user)})){
            while(c.moveToNext())r.add(new QuizAttempt(c.getString(0),c.getInt(1),c.getInt(2),c.getLong(3)));
        }
        return r;
    }
    /** Best attempt for a level by percentage, or null if the level quiz was never taken. */
    public QuizAttempt bestQuiz(long user,String level){
        try(Cursor c=getReadableDatabase().rawQuery("SELECT level,score,total,created_at FROM quiz_attempts WHERE user_id=? AND level=? AND total>0 ORDER BY (score*1.0/total) DESC, created_at DESC LIMIT 1",new String[]{String.valueOf(user),level})){
            return c.moveToFirst()?new QuizAttempt(c.getString(0),c.getInt(1),c.getInt(2),c.getLong(3)):null;
        }
    }
    public List<String> quizHistory(long user){List<String> r=new ArrayList<>();for(QuizAttempt a:quizAttempts(user,20))r.add(a.level+" quiz  ·  "+a.score+" / "+a.total+" correct  ·  "+new java.text.SimpleDateFormat("MMM d, yyyy",Locale.getDefault()).format(new Date(a.createdAt)));return r;}
}
