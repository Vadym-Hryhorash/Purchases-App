package com.example.lab_5;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;

public class SearchActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(v.getPaddingLeft(), bars.top, v.getPaddingRight(), bars.bottom);
            return insets;
        });

        String name = getIntent().getStringExtra("name");
        String date = getIntent().getStringExtra("date");

        DbHelper db = new DbHelper(this);
        ArrayList<String> found = new ArrayList<>(db.search(name, date).values());
        db.close();

        ((ListView) findViewById(R.id.lvResults)).setAdapter(
                new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, found));

        if (found.isEmpty()) {
            Toast.makeText(this, "Нічого не знайдено", Toast.LENGTH_SHORT).show();
        }

        findViewById(R.id.btnBack).setOnClickListener(v -> {
            Intent result = new Intent();
            result.putStringArrayListExtra("found", found);
            setResult(RESULT_OK, result);
            finish();
        });
    }
}
