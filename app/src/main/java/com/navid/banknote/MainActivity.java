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
    Typeface font, icons;
    NativeTools tools;
    ScrollView cashScroll;
    static final int BUTTON_RADIUS=24;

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
        icons = Typeface.createFromAsset(getAssets(),"bootstrap-icons.ttf");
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
    LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);l.setClipChildren(false);l.setClipToPadding(false);return l;}
    LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);l.setGravity(Gravity.CENTER_VERTICAL);l.setClipChildren(false);l.setClipToPadding(false);return l;}
    void weighted(LinearLayout row,View item,float weight){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,weight);p.setMargins(dp(3),0,dp(3),0);row.addView(item,p);}
    TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTypeface(font);t.setTextColor(ink);t.setTextSize(size);t.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);return t;}
    Button button(String s,Runnable action){
        Button b=new Button(this);b.setAllCaps(false);b.setTypeface(font);b.setText(s);b.setTextSize(13);
        b.setTextColor(buttonInk);b.setBackground(pressable(accent,BUTTON_RADIUS,false));b.setMinimumWidth(0);b.setMinWidth(0);
        b.setStateListAnimator(null); b.setElevation(0); b.setGravity(Gravity.CENTER);
        b.setMinimumHeight(dp(48));b.setMinHeight(dp(48));b.setPadding(dp(12),dp(8),dp(12),dp(8));b.setOnClickListener(v->action.run());return b;
    }
    void iconLabel(TextView v,int glyph,String label){
        String icon=String.valueOf((char)glyph);
        SpannableString s=new SpannableString(label.isEmpty()?icon:icon+"  "+label);
        s.setSpan(new android.text.style.MetricAffectingSpan(){
            @Override public void updateDrawState(TextPaint p){p.setTypeface(icons);}
            @Override public void updateMeasureState(TextPaint p){p.setTypeface(icons);}
        },0,1,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);v.setText(s);
    }
    Button iconButton(int glyph,String label,Runnable action){
        Button b=button(label,action);iconLabel(b,glyph,"");b.setTextSize(18);b.setContentDescription(label);
        if(Build.VERSION.SDK_INT>=26)b.setTooltipText(label);
        b.setWidth(dp(48));b.setBackground(pressable(fieldColor(),BUTTON_RADIUS,true));b.setTextColor(ink);return b;
    }
    void lift(View view,float height){
        view.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        view.setElevation(dp(height));
        if(Build.VERSION.SDK_INT>=28){view.setOutlineAmbientShadowColor(0xff352354);view.setOutlineSpotShadowColor(0xff352354);}
    }
    GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    int border(){return dark?0xff614e76:0xffd9cbe8;}
    int fieldColor(){return dark?0xff21192d:0xffffffff;}
    GradientDrawable outlined(int color,int radius,int stroke,int width){GradientDrawable d=bg(color,radius);d.setStroke(dp(width),stroke);return d;}
    android.graphics.drawable.Drawable pressable(int color,int radius,boolean bordered){
        return new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(color==accent?0x33000000:(dark?0x33ffffff:0x2262409c)),bordered?outlined(color,radius,border(),1):bg(color,radius),null);
    }
    void spaced(LinearLayout parent,View child,int top){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(top);parent.addView(child,p);}
    void compactOnKeyboard(LinearLayout screen,View... hide){
        if(Build.VERSION.SDK_INT>=30){
            screen.setOnApplyWindowInsetsListener((v,insets)->{setCompact(insets.isVisible(WindowInsets.Type.ime()),hide);return insets;});
            screen.requestApplyInsets();
        }else{
            final int[] full={0,0};final android.graphics.Rect visible=new android.graphics.Rect();
            final View decor=getWindow().getDecorView();
            screen.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener(){
                @Override public void onGlobalLayout(){
                    if(root!=screen){screen.getViewTreeObserver().removeOnGlobalLayoutListener(this);return;}
                    decor.getWindowVisibleDisplayFrame(visible);
                    if(screen.getWidth()!=full[1]){full[0]=0;full[1]=screen.getWidth();}
                    full[0]=Math.max(full[0],visible.height());
                    setCompact(Math.max(full[0],decor.getHeight())-visible.height()>dp(130),hide);
                }
            });
        }
    }
    private void setCompact(boolean compact,View[] hide){int visibility=compact?View.GONE:View.VISIBLE;for(View v:hide)if(v.getVisibility()!=visibility)v.setVisibility(visibility);}
    EditText field(String label, String value, int decimals, boolean signed, boolean numeric){
        EditText e=new EditText(this);e.setTypeface(font);e.setTextColor(ink);e.setHintTextColor(dark?0xffc6bccf:0xff655c70);e.setTextSize(15);e.setContentDescription(label);e.setSingleLine(true);
        if(numeric){
            final String chars="0123456789۰۱۲۳۴۵۶۷۸۹٠١٢٣٤٥٦٧٨٩٬,"+(decimals>0?".٫":"")+(signed?"+−-":"");
            e.setKeyListener(new NumberKeyListener(){@Override protected char[] getAcceptedChars(){return chars.toCharArray();}
                @Override public int getInputType(){return InputType.TYPE_CLASS_NUMBER|(decimals>0?InputType.TYPE_NUMBER_FLAG_DECIMAL:0)|(signed?InputType.TYPE_NUMBER_FLAG_SIGNED:0);}});
            e.setTextDirection(View.TEXT_DIRECTION_LTR);e.setGravity(Gravity.CENTER);e.setHint("۰");
        } else e.setHint(label);
        android.graphics.drawable.StateListDrawable states=new android.graphics.drawable.StateListDrawable();
        states.addState(new int[]{android.R.attr.state_focused},outlined(fieldColor(),11,accent,2));
        states.addState(new int[]{},outlined(fieldColor(),11,border(),1));
        e.setBackground(states);e.setMinHeight(dp(44));e.setPadding(dp(6),0,dp(6),0);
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
    void toggleTheme(){
        hideKeyboard();
        final FrameLayout content=findViewById(android.R.id.content);
        View previous=content.findViewWithTag("themeOverlay");if(previous!=null){previous.animate().cancel();content.removeView(previous);}
        final int y=cashScroll.getScrollY();
        android.graphics.Bitmap frame=null;
        if(root.getWidth()>0 && root.getHeight()>0 && (long)root.getWidth()*root.getHeight()<=5000000L){
            frame=android.graphics.Bitmap.createBitmap(root.getWidth(),root.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);
            root.draw(new android.graphics.Canvas(frame));
        }
        theme=dark?"light":"dark";save();render();
        final ScrollView next=cashScroll;next.post(()->next.scrollTo(0,y));
        if(frame!=null){
            ImageView overlay=new ImageView(this);overlay.setTag("themeOverlay");overlay.setImageBitmap(frame);
            overlay.setScaleType(ImageView.ScaleType.FIT_XY);overlay.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            content.addView(overlay,new FrameLayout.LayoutParams(-1,-1));
            overlay.animate().alpha(0f).setDuration(280).setInterpolator(new android.view.animation.DecelerateInterpolator()).withEndAction(()->content.removeView(overlay)).start();
        }
    }
    void render(){
        dark=darkMode();ink=dark?0xfff4edff:0xff241831;surface=dark?0xff181320:0xfff8f6fc;panel=dark?0xff302343:0xffeee7fa;accent=dark?0xffd6bbff:0xff6039a1;buttonInk=dark?0xff27163f:Color.WHITE;
        getWindow().setStatusBarColor(Build.VERSION.SDK_INT>=23?surface:0xff181321);getWindow().setNavigationBarColor(Build.VERSION.SDK_INT>=26?surface:0xff181321);
        getWindow().getDecorView().setSystemUiVisibility(dark?0:(Build.VERSION.SDK_INT>=23?View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR:0)|(Build.VERSION.SDK_INT>=26?View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0));
        root=column();root.setPadding(dp(14),dp(6),dp(14),0);root.setBackgroundColor(surface);root.setFocusableInTouchMode(true);setContentView(root);
        LinearLayout bar=row();TextView title=text("بانک‌نوت",20);title.setTypeface(font,Typeface.BOLD);weighted(bar,title,1);
        bar.addView(iconButton(0xf5db,"ابزارها",()->{hideKeyboard();tools.menu();}));
        Button themeButton=iconButton(dark?0xf5a2:0xf496,dark?"حالت روشن":"حالت تاریک",this::toggleTheme);
        LinearLayout.LayoutParams themeParams=new LinearLayout.LayoutParams(dp(48),-2);themeParams.setMargins(dp(5),0,dp(5),0);bar.addView(themeButton,themeParams);
        bar.addView(iconButton(0xf505,"راهنما",()->dialog().setTitle("راهنما و درباره").setMessage("هر بسته ۱۰۰ برگ است. برای تغییر مبلغ هر ردیف، ویرایش مبالغ را بزنید.\n\nنوشته‌شده توسط نوید آشتاب").setPositiveButton("بستن",null).show()));spaced(root,bar,4);
        LinearLayout summary=column();summary.setBackground(outlined(panel,28,border(),1));summary.setPadding(dp(16),dp(6),dp(16),dp(8));lift(summary,3);
        TextView caption=text("مجموع وجه نقد",14);summary.addView(caption);
        LinearLayout head=row();total=text("",25);total.setTypeface(font,Typeface.BOLD);total.setTextIsSelectable(true);weighted(head,total,1);head.addView(iconButton(0xf759,"کپی مجموع",()->copy(copyTotal)));summary.addView(head);
        pieces=text("",13);summary.addView(pieces);spaced(root,summary,10);
        ScrollView scroll=cashScroll=new ScrollView(this);scroll.setFillViewport(false);scroll.setClipToPadding(false);scroll.setVerticalScrollBarEnabled(false);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));LinearLayout fields=column();fields.setPadding(0,dp(4),0,dp(18));scroll.addView(fields);
        TextView intro=text("ورودی اسکناس‌ها · هر بسته ۱۰۰ برگ",14);spaced(fields,intro,7);
        LinearLayout tabs=row();for(String u:units){Button b=button(name(u),()->select(u));
            boolean active=u.equals(unit);b.setEnabled(!active);b.setSelected(active);
            if(!active){b.setBackground(pressable(fieldColor(),BUTTON_RADIUS,true));b.setTextColor(ink);}weighted(tabs,b,1);}spaced(fields,tabs,6);
        LinearLayout header=row();for(String s:new String[]{"مبلغ اسکناس","بسته","قطعه"}){TextView h=text(s,14);h.setGravity(Gravity.CENTER);weighted(header,h,s.equals("مبلغ اسکناس")?1.5f:1);}fields.addView(header);
        EditText first=null;
        for(int i=0;i<5;i++){final int idx=i;int p=precision(unit);LinearLayout line=row();String label="، ردیف "+local(Integer.toString(i+1));
            if(draft==null){TextView amount=text(fmt(display(number(book.values[i]),p)),15);amount.setGravity(Gravity.CENTER);amount.setMinHeight(dp(44));amount.setPadding(dp(4),0,dp(4),0);amount.setBackground(outlined(panel,11,border(),1));weighted(line,amount,1.5f);}
            else {EditText e=cashField("مبلغ اسکناس"+label,draft[i],19-p,p,s->draft[idx]=s);weighted(line,e,1.5f);if(i==0)first=e;}
            for(int j=0;j<2;j++){final int slot=j;weighted(line,cashField((j==0?"بسته":"قطعه")+label,book.counts[i][j],18,0,s->{book.counts[idx][slot]=s;save();}),1);}spaced(fields,line,4);
        }
        LinearLayout actions=row();actions.setPadding(0,dp(3),0,dp(8));final EditText focus=first;
        weighted(actions,button(draft==null?"ویرایش مبالغ":"ذخیره مبالغ",()->{hideKeyboard();if(draft!=null){commit();render();toast("مبالغ ذخیره شد");}else{draft=new String[5];for(int i=0;i<5;i++)draft[i]=display(number(book.values[i]),precision(unit));render();EditText e=(EditText)root.findViewWithTag("firstDenom");if(e!=null){e.requestFocus();e.selectAll();e.post(()->((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(e,InputMethodManager.SHOW_IMPLICIT));}}}),1);
        if(focus!=null)focus.setTag("firstDenom");
        weighted(actions,button("پاک کردن شمارش",()->{hideKeyboard();dialog().setTitle("پاک کردن شمارش؟").setMessage("فقط تعداد بسته‌ها و قطعه‌ها پاک می‌شود.").setNegativeButton("انصراف",null).setPositiveButton("پاک کردن",(d,w)->{for(String[] r:book.counts)Arrays.fill(r,"");save();render();}).show();}),1);spaced(fields,actions,8);
        Button primary=(Button)actions.getChildAt(0);
        iconLabel(primary,draft==null?0xf4ca:0xf272,draft==null?"ویرایش مبالغ":"ذخیره مبالغ");
        Button clear=(Button)actions.getChildAt(1);iconLabel(clear,0xf78b,"پاک کردن شمارش");clear.setBackground(pressable(fieldColor(),BUTTON_RADIUS,true));clear.setTextColor(ink);
        for(Button b:new Button[]{primary,clear}){b.setMinHeight(dp(52));b.setPadding(dp(12),dp(9),dp(12),dp(9));lift(b,b==primary?4:2);}
        compactOnKeyboard(root,bar,caption,pieces,intro,tabs);root.requestFocus();calc();
    }
}
