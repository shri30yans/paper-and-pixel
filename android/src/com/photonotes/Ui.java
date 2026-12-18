package com.photonotes;
import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
final class Ui {
 static final int INK=Color.rgb(24,39,47),MUTED=Color.rgb(99,116,121),ACCENT=Color.rgb(23,105,105),PAPER=Color.rgb(244,247,246);
 static int dp(Activity a,int v){return (int)(v*a.getResources().getDisplayMetrics().density+.5f);}
 static GradientDrawable shape(Activity a,int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(a,radius));return d;}
 static TextView text(Activity a,String text,int size,boolean bold){TextView v=new TextView(a);v.setText(text);v.setTextSize(size);v.setTextColor(bold?INK:MUTED);if(bold)v.setTypeface(Typeface.create("sans-serif-medium",0));return v;}
 static Button button(Activity a,String text,boolean primary){Button b=new Button(a);b.setText(text);b.setAllCaps(false);b.setTextSize(14);b.setTextColor(primary?Color.WHITE:ACCENT);b.setBackground(shape(a,primary?ACCENT:Color.WHITE,12));return b;}
 static void insets(View root){root.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);if(Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets x=i.getInsets(android.view.WindowInsets.Type.systemBars()|android.view.WindowInsets.Type.displayCutout()|android.view.WindowInsets.Type.ime());v.setPadding(x.left,x.top,x.right,x.bottom);return i;});}
}
