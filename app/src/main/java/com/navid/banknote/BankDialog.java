package com.navid.banknote;

import android.app.Dialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** BankNote's own dialog chrome, shared by forms, pickers and confirmations. */
final class BankDialog {
    private final MainActivity a;
    private String title, message, negative, positive;
    private View body;
    private boolean fixedBody;
    private View[] headerActions=new View[0];
    private DialogInterface.OnClickListener onNegative, onPositive;
    BankDialog(MainActivity a){this.a=a;}
    BankDialog setTitle(String value){title=value;return this;}
    BankDialog setMessage(String value){message=value;return this;}
    BankDialog setView(View value){body=value;return this;}
    BankDialog setFixedBody(View value){body=value;fixedBody=true;return this;}
    BankDialog setHeaderActions(View... actions){headerActions=actions;return this;}
    BankDialog setNegativeButton(String label,DialogInterface.OnClickListener action){negative=label;onNegative=action;return this;}
    BankDialog setPositiveButton(String label,DialogInterface.OnClickListener action){positive=label;onPositive=action;return this;}

    Dialog show(){
        Dialog dialog=new Dialog(a);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout card=a.column();card.setFocusableInTouchMode(true);
        card.setPadding(a.dp(16),a.dp(14),a.dp(16),a.dp(14));
        card.setBackground(a.outlined(a.surface,30,a.border(),1));
        LinearLayout header=a.row();header.setPadding(a.dp(12),a.dp(9),a.dp(12),a.dp(9));header.setBackground(a.bg(a.panel,22));
        TextView heading=a.text(title,18);heading.setTypeface(a.font,Typeface.BOLD);if(android.os.Build.VERSION.SDK_INT>=28)heading.setAccessibilityHeading(true);
        a.weighted(header,heading,1);for(View action:headerActions)header.addView(action);card.addView(header);
        if(fixedBody){
            LinearLayout.LayoutParams area=new LinearLayout.LayoutParams(-1,0,1f);area.topMargin=a.dp(10);card.addView(body,area);
        }else if(message!=null||body!=null){
            ScrollView scroll=new ScrollView(a);scroll.setClipToPadding(false);
            LinearLayout content=a.column();content.setPadding(a.dp(2),a.dp(6),a.dp(2),a.dp(8));
            if(message!=null){TextView text=a.text(message,15);text.setLineSpacing(a.dp(3),1f);text.setPadding(a.dp(8),a.dp(6),a.dp(8),a.dp(6));content.addView(text);}
            if(body!=null)content.addView(body,new LinearLayout.LayoutParams(-1,-2));
            scroll.addView(content);LinearLayout.LayoutParams area=new LinearLayout.LayoutParams(-1,-2,1f);area.topMargin=a.dp(7);card.addView(scroll,area);
        }
        LinearLayout actions=a.row();
        if(positive!=null)addAction(actions,a.button(positive,()->finish(dialog,onPositive,DialogInterface.BUTTON_POSITIVE)));
        if(negative!=null||positive==null){
            android.widget.Button back=a.button(negative!=null?negative:"بستن",()->finish(dialog,onNegative,DialogInterface.BUTTON_NEGATIVE));
            if("بازگشت به ابزارها".equals(negative)){a.iconLabel(back,0xf138,negative);back.setContentDescription(negative);}
            if(fixedBody)back.setOnClickListener(v->{((android.view.inputmethod.InputMethodManager)a.getSystemService(android.content.Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(card.getWindowToken(),0);finish(dialog,onNegative,DialogInterface.BUTTON_NEGATIVE);});
            a.tint(back,a.panel,a.ink);addAction(actions,back);
        }
        a.spaced(card,actions,8);
        dialog.setContentView(card);dialog.setCanceledOnTouchOutside(true);
        Window w=dialog.getWindow();w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));w.setGravity(Gravity.CENTER);
        w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);w.setDimAmount(.48f);w.setWindowAnimations(0);
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        dialog.show();int width=a.getResources().getConfiguration().screenWidthDp;w.setLayout(a.dp(Math.min(520,Math.max(1,width-28))),fixedBody?-1:-2);card.requestFocus();
        if(a.animationsOn()){card.setAlpha(0f);card.setScaleX(.96f);card.setScaleY(.96f);card.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(210).start();}
        return dialog;
    }
    private void addAction(LinearLayout row,android.widget.Button button){
        button.setSingleLine(true);button.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,a.dp(48),1);p.setMargins(a.dp(3),0,a.dp(3),0);row.addView(button,p);
    }
    private static void finish(Dialog dialog,DialogInterface.OnClickListener callback,int which){dialog.dismiss();if(callback!=null)callback.onClick(dialog,which);}
}
