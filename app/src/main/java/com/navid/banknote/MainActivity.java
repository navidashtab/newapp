package com.navid.banknote;

import android.app.*;
import android.content.*;
import android.content.ClipboardManager;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.*;
import android.text.method.NumberKeyListener;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.math.*;
import java.util.*;
import org.json.*;

public final class MainActivity extends Activity {
    static final Locale FA = new Locale("fa", "IR");
    static final String[] IR = {"2000000","1000000","500000","100000","50000"};
    final Map<String,Ledger> books = new HashMap<>();
    final List<String> units = new ArrayList<>();
    static final class Ledger {
        String[] values = new String[5];
        String[][] counts = new String[5][2];
    }
    SharedPreferences prefs;
    JSONObject old, savedBooks;
    String unit, theme, wordUnit;
    Ledger book;
    String[] draft;
    LinearLayout root;
    TextView total, pieces;
    String copyTotal;
    boolean dark;
    int ink, surface, panel, accent, buttonInk;
    Typeface font;
    NativeTools tools;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("MyAppPrefs", MODE_PRIVATE);
        try { old = new JSONObject(prefs.getString("v2_state", "{}")); }
        catch (JSONException e) { old = new JSONObject(); }
        savedBooks = old.optJSONObject("cashLedgers");
        if (savedBooks == null) savedBooks = new JSONObject();
        JSONArray list = old.optJSONArray("cashUnits");
        if (list != null) for (int i=0; i<list.length() && units.size()<3; i++) {
            String code = list.optString(i); if (validCode(code) && !units.contains(code)) units.add(code);
        }
        if (units.isEmpty()) Collections.addAll(units,"IRT","IRR");
        String fallback = old.optString("unit",prefs.getBoolean("currency_type",true)?"toman":"rial").equals("rial")?"IRR":"IRT";
        unit = old.optString("cashUnit",fallback);
        if (!units.contains(unit)) unit = units.contains(fallback)?fallback:units.get(0);
        theme = old.optString("theme","system"); wordUnit = old.optString("wordsCurrency","IRT");
        if (!validCode(wordUnit)) wordUnit="IRT";
        font = Typeface.createFromAsset(getAssets(),"vazir.ttf");
        book = ledger(unit); tools = new NativeTools(this); render();
    }
    static boolean iran(String code) { return "IRT".equals(code)||"IRR".equals(code); }
    static String key(String code) { return iran(code)?"IR":code; }
    static boolean validCode(String code) { return code != null && code.matches("[A-Z]{3}"); }
    static int precision(String code) {
        if (iran(code)) return code.equals("IRT")?1:0;
        try { return Math.max(0,Currency.getInstance(code).getDefaultFractionDigits()); }
        catch (IllegalArgumentException e) { return 2; }
    }
    static String name(String code) {
        switch(code) {
            case "IRT": return "تومان"; case "IRR": return "ریال";
            case "USD": return "دلار آمریکا"; case "GBP": return "پوند بریتانیا";
            case "EUR": return "یورو"; case "TRY": return "لیر ترکیه";
            case "IQD": return "دینار عراق"; case "KWD": return "دینار کویت";
            case "AED": return "درهم امارات"; case "SAR": return "ریال عربستان";
            default: try { return Currency.getInstance(code).getDisplayName(FA); }
            catch (IllegalArgumentException e) { return code; }
        }
    }
    private Ledger ledger(String code) {
        String k=key(code); if(books.containsKey(k)) return books.get(k);
        JSONObject entry=iran(code)?old:savedBooks.optJSONObject(k);
        if(entry==null) entry=new JSONObject();
        JSONArray values=entry.optJSONArray("values"), counts=entry.optJSONArray("counts"), legacy=old.optJSONArray("legacy");
        boolean toman=!old.optString("unit",prefs.getBoolean("currency_type",true)?"toman":"rial").equals("rial");
        int[] presets = code.equals("USD")||code.equals("EUR")?new int[]{100,50,20,10,5}:code.equals("GBP")?new int[]{50,20,10,5,0}:code.equals("TRY")?new int[]{200,100,50,20,10}:new int[5];
        Ledger result=new Ledger();
        for(int i=0;i<5;i++){
            String amount=values==null?"":values.optString(i);
            if(!amount.matches("[0-9]{1,19}")) {
                String previous=iran(code)?take(latin(legacy==null?prefs.getString("a"+(i+1),""):legacy.optString(i)).replaceAll("[^0-9]",""),18):"";
                amount=iran(code)?(previous.isEmpty()?IR[i]:previous+(toman?"0":"")):BigInteger.valueOf(presets[i]).multiply(BigInteger.TEN.pow(precision(code))).toString();
            }
            result.values[i]=number(amount).toString();
            JSONArray row=counts==null?null:counts.optJSONArray(i);
            for(int j=0;j<2;j++) result.counts[i][j]=row==null?"":normalize(row.optString(j),18,0);
        }
        books.put(k,result); return result;
    }
    void save() {
        try {
            Ledger ir=ledger("IRT");
            for(Map.Entry<String,Ledger> pair:books.entrySet()){
                Ledger l=pair.getValue(); JSONArray c=new JSONArray();
                for(String[] row:l.counts)c.put(new JSONArray(Arrays.asList(row)));
                JSONObject obj=new JSONObject().put("values",new JSONArray(Arrays.asList(l.values))).put("counts",c);
                savedBooks.put(pair.getKey(),obj);
            }
            JSONObject obj = new JSONObject().put("values",new JSONArray(Arrays.asList(ir.values)))
                .put("counts",savedBooks.getJSONObject("IR").getJSONArray("counts")).put("cashLedgers",savedBooks)
                .put("unit",unit.equals("IRR")?"rial":"toman").put("cashUnit",unit).put("cashUnits",new JSONArray(units))
                .put("theme",theme).put("wordsCurrency",wordUnit);
            prefs.edit().putString("v2_state",obj.toString()).apply();
        } catch (JSONException e) { toast("ذخیرهٔ تنظیمات انجام نشد."); }
    }
    static String latin(String s) {
        StringBuilder b=new StringBuilder();
        for(char c:s.toCharArray()) b.append(c>='۰'&&c<='۹'?(char)('0'+c-'۰'):c>='٠'&&c<='٩'?(char)('0'+c-'٠'):c);
        return b.toString();
    }
    static String local(String s) {
        StringBuilder b=new StringBuilder(); for(char c:s.toCharArray()) b.append(c>='0'&&c<='9'?(char)('۰'+c-'0'):c); return b.toString();
    }
    static String fmt(String s) { return local(s.replaceAll("(?<=[0-9])(?=(?:[0-9]{3})+(?:\\.|$))","٬").replace('.', '٫')); }
    static String take(String s,int n) { return s.substring(0,Math.min(s.length(),n)); }
    static String normalize(String s,int digits,int decimals) {
        String raw=latin(s).replace('٫','.'); int dot=raw.indexOf('.');
        if(decimals==0||dot<0) return take(raw.replaceAll("[^0-9]",""),digits);
        return take(raw.substring(0,dot).replaceAll("[^0-9]",""),digits)+"."+take(raw.substring(dot+1).replaceAll("[^0-9]",""),decimals);
    }
    static BigInteger number(String s) { return s.isEmpty()?BigInteger.ZERO:new BigInteger(s); }
    static BigInteger minor(String s,int p) { return s.isEmpty()||s.equals(".")?BigInteger.ZERO:new BigDecimal(s).movePointRight(p).toBigInteger(); }
    static String display(BigInteger n,int p) { return new BigDecimal(n,p).stripTrailingZeros().toPlainString(); }
    int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
    LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);return l;}
    LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    void weighted(LinearLayout row,View item,float weight){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,weight);p.setMargins(dp(2),0,dp(2),0);row.addView(item,p);}
    TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTypeface(font);t.setTextColor(ink);t.setTextSize(size);t.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);return t;}
    Button button(String s,Runnable action){Button b=new Button(this);b.setAllCaps(false);b.setTypeface(font);b.setText(s);b.setTextSize(13);b.setTextColor(buttonInk);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(accent));b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(5),0,dp(5),0);b.setOnClickListener(v->action.run());return b;}
    GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    EditText field(String label, String value, int decimals, boolean signed, boolean numeric){
        EditText e=new EditText(this);e.setTypeface(font);e.setTextColor(ink);e.setHintTextColor(dark?0xffc6bccf:0xff655c70);e.setTextSize(15);e.setContentDescription(label);e.setSingleLine(true);
        if(numeric){
            final String chars="0123456789۰۱۲۳۴۵۶۷۸۹٠١٢٣٤٥٦٧٨٩٬,"+(decimals>0?".٫":"")+(signed?"+−-":"");
            e.setKeyListener(new NumberKeyListener(){@Override protected char[] getAcceptedChars(){return chars.toCharArray();}
                @Override public int getInputType(){return InputType.TYPE_CLASS_NUMBER|(decimals>0?InputType.TYPE_NUMBER_FLAG_DECIMAL:0)|(signed?InputType.TYPE_NUMBER_FLAG_SIGNED:0);}});
            e.setTextDirection(View.TEXT_DIRECTION_LTR);e.setGravity(Gravity.CENTER);e.setHint("۰");
        } else e.setHint(label);
        e.setText(value); return e;
    }
    interface Change { void accept(String value); }
    static void watch(EditText e,Change f) {
        e.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){} public void onTextChanged(CharSequence s,int start,int before,int count){} public void afterTextChanged(Editable s){f.accept(s.toString());}});
    }
    private EditText cashField(String label,String value,int digits,int p,Change update){
        EditText e=field(label,fmt(value),p,false,true); final boolean[] busy={false};
        watch(e,raw->{if(busy[0])return;int at=Math.max(0,e.getSelectionStart());String n=normalize(raw,digits,p), shown=fmt(n);
            if(!raw.equals(shown)){
                int left=normalize(raw.substring(0,Math.min(at,raw.length())),digits,p).length(), pos=0;
                while(pos<shown.length()&&left>0){if(shown.charAt(pos++)!='٬')left--;}
                busy[0]=true;e.setText(shown);e.setSelection(pos);busy[0]=false;
            }
            update.accept(n);calc();
        }); return e;
    }
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    void copy(String s){if(s==null||s.isEmpty())return;ClipboardManager c=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);if(c!=null){c.setPrimaryClip(ClipData.newPlainText("BankNote",s));if(Build.VERSION.SDK_INT<33)toast("کپی شد");}}
    void hideKeyboard(){View v=getCurrentFocus();if(v!=null){((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(v.getWindowToken(),0);v.clearFocus();}}
    void commit(){if(draft!=null){for(int i=0;i<5;i++)book.values[i]=minor(draft[i],precision(unit)).toString();draft=null;save();}}
    void select(String code){hideKeyboard();commit();unit=code;book=ledger(code);save();render();}
    @Override public void onConfigurationChanged(Configuration config){super.onConfigurationChanged(config);boolean next=darkMode();if(next!=dark){tools.close();render();}}
    boolean darkMode(){return theme.equals("dark")||theme.equals("system")&&(getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;}
    AlertDialog.Builder dialog(){return new AlertDialog.Builder(this,dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert);}
    void calc(){BigInteger n=BigInteger.ZERO, cash=BigInteger.ZERO;int p=precision(unit);
        for(int i=0;i<5;i++){BigInteger count=number(book.counts[i][0]).multiply(BigInteger.valueOf(100)).add(number(book.counts[i][1]));n=n.add(count);cash=cash.add(count.multiply(draft==null?number(book.values[i]):minor(draft[i],p)));}
        copyTotal=fmt(display(cash,p))+" "+name(unit);total.setText(copyTotal);pieces.setText(fmt(n.toString())+" برگ");
    }
    void render(){
        dark=darkMode();ink=dark?0xfff4ebff:0xff241831;surface=dark?0xff181321:0xfffaf6ff;panel=dark?0xff2c2140:0xffeee2ff;accent=dark?0xffcba9ff:0xff62409c;buttonInk=dark?0xff221432:Color.WHITE;
        getWindow().setStatusBarColor(Build.VERSION.SDK_INT>=23?surface:0xff181321);getWindow().setNavigationBarColor(Build.VERSION.SDK_INT>=26?surface:0xff181321);
        getWindow().getDecorView().setSystemUiVisibility(dark?0:(Build.VERSION.SDK_INT>=23?View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR:0)|(Build.VERSION.SDK_INT>=26?View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0));
        root=column();root.setPadding(dp(10),dp(4),dp(10),dp(4));root.setBackgroundColor(surface);root.setFocusableInTouchMode(true);setContentView(root);
        LinearLayout bar=row();weighted(bar,text("بانک‌نوت",20),1.2f);weighted(bar,button("ابزارها",()->{hideKeyboard();tools.menu();}),1);weighted(bar,button(dark?"روشن":"تاریک",()->{hideKeyboard();theme=dark?"light":"dark";save();render();}),0.8f);weighted(bar,button("راهنما",()->dialog().setTitle("راهنما و درباره").setMessage("هر بسته ۱۰۰ برگ است. برای تغییر مبلغ هر ردیف، ویرایش مبالغ را بزنید.\n\nنوشته‌شده توسط نوید آشتاب").setPositiveButton("بستن",null).show()),0.8f);root.addView(bar);
        LinearLayout summary=column();summary.setBackground(bg(panel,16));summary.setPadding(dp(12),0,dp(12),dp(6));LinearLayout head=row();weighted(head,text("مجموع وجه نقد",15),2);weighted(head,button("کپی مجموع",()->copy(copyTotal)),1);summary.addView(head);
        total=text("",25);total.setTextIsSelectable(true);summary.addView(total);pieces=text("",14);summary.addView(pieces);root.addView(summary);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));LinearLayout fields=column();scroll.addView(fields);
        fields.addView(text("ورودی اسکناس‌ها · هر بسته ۱۰۰ برگ",15));LinearLayout tabs=row();for(String u:units){Button b=button(name(u),()->select(u));b.setEnabled(!u.equals(unit));if(u.equals(unit)){b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(panel));b.setTextColor(ink);}weighted(tabs,b,1);}fields.addView(tabs);
        LinearLayout header=row();for(String s:new String[]{"مبلغ اسکناس","بسته","قطعه"}){TextView h=text(s,14);h.setGravity(Gravity.CENTER);weighted(header,h,s.equals("مبلغ اسکناس")?1.5f:1);}fields.addView(header);
        EditText first=null;
        for(int i=0;i<5;i++){final int idx=i;int p=precision(unit);LinearLayout line=row();String label="، ردیف "+local(Integer.toString(i+1));
            if(draft==null){TextView amount=text(fmt(display(number(book.values[i]),p)),15);amount.setGravity(Gravity.CENTER);weighted(line,amount,1.5f);}
            else {EditText e=cashField("مبلغ اسکناس"+label,draft[i],19-p,p,s->draft[idx]=s);weighted(line,e,1.5f);if(i==0)first=e;}
            for(int j=0;j<2;j++){final int slot=j;weighted(line,cashField((j==0?"بسته":"قطعه")+label,book.counts[i][j],18,0,s->{book.counts[idx][slot]=s;save();}),1);}fields.addView(line);
        }
        LinearLayout actions=row();final EditText focus=first;
        weighted(actions,button(draft==null?"ویرایش مبالغ":"ذخیره مبالغ",()->{hideKeyboard();if(draft!=null){commit();render();toast("مبالغ ذخیره شد");}else{draft=new String[5];for(int i=0;i<5;i++)draft[i]=display(number(book.values[i]),precision(unit));render();EditText e=(EditText)root.findViewWithTag("firstDenom");if(e!=null){e.requestFocus();e.selectAll();e.post(()->((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(e,InputMethodManager.SHOW_IMPLICIT));}}}),1);
        if(focus!=null)focus.setTag("firstDenom");
        weighted(actions,button("پاک کردن شمارش",()->{hideKeyboard();dialog().setTitle("پاک کردن شمارش؟").setMessage("فقط تعداد بسته‌ها و قطعه‌ها پاک می‌شود.").setNegativeButton("انصراف",null).setPositiveButton("پاک کردن",(d,w)->{for(String[] r:book.counts)Arrays.fill(r,"");save();render();}).show();}),1);fields.addView(actions);root.requestFocus();calc();
    }
}
