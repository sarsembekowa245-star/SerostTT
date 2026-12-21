package ru.serost.panel;

import android.app.Activity;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.ColorDrawable;
import android.view.*;
import android.widget.*;
import java.util.WeakHashMap;

/** Only styles visible native controls. Never reads labels, chat text or image contents. */
public final class Appearance implements ViewTreeObserver.OnGlobalLayoutListener, Runnable {
    private static final WeakHashMap<View,Boolean> attached = new WeakHashMap<>();
    // Слабые ключи позволяют вернуть исходный цвет и не удерживают удалённые элементы ленты.
    private final WeakHashMap<TextView,ColorStateList> labels = new WeakHashMap<>();
    private final WeakHashMap<View,Integer> fills = new WeakHashMap<>();
    private final WeakHashMap<View,Float> dimmed = new WeakHashMap<>();
    private final View root;
    private final SharedPreferences prefs;
    private boolean pending;
    private int accent,previous,remaining;
    private boolean enabled,dim;

    public static void attach(Activity activity) {
        try {
            View view = activity.getWindow().getDecorView();
            if (attached.containsKey(view)) return;
            Appearance observer = new Appearance(activity,view);
            view.getViewTreeObserver().addOnGlobalLayoutListener(observer);
            attached.put(view,true);
            observer.onGlobalLayout();
        } catch (RuntimeException error) {
            android.util.Log.w("SerostTT","Appearance unavailable",error);
        }
    }

    private Appearance(Activity activity, View view) {
        root=view;
        prefs=activity.getSharedPreferences(SettingsRow.TAG,0);
    }

    public void onGlobalLayout() {
        if (!pending && root.getWindowVisibility()==View.VISIBLE) {
            pending=true;
            root.postDelayed(this,180);
        }
    }

    public void run() {
        pending=false;
        if (root.getWindowToken()==null || root.getWindowVisibility()!=View.VISIBLE) return;
        try {
            previous=accent;
            accent=SettingsRow.TINTS[prefs.getInt("theme",0)];
            enabled=prefs.getBoolean("native",true);
            dim=prefs.getBoolean("dim",false);
            remaining=1600;
            visit(root,0);
        } catch(RuntimeException ignored) { /* Custom widgets may reject styling. */ }
    }

    private boolean primary(int color) {
        return color==0xfffe2c55 || color==0xffff2c55 || color==0xfffe2c56;
    }

    private void visit(View v,int depth) {
        if (depth>60 || --remaining<0 || v.getVisibility()!=View.VISIBLE || v instanceof EditText) return;
        if (v instanceof TextView) {
            TextView t=(TextView)v;
            int current=t.getCurrentTextColor();
            ColorStateList original=labels.get(t);
            if (original!=null && current!=previous && current!=accent) {
                labels.remove(t);
                original=null;
            }
            if (enabled && (primary(current)||original!=null)) {
                if (original==null) labels.put(t,t.getTextColors());
                if (current!=accent) t.setTextColor(accent);
            } else if (original!=null) {
                t.setTextColor(original);
                labels.remove(t);
            }
        }
        if (v.getBackground() instanceof ColorDrawable) {
            ColorDrawable bg=(ColorDrawable)v.getBackground();
            int current=bg.getColor();
            Integer original=fills.get(v);
            if (original!=null && current!=previous && current!=accent) {
                fills.remove(v);
                original=null;
            }
            if (enabled && (primary(current)||original!=null)) {
                if (original==null) fills.put(v,current);
                if (current!=accent) ((ColorDrawable)bg.mutate()).setColor(accent);
            } else if (original!=null) {
                ((ColorDrawable)bg.mutate()).setColor(original);
                fills.remove(v);
            }
        }
        if (v.getClass().getName().equals("com.bytedance.tux.icon.TuxIconView")) {
            if (dim && v.getAlpha()==1f) {
                dimmed.put(v,1f);
                v.setAlpha(.64f);
            } else if (!dim && dimmed.remove(v)!=null && v.getAlpha()==.64f) v.setAlpha(1f);
        }
        if (v instanceof ViewGroup) {
            ViewGroup group=(ViewGroup)v;
            for(int i=0;i<group.getChildCount() && remaining>0;i++) visit(group.getChildAt(i),depth+1);
        }
    }
}
