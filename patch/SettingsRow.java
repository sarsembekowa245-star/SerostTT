package ru.serost.panel;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.io.*;
import ru.serost.panel.Glyph.Kind;

public final class SettingsRow {
    static final String TAG = "ru.serost.panel.settings";
    static final int[] TINTS = {0xffffb354,0xff75e6c6,0xffc7adff,0xffff729a,0xff75caff,0xffe6ef70};
    private static final String[] NAMES = {"Янтарь","Мята","Сирень","Малина","Небо","Лайм"};
    private final Activity host;
    private final SharedPreferences prefs;
    private final LinearLayout row;
    private final TextView label;

    public static void attach(Activity activity) {
        try {
            View content = activity.findViewById(android.R.id.content);
            if (!(content instanceof FrameLayout) || content.findViewWithTag(TAG) != null) return;
            FrameLayout frame = (FrameLayout)content;
            if (frame.getChildCount()==0) return;
            new SettingsRow(activity,frame);
        } catch (RuntimeException error) {
            android.util.Log.w("SerostTT","Settings row unavailable",error);
        }
    }

    private int dp(int value) {
        return Math.round(value * host.getResources().getDisplayMetrics().density);
    }

    private SettingsRow(Activity activity, final FrameLayout frame) {
        host = activity;
        prefs = host.getSharedPreferences(TAG,Context.MODE_PRIVATE);
        row = new LinearLayout(host);
        row.setTag(TAG);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16),dp(10),dp(16),dp(10));
        row.setMinimumHeight(dp(62));
        row.setFocusable(true);
        row.setContentDescription("Настройки мода Serost TT");
        ImageView avatar = new ImageView(host);
        try (InputStream stream = host.getAssets().open("serost/mascot.jpg")) {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = 4;
            Bitmap source = BitmapFactory.decodeStream(stream,null,options);
            if (source != null) {
                int side = Math.min(source.getWidth(),source.getHeight());
                Bitmap icon = Bitmap.createBitmap(side,side,Bitmap.Config.ARGB_8888);
                Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
                paint.setShader(new BitmapShader(source,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP));
                new Canvas(icon).drawCircle(side/2f,side/2f,side/2f,paint);
                avatar.setImageBitmap(icon);
                row.addView(avatar,dp(38),dp(38));
            }
        } catch (IOException ignored) { /* The label is usable without an avatar. */ }
        label = new TextView(host);
        label.setText("Настройки мода");
        label.setTypeface(Typeface.DEFAULT_BOLD);
        label.setTextSize(17);
        label.setPadding(dp(12),0,0,0);
        label.setGravity(Gravity.CENTER_VERTICAL);
        label.setCompoundDrawablePadding(dp(10));
        row.addView(label,new LinearLayout.LayoutParams(0,-2,1));
        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) { show(); }
        });
        refresh();
        // Keep the host hierarchy and its fragment IDs intact. Reserve space above the content.
        final int top = frame.getPaddingTop();
        final View page = frame.getChildAt(0);
        if (!(page.getLayoutParams() instanceof FrameLayout.LayoutParams)) return;
        final FrameLayout.LayoutParams original = (FrameLayout.LayoutParams)page.getLayoutParams();
        final int margin = original.topMargin;
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(-1,-2,Gravity.TOP);
        params.setMargins(dp(12),dp(6),dp(12),0);
        frame.addView(row,params);
        final Rect visible = new Rect();
        frame.getWindowVisibleDisplayFrame(visible);
        final int[] position = new int[2];
        frame.getLocationOnScreen(position);
        final int inset = Math.max(0,visible.top-position[1]-top);
        params.topMargin += inset;
        row.setLayoutParams(params);
        row.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            public void onLayoutChange(View view,int l,int t,int r,int b,int ol,int ot,int or,int ob) {
                int space = margin + (b-t) + dp(12);
                if (original.topMargin != space) {
                    original.topMargin = space;
                    page.setLayoutParams(original);
                }
            }
        });
    }

    private int color() { return TINTS[prefs.getInt("theme",0)]; }
    private static final int LIGHT = 0xfff6f7fb, INK = 0xff15151d;
    private GradientDrawable rounded(int fill,int radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(fill);
        bg.setCornerRadius(dp(radius));
        return bg;
    }
    private void refresh() {
        boolean black = prefs.getBoolean("black",false);
        int ink = black ? color() : INK;
        GradientDrawable bg = rounded(black ? Color.BLACK : color(),18);
        if (flag("gradient") && !black) {
            bg=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{color(),TINTS[(prefs.getInt("theme",0)+1)%TINTS.length]});
            bg.setCornerRadius(dp(18));
        }
        if (row.getChildCount()>1) row.getChildAt(0).setVisibility(flag("mascot")?View.VISIBLE:View.GONE);
        label.setTextSize(flag("large")?19:17);
        bg.setStroke(dp(2),color());
        row.setBackground(bg);
        label.setTextColor(ink);
        label.setCompoundDrawables(new Glyph(Kind.SLIDERS,ink,dp(22)),null,
            new Glyph(Kind.RIGHT,ink,dp(18)),null);
    }

    private TextView item(LinearLayout box, String text, Kind icon, View.OnClickListener click) {
        TextView v = new TextView(host);
        v.setText(text);
        v.setTextSize(flag("large")?18:15);
        v.setTextColor(LIGHT);
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setMinHeight(dp(flag("compact")?48:58));
        v.setPadding(dp(13),dp(8),dp(13),dp(8));
        v.setCompoundDrawablePadding(dp(11));
        v.setCompoundDrawables(new Glyph(icon,color(),dp(21)),null,new Glyph(Kind.RIGHT,color(),dp(16)),null);
        v.setBackground(rounded(prefs.getBoolean("black",false)?0xff101010:0xff2b2c37,14));
        v.setOnClickListener(click);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1,-2);
        params.topMargin=dp(5);
        box.addView(v,params);
        return v;
    }

    private void caption(LinearLayout box,String text) {
        TextView v = new TextView(host);
        v.setText(text);
        v.setTextSize(13);
        v.setTextColor(0xffc5c6cf);
        v.setPadding(dp(5),dp(10),dp(5),dp(5));
        box.addView(v,-1,-2);
    }

    // Маршруты зависят от версии TikTok. Если переход недоступен, вызывающий код показывает подсказку.
    private boolean route(String address) {
        try {
            Class<?> router=Class.forName("com.bytedance.router.SmartRouter");
            if (!Boolean.TRUE.equals(router.getMethod("canOpen",String.class).invoke(null,address))) return false;
            Object target=router.getMethod("buildRoute",Context.class,String.class).invoke(null,host,address);
            Class.forName("com.bytedance.router.SmartRoute").getMethod("open").invoke(target);
            return true;
        } catch (Exception unavailable) {
            return false;
        }
    }

    private void shortcut(LinearLayout box,final Dialog dialog,String name,Kind icon,final String address) {
        item(box,name,icon,new View.OnClickListener() {
            public void onClick(View v) {
                if (route(address)) dialog.dismiss();
                else Toast.makeText(host,"Раздел недоступен в этом аккаунте или версии TikTok",Toast.LENGTH_LONG).show();
            }
        });
    }

    private void notifications() {
        try {
            host.startActivity(new Intent("android.settings.NOTIFICATION_HISTORY"));
        } catch (RuntimeException unavailable) {
            new AlertDialog.Builder(host).setTitle("История уведомлений")
                .setMessage("Телефон не открыл журнал напрямую. Проверь раздел «Уведомления» в настройках Android. Некоторые устройства не поддерживают историю.")
                .setPositiveButton("Настройки",new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d,int which) {
                        try { host.startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS)); }
                        catch (RuntimeException e) { Toast.makeText(host,"Настройки недоступны",Toast.LENGTH_SHORT).show(); }
                    }
                }).setNegativeButton("Закрыть",null).show();
        }
    }

    // При добавлении переключателя включи его в копию и задай начальное значение в flag().
    private static final String[] FLAGS={"black","native","dim","gradient","compact","mascot","large"};
    private boolean flag(String key) {
        return prefs.getBoolean(key,key.equals("native") || key.equals("mascot"));
    }
    private void toggle(final LinearLayout box, final Dialog dialog, String label,Kind icon,final String key) {
        item(box,label+"  ·  "+(flag(key)?"Вкл":"Выкл"),icon,new View.OnClickListener() {
            public void onClick(View v) {
                prefs.edit().putBoolean(key,!flag(key)).apply();
                refresh();
                render(dialog,box);
            }
        });
    }

    private void backup(final Dialog dialog, final LinearLayout box) {
        final SharedPreferences backup=host.getSharedPreferences(TAG+".backup",0);
        final String[] options={"Сохранить на устройстве","Восстановить копию","Сбросить оформление"};
        new AlertDialog.Builder(host).setTitle("Оформление Serost").setItems(options,new DialogInterface.OnClickListener(){
            public void onClick(DialogInterface d,final int i) {
                if (i==1 && !backup.contains("theme")) {
                    Toast.makeText(host,"Сначала сохрани настройки",Toast.LENGTH_SHORT).show();
                    return;
                }
                new AlertDialog.Builder(host).setTitle(options[i]+"?")
                    .setMessage(i==0?"Будет сохранена одна локальная копия настроек Serost. Предыдущая копия заменится.":"Изменятся только настройки Serost. Аккаунт TikTok останется без изменений.")
                    .setNegativeButton("Отмена",null)
                    .setPositiveButton("Продолжить",new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface confirm,int which) {
                            SharedPreferences.Editor out=(i==0?backup:prefs).edit().clear();
                            if(i!=2) {
                                SharedPreferences in=i==0?prefs:backup;
                                out.putInt("theme",in.getInt("theme",0));
                                for(String key:FLAGS) out.putBoolean(key,i==0?flag(key):in.getBoolean(key,false));
                            }
                            out.apply();
                            refresh();
                            render(dialog,box);
                            Toast.makeText(host,"Готово",Toast.LENGTH_SHORT).show();
                        }
                    }).show();
            }
        }).show();
    }

    private void render(final Dialog dialog,final LinearLayout box) {
        box.removeAllViews();
        boolean black=prefs.getBoolean("black",false);
        box.setBackgroundColor(black ? Color.BLACK : 0xff1a1b24);
        TextView title = new TextView(host);
        title.setText("Serost TT");
        title.setTextColor(color());
        title.setTextSize(23);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(dp(4),0,0,dp(6));
        box.addView(title);
        item(box,"Смена региона",Kind.GLOBE,new View.OnClickListener() {
            public void onClick(View v) {
                if (route("aweme://change_region")) { dialog.dismiss(); return; }
                if (route("//account/setting")) dialog.dismiss();
                Toast.makeText(host,"Аккаунт → Информация об аккаунте → Регион аккаунта, если доступно",Toast.LENGTH_LONG).show();
            }
        });
        caption(box,"Доступные страны определяет TikTok.");
        caption(box,"Акцент  ·  "+NAMES[prefs.getInt("theme",0)]);
        LinearLayout palette = new LinearLayout(host);
        box.addView(palette,-1,-2);
        for (int i=0;i<TINTS.length;i++) {
            final int choice=i;
            FrameLayout cell=new FrameLayout(host);
            cell.setContentDescription(NAMES[i]);
            cell.setSelected(i==prefs.getInt("theme",0));
            TextView dot = new TextView(host);
            dot.setGravity(Gravity.CENTER);
            dot.setTextColor(INK);
            dot.setTextSize(20);
            dot.setText(cell.isSelected()?"✓":"");
            dot.setBackground(rounded(TINTS[i],18));
            cell.addView(dot,new FrameLayout.LayoutParams(dp(34),dp(34),Gravity.CENTER));
            palette.addView(cell,new LinearLayout.LayoutParams(0,dp(50),1));
            cell.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    prefs.edit().putInt("theme",choice).apply();
                    refresh();
                    render(dialog,box);
                }
            });
        }
        item(box,"Чёрный фон  ·  "+(black?"Вкл":"Выкл"),Kind.MOON,new View.OnClickListener() {
            public void onClick(View v) {
                prefs.edit().putBoolean("black",!prefs.getBoolean("black",false)).apply();
                refresh();
                render(dialog,box);
            }
        });
        toggle(box,dialog,"Акцент в TikTok",Kind.DROP,"native");
        toggle(box,dialog,"Приглушить иконки",Kind.MOON,"dim");
        caption(box,"На главном экране меняются стандартные розовые надписи и заливки. Приглушение действует на иконки Tux.");
        caption(box,"Сообщения");
        item(box,"История уведомлений",Kind.CLOCK,new View.OnClickListener() {
            public void onClick(View v) { notifications(); }
        });
        caption(box,"В журнале Android может остаться текст уведомления, если история была включена до его получения.");
        shortcut(box,dialog,"Уведомления чатов",Kind.CHAT,"aweme://im/notification_settings");
        caption(box,"Быстрый доступ");
        shortcut(box,dialog,"Центр активности",Kind.CLOCK,"aweme://pns/activity_center");
        shortcut(box,dialog,"Воспроизведение",Kind.PLAY,"aweme://setting/playback");
        shortcut(box,dialog,"Фоновый звук",Kind.PLAY,"aweme://setting/background_audio");
        shortcut(box,dialog,"Экономия трафика",Kind.DROP,"aweme://setting/datasaver");
        shortcut(box,dialog,"Тема TikTok",Kind.MOON,"aweme://setting/theme");
        shortcut(box,dialog,"Специальные возможности",Kind.SLIDERS,"aweme://setting/accessibility");
        caption(box,"Оформление Serost");
        toggle(box,dialog,"Градиент плашки",Kind.DROP,"gradient");
        toggle(box,dialog,"Показывать кота",Kind.PROFILE,"mascot");
        toggle(box,dialog,"Крупный текст",Kind.TAG,"large");
        toggle(box,dialog,"Компактные строки",Kind.SLIDERS,"compact");
        item(box,"Копия и сброс настроек",Kind.CLOCK,new View.OnClickListener() {
            public void onClick(View v) { backup(dialog,box); }
        });
        TextView done=item(box,"Готово",Kind.DOWN,new View.OnClickListener() {
            public void onClick(View v) { dialog.dismiss(); }
        });
        done.setBackground(rounded(color(),14));
        done.setTextColor(INK);
        done.setCompoundDrawables(null,null,null,null);
        done.setGravity(Gravity.CENTER);
    }

    private void show() {
        Dialog dialog = new Dialog(host,android.R.style.Theme_Holo_Dialog_NoActionBar);
        ScrollView scroll = new ScrollView(host);
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14),dp(18),dp(14),dp(14));
        scroll.addView(box);
        render(dialog,box);
        dialog.setContentView(scroll);
        dialog.setCanceledOnTouchOutside(true);
        dialog.show();
        android.util.DisplayMetrics screen=host.getResources().getDisplayMetrics();
        dialog.getWindow().setLayout(Math.min(dp(448),screen.widthPixels-dp(20)),(int)(screen.heightPixels*0.82f));
    }
}
