package com.example.lab_5;

import android.content.ActivityNotFoundException;
import android.content.ContentUris;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.AlarmClock;
import android.provider.CalendarContract;
import android.provider.Settings;
import android.provider.UserDictionary;
import android.text.InputType;
import android.view.ContextMenu;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.view.ActionMode;
import androidx.appcompat.widget.PopupMenu;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.Collator;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final int COUNT = 5;
    private static final String DATE_FORMAT = "dd.MM.yyyy HH:mm";

    private final CheckBox[] cb = new CheckBox[COUNT];
    private final TextView[] img = new TextView[COUNT];
    private final String[] names = {"Молоко", "Хліб", "Яблука", "Сир", "Яйця"};
    private final TextView[] buy = new TextView[COUNT];
    private final TextView[] date = new TextView[COUNT];
    private final EditText[] price = new EditText[COUNT];
    private final String[] boughtAt = new String[COUNT];

    private final ArrayList<String> found = new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private ListView lvFound;
    private ActionMode actionMode;
    private DbHelper db;
    private final ActivityResultLauncher<Intent> searchLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                Intent data = result.getData();
                if (data != null) {
                    showInList(data.getStringArrayListExtra("found"));
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = new DbHelper(this);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        View scroll = findViewById(R.id.scroll);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            toolbar.setPadding(0, bars.top, 0, 0);
            scroll.setPadding(0, 0, 0, bars.bottom);
            return insets;
        });

        toolbar.setNavigationOnClickListener(v -> finish());

        int[] cbIds = {R.id.cb1, R.id.cb2, R.id.cb3, R.id.cb4, R.id.cb5};
        int[] imgIds = {R.id.img1, R.id.img2, R.id.img3, R.id.img4, R.id.img5};
        int[] buyIds = {R.id.buy1, R.id.buy2, R.id.buy3, R.id.buy4, R.id.buy5};
        int[] dateIds = {R.id.date1, R.id.date2, R.id.date3, R.id.date4, R.id.date5};
        int[] priceIds = {R.id.price1, R.id.price2, R.id.price3, R.id.price4, R.id.price5};

        for (int i = 0; i < COUNT; i++) {
            cb[i] = findViewById(cbIds[i]);
            img[i] = findViewById(imgIds[i]);
            buy[i] = findViewById(buyIds[i]);
            date[i] = findViewById(dateIds[i]);
            price[i] = findViewById(priceIds[i]);

            final int index = i;

            img[i].setOnClickListener(v -> {
                boolean visible = buy[index].getVisibility() == View.VISIBLE;
                buy[index].setVisibility(visible ? View.INVISIBLE : View.VISIBLE);
            });

            buy[i].setOnClickListener(new DoubleClickListener() {
                @Override
                public void onDoubleClick(View v) {
                    String now = currentDate();
                    boughtAt[index] = now;
                    date[index].setText(now);
                    date[index].setVisibility(View.VISIBLE);
                    price[index].setVisibility(View.VISIBLE);
                    price[index].requestFocus();
                }
            });
        }

        findViewById(R.id.btnSave).setOnClickListener(v -> saveToDb());
        findViewById(R.id.btnDelete).setOnClickListener(v -> resetAll());

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_activated_1, found);
        lvFound = findViewById(R.id.lvFound);
        lvFound.setAdapter(adapter);
        lvFound.setChoiceMode(ListView.CHOICE_MODE_SINGLE);

        lvFound.setOnItemClickListener((parent, view, position, id) -> {
            lvFound.setItemChecked(position, true);
            if (actionMode == null) {
                actionMode = startSupportActionMode(actionModeCallback);
            }
        });

        findViewById(R.id.btnSearch).setOnClickListener(this::showPopupMenu);

        registerForContextMenu(findViewById(R.id.tvProvider));

        findViewById(R.id.btnMap).setOnClickListener(v ->
                open(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("geo:50.4501,30.5234?q=50.4501,30.5234(Kyiv)"))));

        findViewById(R.id.btnClock).setOnClickListener(v ->
                open(new Intent(AlarmClock.ACTION_SHOW_ALARMS)));

        findViewById(R.id.btnDate).setOnClickListener(v -> {
            Uri.Builder b = CalendarContract.CONTENT_URI.buildUpon().appendPath("time");
            ContentUris.appendId(b, System.currentTimeMillis());
            open(new Intent(Intent.ACTION_VIEW, b.build()));
        });

        findViewById(R.id.btnCall).setOnClickListener(v ->
                open(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:0950000111"))));
    }


    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.options_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        showTitle(item);
        int id = item.getItemId();
        if (id == R.id.db_show_all) {
            showAllRows();
        } else if (id == R.id.db_add) {
            showAddDialog();
        } else if (id == R.id.db_delete) {
            showDeleteDialog();
        } else if (id == R.id.db_delete_all) {
            db.deleteAll();
            showAllRows();
        } else if (id == R.id.menu_exit) {
            finishAffinity();
        }
        return super.onOptionsItemSelected(item);
    }


    private void showPopupMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenuInflater().inflate(R.menu.popup_menu, popup.getMenu());
        popup.setOnMenuItemClickListener(item -> {
            showTitle(item);
            if (item.getItemId() == R.id.popup_search) {
                showSearchDialog();
            }
            return true;
        });
        popup.show();
    }


    private final ActionMode.Callback actionModeCallback = new ActionMode.Callback() {
        @Override
        public boolean onCreateActionMode(ActionMode mode, Menu menu) {
            mode.getMenuInflater().inflate(R.menu.action_mode_menu, menu);
            mode.setTitle("Вибрано рядок");
            return true;
        }

        @Override
        public boolean onPrepareActionMode(ActionMode mode, Menu menu) {
            return false;
        }

        @Override
        public boolean onActionItemClicked(ActionMode mode, MenuItem item) {
            showTitle(item);
            int id = item.getItemId();
            if (id == R.id.cab_show) {
                int position = lvFound.getCheckedItemPosition();
                if (position != ListView.INVALID_POSITION) {
                    toast(found.get(position));
                }
            } else if (id == R.id.cab_sort_asc) {
                sortList(false);
            } else if (id == R.id.cab_sort_desc) {
                sortList(true);
            }
            mode.finish();
            return true;
        }

        @Override
        public void onDestroyActionMode(ActionMode mode) {
            lvFound.clearChoices();
            adapter.notifyDataSetChanged();
            actionMode = null;
        }
    };

    private void sortList(boolean reverse) {
        Collator collator = Collator.getInstance(new Locale("uk", "UA"));
        Comparator<String> comparator = collator::compare;
        Collections.sort(found, reverse ? Collections.reverseOrder(comparator) : comparator);
        adapter.notifyDataSetChanged();
    }


    @Override
    public void onCreateContextMenu(ContextMenu menu, View v, ContextMenu.ContextMenuInfo menuInfo) {
        super.onCreateContextMenu(menu, v, menuInfo);
        if (v.getId() == R.id.tvProvider) {
            menu.setHeaderTitle("Build-In ContentProvider");
            getMenuInflater().inflate(R.menu.provider_menu, menu);
        }
    }

    @Override
    public boolean onContextItemSelected(MenuItem item) {
        showTitle(item);
        if (item.getItemId() == R.id.provider_user_dictionary) {
            showUserDictionary();
        }
        return true;
    }


    private boolean isDictionaryAccessEnabled() {
        InputMethodManager imm = getSystemService(InputMethodManager.class);
        for (InputMethodInfo info : imm.getEnabledInputMethodList()) {
            if (info.getPackageName().equals(getPackageName())) return true;
        }
        return false;
    }

    private void showUserDictionary() {
        if (!isDictionaryAccessEnabled()) {
            new AlertDialog.Builder(this)
                    .setTitle("Потрібен доступ")
                    .setMessage("Увімкніть клавіатуру \"Lab 6 Dictionary Access\" у налаштуваннях "
                            + "(перемикатися на неї не потрібно), поверніться в застосунок "
                            + "і виберіть UserDictionary ще раз.")
                    .setPositiveButton("Налаштування", (dialog, which) ->
                            open(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)))
                    .setNegativeButton("Скасувати", null)
                    .show();
            return;
        }

        String[] projection = {
                UserDictionary.Words.WORD,
                UserDictionary.Words.FREQUENCY,
                UserDictionary.Words.LOCALE
        };
        ArrayList<String> words = new ArrayList<>();

        try (Cursor c = getContentResolver().query(UserDictionary.Words.CONTENT_URI,
                projection, null, null, UserDictionary.Words.WORD + " ASC")) {
            while (c != null && c.moveToNext()) {
                String locale = c.getString(2);
                words.add(c.getString(0)
                        + "\nЧастота: " + c.getInt(1)
                        + ", мова: " + (locale == null ? "всі" : locale));
            }
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle("UserDictionary, слів: " + words.size())
                .setPositiveButton("Закрити", null)
                .setNeutralButton("Редагувати словник", (dialog, which) ->
                        open(new Intent(Settings.ACTION_USER_DICTIONARY_SETTINGS)));
        if (words.isEmpty()) {
            builder.setMessage("Словник порожній. Додайте слова та повторіть запит.");
        } else {
            builder.setItems(words.toArray(new String[0]), null);
        }
        builder.show();
    }


    private void showInList(ArrayList<String> rows) {
        if (actionMode != null) actionMode.finish();
        found.clear();
        found.addAll(rows);
        adapter.notifyDataSetChanged();
    }

    private void showAllRows() {
        ArrayList<String> rows = new ArrayList<>(db.getAll().values());
        showInList(rows);
        if (rows.isEmpty()) toast("Таблиця порожня");
    }

    private void showAddDialog() {
        EditText etName = createField("Назва товару", InputType.TYPE_CLASS_TEXT);
        EditText etPrice = createField("Ціна",
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        new AlertDialog.Builder(this)
                .setTitle("Новий рядок")
                .setView(createForm(etName, etPrice))
                .setPositiveButton("Додати", (dialog, which) -> {
                    String name = etName.getText().toString().trim();
                    Double value = parsePrice(etPrice.getText().toString());
                    if (name.isEmpty() || value == null) {
                        toast("Введіть назву та коректну ціну");
                    } else if (db.insert(name, currentDate(), value)) {
                        showAllRows();
                    } else {
                        toast("Помилка додавання");
                    }
                })
                .setNegativeButton("Скасувати", null)
                .show();
    }

    private void showDeleteDialog() {
        LinkedHashMap<Long, String> rows = db.getAll();
        if (rows.isEmpty()) {
            toast("Таблиця порожня");
            return;
        }
        ArrayList<Long> ids = new ArrayList<>(rows.keySet());

        new AlertDialog.Builder(this)
                .setTitle("Виберіть рядок для видалення")
                .setItems(rows.values().toArray(new String[0]), (dialog, which) -> {
                    db.delete(ids.get(which));
                    showAllRows();
                })
                .setNegativeButton("Скасувати", null)
                .show();
    }

    private void showSearchDialog() {
        EditText etName = createField("Назва товару", InputType.TYPE_CLASS_TEXT);
        EditText etDate = createField("Дата (напр. 30.11.2026)", InputType.TYPE_CLASS_TEXT);

        new AlertDialog.Builder(this)
                .setTitle("Пошук записів")
                .setView(createForm(etName, etDate))
                .setPositiveButton("Знайти", (dialog, which) -> {
                    Intent intent = new Intent(this, SearchActivity.class);
                    intent.putExtra("name", etName.getText().toString().trim());
                    intent.putExtra("date", etDate.getText().toString().trim());
                    searchLauncher.launch(intent);
                })
                .setNegativeButton("Скасувати", null)
                .show();
    }

    private EditText createField(String hint, int inputType) {
        EditText field = new EditText(this);
        field.setHint(hint);
        field.setInputType(inputType);
        return field;
    }

    private LinearLayout createForm(View... fields) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (20 * getResources().getDisplayMetrics().density);
        form.setPadding(padding, 0, padding, 0);
        for (View field : fields) form.addView(field);
        return form;
    }

    private Double parsePrice(String text) {
        try {
            return Double.parseDouble(text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String currentDate() {
        return new SimpleDateFormat(DATE_FORMAT, Locale.getDefault()).format(new Date());
    }

    private void showTitle(MenuItem item) {
        toast(String.valueOf(item.getTitle()));
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    private void open(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No app found for this action", Toast.LENGTH_SHORT).show();
        }
    }

    private void saveToDb() {
        Double[] values = new Double[COUNT];
        boolean any = false;
        for (int i = 0; i < COUNT; i++) {
            if (boughtAt[i] == null) continue;

            values[i] = parsePrice(price[i].getText().toString());
            if (values[i] == null) {
                toast("Enter the price for: " + names[i]);
                price[i].requestFocus();
                return;
            }
            any = true;
        }

        if (!any) {
            toast("You didnt bought any products! (double click on 'buy')");
            return;
        }

        for (int i = 0; i < COUNT; i++) {
            if (values[i] != null && !db.insert(names[i], boughtAt[i], values[i])) {
                toast("Error: purchase was not saved");
                return;
            }
        }
        toast("Saved to database");
    }

    private void resetAll() {
        for (int i = 0; i < COUNT; i++) {
            cb[i].setChecked(false);
            buy[i].setVisibility(View.INVISIBLE);
            date[i].setText("");
            date[i].setVisibility(View.INVISIBLE);
            price[i].setText("");
            price[i].setVisibility(View.INVISIBLE);
            boughtAt[i] = null;
        }
        showInList(new ArrayList<>());
        toast("Cleared");
    }

    private abstract static class DoubleClickListener implements View.OnClickListener {
        private static final long INTERVAL = 400;
        private long lastClick = 0;

        @Override
        public void onClick(View v) {
            long now = SystemClock.elapsedRealtime();
            if (now - lastClick < INTERVAL) {
                lastClick = 0;
                onDoubleClick(v);
            } else {
                lastClick = now;
            }
        }

        public abstract void onDoubleClick(View v);
    }
}
