package com.example.lab_5;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.LinkedHashMap;
import java.util.Locale;

public class DbHelper extends SQLiteOpenHelper {

    public DbHelper(Context context) {
        super(context, "purchases.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE purchases ("
                + "_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "name TEXT NOT NULL, "
                + "name_lower TEXT NOT NULL, "
                + "date TEXT NOT NULL, "
                + "price REAL NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS purchases");
        onCreate(db);
    }

    public boolean insert(String name, String date, double price) {
        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("name_lower", name.toLowerCase());
        values.put("date", date);
        values.put("price", price);
        return getWritableDatabase().insert("purchases", null, values) != -1;
    }

    public void delete(long id) {
        getWritableDatabase().delete("purchases", "_id = ?", new String[]{String.valueOf(id)});
    }

    public void deleteAll() {
        getWritableDatabase().delete("purchases", null, null);
    }

    public LinkedHashMap<Long, String> getAll() {
        return search("", "");
    }

    public LinkedHashMap<Long, String> search(String name, String date) {
        LinkedHashMap<Long, String> rows = new LinkedHashMap<>();
        try (Cursor c = getReadableDatabase().query("purchases",
                new String[]{"_id", "name", "date", "price"},
                "instr(name_lower, ?) > 0 AND instr(date, ?) > 0",
                new String[]{name.toLowerCase(), date},
                null, null, "_id")) {
            while (c.moveToNext()) {
                rows.put(c.getLong(0), String.format(Locale.US, "%s | %s | %.2f грн",
                        c.getString(1), c.getString(2), c.getDouble(3)));
            }
        }
        return rows;
    }
}
