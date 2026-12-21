package ru.serost.panel;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.*;

public final class Panel extends Activity {
    private SharedPreferences prefs;
    private LinearLayout root;
    private int accent;
    private int paper;
    private static final int WHITE = 0xfff8f8fb, MUTED = 0xffb7bac5;
    private static final String[] COLORS = {"Янтарь", "Мята", "Сирень"};
    private static final int[] TINTS = {0xffffb354, 0xff75e6c6, 0xffc7adff};

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("serost", MODE_PRIVATE);
        draw();
    }

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private GradientDrawable shape(int color) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(18));
        bg.setColor(color);
        return bg;
    }
    private void add(LinearLayout parent, View v, int height, int margin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, height);
        p.topMargin = dp(margin);
        parent.addView(v, p);
    }
    private TextView text(LinearLayout parent, String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(Typeface.DEFAULT, bold ? Typeface.BOLD : Typeface.NORMAL);
        add(parent, t, -2, 6);
        return t;
    }
    private LinearLayout card(String title) {
        LinearLayout block = new LinearLayout(this);
        block.setOrientation(LinearLayout.VERTICAL);
        block.setPadding(dp(16),dp(10),dp(16),dp(16));
        block.setBackground(shape(paper));
        add(root, block, -2, 14);
        text(block,title,20,WHITE,true);
        return block;
    }
    private void action(LinearLayout box, String label, boolean primary, Runnable fn) {
        Button b = new Button(this);
        b.setAllCaps(false);
        b.setText(label);
        b.setTextSize(15);
        b.setTextColor(primary ? 0xff19181c : accent);
        b.setBackground(shape(primary ? accent : 0xff31323b));
        b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { fn.run(); } });
        add(box,b,-2,10);
    }

    private void open(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException ex) {
            Toast.makeText(this,"Установи TikTok или браузер",Toast.LENGTH_LONG).show();
        }
    }

    private void choose(String title, String[] options, int current, String key) {
        new AlertDialog.Builder(this).setTitle(title)
            .setSingleChoiceItems(options,current,new DialogInterface.OnClickListener() { public void onClick(DialogInterface dialog, int index) {
                if (key.equals("country")) prefs.edit().putString(key,Catalog.TAGS[index]).apply();
                else prefs.edit().putInt(key,index).apply();
                dialog.dismiss();
                draw();
            }}).setNegativeButton("Отмена",null).show();
    }

    private void draw() {
        int y = root == null ? 0 : ((ScrollView) root.getParent()).getScrollY();
        int theme = prefs.getInt("theme",0);
        accent = TINTS[theme];
        boolean black = prefs.getBoolean("black",false);
        paper = black ? 0xff141416 : 0xff22232c;
        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.setBackgroundColor(black ? Color.BLACK : 0xff111218);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18),dp(20),dp(18),dp(32));
        scroll.addView(root);
        setContentView(scroll);
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        add(root,header,-2,0);
        ImageView cat = new ImageView(this);
        cat.setImageResource(R.drawable.serost);
        cat.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cat.setContentDescription("Кот Serost");
        cat.setBackground(shape(paper));
        header.addView(cat,dp(80),dp(80));
        LinearLayout name = new LinearLayout(this);
        name.setOrientation(LinearLayout.VERTICAL);
        name.setPadding(dp(16),0,0,0);
        header.addView(name);
        text(name,"Serost TT",27,WHITE,true);
        text(name,"ПАНЕЛЬ  /  0.1",12,accent,true);
        action(root,"Открыть TikTok",true,new Runnable() { public void run() { open(Catalog.HOME); } });
        regions();
        accounts();
        LinearLayout style = card("Оформление панели");
        action(style,"Акцент  ·  " + COLORS[theme],false,
            new Runnable() { public void run() { choose("Цвет акцента",COLORS,theme,"theme"); } });
        Switch oled = new Switch(this);
        oled.setText("Чёрный фон");
        oled.setTextColor(WHITE);
        oled.setChecked(black);
        oled.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { public void onCheckedChanged(CompoundButton v, boolean on) {
            prefs.edit().putBoolean("black",on).apply();
            draw();
        }});
        add(style,oled,dp(48),8);
        scroll.post(new Runnable() { public void run() { scroll.scrollTo(0,y); } });
    }

    private void regions() {
        int selected = Catalog.country(prefs.getString("country",""));
        LinearLayout region = card("Видео по странам");
        text(region,"Открывает хештег страны в TikTok. Регион аккаунта и лента рекомендаций не меняются.",14,MUTED,false);
        action(region,"Страна  ·  " + Catalog.COUNTRIES[selected],false,
            new Runnable() { public void run() { choose("Выбери страну",Catalog.COUNTRIES,selected,"country"); } });
        String tag = Catalog.TAGS[selected];
        action(region,"Посмотреть #" + tag,true,new Runnable() { public void run() { open(Catalog.HOME+"tag/"+Uri.encode(tag)); } });
    }

    private void accounts() {
        LinearLayout box = card("Аккаунты");
        text(box,"Вход проходит в TikTok. Здесь хранятся только ссылки на публичные профили.",14,MUTED,false);
        action(box,"Войти через TikTok",false,new Runnable() { public void run() { open(Catalog.LOGIN); } });
        Set<String> profiles = new TreeSet<>(prefs.getStringSet("profiles", Collections.<String>emptySet()));
        for (String handle : profiles) {
            action(box,"@" + handle,false,new Runnable() { public void run() { new AlertDialog.Builder(Panel.this)
                .setTitle("@"+handle).setItems(new String[]{"Открыть профиль","Убрать из панели"},new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int i) {
                    if (i==0) open(Catalog.profile(handle));
                    else {
                        profiles.remove(handle);
                        prefs.edit().putStringSet("profiles",profiles).apply();
                        draw();
                    }
                }}).show(); }});
        }
        action(box,"+ Добавить профиль",false,new Runnable() { public void run() {
            EditText field = new EditText(Panel.this);
            field.setHint("@username");
            field.setSingleLine(true);
            AlertDialog dialog = new AlertDialog.Builder(Panel.this).setTitle("Публичный профиль")
                .setView(field).setPositiveButton("Добавить",null).setNegativeButton("Отмена",null).show();
            dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                String url = Catalog.profile(field.getText().toString());
                if (url == null) { field.setError("Проверь имя пользователя"); return; }
                profiles.add(url.substring(Catalog.HOME.length()+1).toLowerCase(Locale.ROOT));
                prefs.edit().putStringSet("profiles",profiles).apply();
                dialog.dismiss();
                draw();
            }});
        }});
    }
}
