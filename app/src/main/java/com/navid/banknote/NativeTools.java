package com.navid.banknote;

import android.app.Dialog;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.math.BigInteger;
import java.text.*;
import java.util.*;
import java.util.regex.*;
import org.json.*;
import static com.navid.banknote.MainActivity.*;

final class NativeTools {
    final MainActivity a;
    Dialog active;
    android.app.Dialog sheet;
    final Handler handler=new Handler(Looper.getMainLooper());
    final List<String> currencies=new ArrayList<>();
    static final String[] TOOLS={"مبدل اعداد","مبلغ به حروف","چک‌یار","اختلاف ساعت","تنظیمات واحد پولی"};
    static final String[] MONTHS="فروردین اردیبهشت خرداد تیر مرداد شهریور مهر آبان آذر دی بهمن اسفند".split(" ");
    static final String[] SMALL="صفر یک دو سه چهار پنج شش هفت هشت نه ده یازده دوازده سیزده چهارده پانزده شانزده هفده هجده نوزده".split(" ");
    static final String[] TENS={"","","بیست","سی","چهل","پنجاه","شصت","هفتاد","هشتاد","نود"};
    static final String[] HUNDREDS={"","صد","دویست","سیصد","چهارصد","پانصد","ششصد","هفتصد","هشتصد","نهصد"};
    static final String[] SCALE={"","هزار","میلیون","میلیارد","تریلیون","کوادریلیون","کوینتیلیون"};
    static final String[] FRACTION={"","دهم","صدم","هزارم","ده‌هزارم","صدهزارم","میلیونیم"};
    static final TimeZone UTC=TimeZone.getTimeZone("UTC");
    static final long DAY=86400000L;
    NativeTools(MainActivity a){this.a=a;
        Collections.addAll(currencies,"IRT","IRR","USD","EUR","GBP","TRY","IQD","KWD","AED","SAR");
        Set<String> more=new HashSet<>(a.units);more.add(a.wordUnit);
        for(Currency c:Currency.getAvailableCurrencies())more.add(c.getCurrencyCode());
        List<String> ordered=new ArrayList<>(more);final Collator fa=Collator.getInstance(FA);
        Collections.sort(ordered,(x,y)->fa.compare(name(x),name(y)));
        for(String code:ordered)if(!currencies.contains(code))currencies.add(code);
    }
    void close(){if(active!=null){active.dismiss();active=null;}if(sheet!=null){sheet.dismiss();sheet=null;}}
    void menu(){
        close();
        android.app.Dialog popup=new android.app.Dialog(a);
        sheet=popup;
        popup.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout box=a.column();
        android.graphics.drawable.GradientDrawable shape=a.bg(a.surface,0);
        float r=a.dp(30);shape.setCornerRadii(new float[]{r,r,r,r,0,0,0,0});
        box.setBackground(shape);box.setPadding(a.dp(18),a.dp(9),a.dp(18),a.dp(16));
        LinearLayout heading=a.row();TextView title=a.text("ابزارهای پولشمار و چکیار",20);title.setTypeface(a.font,android.graphics.Typeface.BOLD);
        a.weighted(heading,title,1);heading.addView(a.iconButton(0xf505,"راهنما",()->{
            popup.dismiss();
            active=a.dialog().setTitle("راهنما و درباره")
                .setMessage("هر بسته ۱۰۰ برگ است. برای تغییر مبلغ هر ردیف، ویرایش مبالغ را بزنید.\n\nنوشته‌شده توسط نوید آشتاب")
                .setNegativeButton("بازگشت به ابزارها",(d,w)->menu()).show();
        }));a.spaced(box,heading,0);
        int[] glyphs={0xf67f,0xf581,0xf360,0xf3ef,0xf56b};
        String[] labels={"مبدل اعداد","مبلغ به حروف","چک‌یار","اختلاف ساعت","واحد پولی"};
        ScrollView list=new ScrollView(a){
            @Override protected void onMeasure(int w,int h){
                int cap=a.dp(Math.max(100,a.getResources().getConfiguration().screenHeightDp-145));
                if(View.MeasureSpec.getMode(h)!=View.MeasureSpec.UNSPECIFIED)cap=Math.min(cap,View.MeasureSpec.getSize(h));
                super.onMeasure(w,View.MeasureSpec.makeMeasureSpec(cap,View.MeasureSpec.AT_MOST));
            }
        };list.setVerticalScrollBarEnabled(false);LinearLayout cards=a.column();list.addView(cards);a.spaced(box,list,2);
        int[] tileColors=a.dark?new int[]{0xff303c75,0xff19493f,0xff54283b,0xff50401f,0xff413267}:new int[]{0xffdce5ff,0xffc4f5e6,0xffffdae4,0xffffe6ad,0xffeaddff};
        int[] iconColors=a.dark?new int[]{0xffc9d4ff,0xffb0f9e5,0xffffcbda,0xffffe5a1,0xffe5d5ff}:new int[]{0xff2d439d,0xff075446,0xff7a2443,0xff634300,0xff58358d};
        List<View> tiles=new ArrayList<>();LinearLayout strip=null;
        for(int i=0;i<TOOLS.length;i++){
            final int index=i;
            if(i%3==0){strip=a.row();strip.setGravity(android.view.Gravity.TOP);a.spaced(cards,strip,10);}
            LinearLayout card=a.column();card.setGravity(android.view.Gravity.TOP|android.view.Gravity.CENTER_HORIZONTAL);card.setMinimumHeight(a.dp(104));card.setPadding(a.dp(2),a.dp(6),a.dp(2),a.dp(4));
            card.setBackground(a.pressable(android.graphics.Color.TRANSPARENT,22,false));
            TextView icon=a.text("",25);a.iconLabel(icon,glyphs[i],"");icon.setGravity(android.view.Gravity.CENTER);icon.setTextColor(iconColors[i]);icon.setBackground(a.bg(tileColors[i],40));
            icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);card.addView(icon,new LinearLayout.LayoutParams(a.dp(60),a.dp(60)));
            TextView name=a.text(labels[i],13);name.setGravity(android.view.Gravity.CENTER);card.addView(name,new LinearLayout.LayoutParams(-1,-2));
            card.setFocusable(true);card.setContentDescription(TOOLS[i]);
            card.setOnClickListener(v->{popup.dismiss();switch(index){case 0:numbers();break;case 1:money();break;case 2:check();break;case 3:world();break;case 4:settings();break;}});
            a.motion(card);a.weighted(strip,card,1);tiles.add(card);
        }
        for(int i=TOOLS.length%3;i>0&&i<3;i++)a.weighted(strip,new View(a),1);
        popup.setContentView(box);popup.setCanceledOnTouchOutside(true);
        android.view.Window w=popup.getWindow();
        w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        w.setGravity(android.view.Gravity.BOTTOM);w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);w.setDimAmount(.4f);w.setWindowAnimations(0);
        popup.setOnDismissListener(d->{if(sheet==popup)sheet=null;});
        popup.show();w.setLayout(-1,-2);
        if(a.animationsOn()){
            box.setTranslationY(a.dp(64));box.setAlpha(0f);
            box.animate().translationY(0f).alpha(1f).setDuration(300).setInterpolator(new android.view.animation.DecelerateInterpolator(1.5f)).start();
            for(int i=0;i<tiles.size();i++){
                View card=tiles.get(i);card.setAlpha(0f);card.setTranslationY(a.dp(18));
                card.animate().alpha(1f).translationY(0f).setStartDelay(35L*i).setDuration(240).start();
            }
        }
    }
    LinearLayout body(){LinearLayout l=a.column();l.setBackgroundColor(a.surface);l.setPadding(a.dp(16),a.dp(8),a.dp(16),a.dp(8));l.setFocusableInTouchMode(true);return l;}
    Dialog show(String title,LinearLayout b,View... actions){
        active=a.dialog().setTitle(title).setHeaderActions(actions).setView(b).setNegativeButton("بازگشت به ابزارها",(d,w)->menu()).show();
        return active;
    }
    TextView output(LinearLayout l){TextView t=a.selectableText("",16);t.setPadding(0,a.dp(4),0,a.dp(4));l.addView(t);return t;}
    Spinner spinner(LinearLayout l, String label, List<String> values,int index){return picker(l,label,values,index,null);}
    Spinner picker(LinearLayout l,String label,List<String> values,int index,List<String> countryCodes){
        TextView caption=a.text(label,14);if(!label.isEmpty())l.addView(caption);
        Spinner s=new Spinner(l.getContext(),Spinner.MODE_DIALOG){
            @Override public void setVisibility(int visibility){super.setVisibility(visibility);caption.setVisibility(visibility);}
            @Override public boolean performClick(){
                if(getCount()==0)return true;
                List<Integer> matches=new ArrayList<>();for(int i=0;i<getCount();i++)matches.add(i);
                ListView choices=new ListView(a);choices.setDividerHeight(0);BaseAdapter adapter=new BaseAdapter(){
                    @Override public int getCount(){return matches.size();}
                    @Override public Integer getItem(int p){return matches.get(p);}
                    @Override public long getItemId(int p){return getItem(p);}
                    @Override public View getView(int p,View reused,android.view.ViewGroup parent){
                        int index=getItem(p);TextView item=a.text(String.valueOf(choiceAt(index)),15);item.setMinHeight(a.dp(48));item.setPadding(a.dp(12),0,a.dp(12),0);
                        if(index==currentChoice())item.setBackground(a.bg(a.panel,16));return item;
                    }
                };choices.setAdapter(adapter);
                int count=Math.min(6,getCount());LinearLayout options=a.column();
                TextView empty=a.text("کشوری پیدا نشد.",15);empty.setGravity(android.view.Gravity.CENTER);empty.setVisibility(View.GONE);
                if(countryCodes!=null){
                    LinearLayout search=a.row();TextView icon=a.text("",18);a.iconLabel(icon,0xf52a,"");icon.setPadding(a.dp(8),0,a.dp(8),0);search.addView(icon);
                    EditText query=a.field("جست‌وجوی کشور","",0,false,false);query.setHint("نام کشور یا کد آن");a.weighted(search,query,1);options.addView(search);
                    watch(query,raw->{String q=searchKey(raw);matches.clear();for(int i=0;i<countryCodes.size();i++){
                        String code=countryCodes.get(i);if(searchKey(region(code)).contains(q)||searchKey(new Locale("",code).getDisplayCountry(Locale.ENGLISH)).contains(q)||searchKey(code).contains(q))matches.add(i);
                    }adapter.notifyDataSetChanged();empty.setVisibility(matches.isEmpty()?View.VISIBLE:View.GONE);choices.setVisibility(matches.isEmpty()?View.GONE:View.VISIBLE);if(!matches.isEmpty())choices.setSelection(0);});
                }
                BankDialog chrome=a.dialog().setTitle(label.isEmpty()?"انتخاب گزینه":label);
                if(countryCodes!=null){
                    LinearLayout.LayoutParams listArea=new LinearLayout.LayoutParams(-1,0,1);listArea.topMargin=a.dp(8);options.addView(choices,listArea);
                    options.addView(empty,new LinearLayout.LayoutParams(-1,0,1));chrome.setFixedBody(options).setNegativeButton("انصراف",null);
                }else{options.addView(choices,new LinearLayout.LayoutParams(-1,a.dp(count*48)));chrome.setView(options);}
                Dialog picker=chrome.show();
                choices.setSelection(Math.max(0,getSelectedItemPosition()));choices.setOnItemClickListener((p,v,i,id)->{
                    if(countryCodes!=null)((android.view.inputmethod.InputMethodManager)a.getSystemService(android.content.Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(options.getWindowToken(),0);
                    setSelection(matches.get(i));picker.dismiss();
                });return true;
            }
            private int sCount(){return getCount();}
            private Object choiceAt(int p){return getItemAtPosition(p);}
            private int currentChoice(){return getSelectedItemPosition();}
        };s.setBackground(a.pressable(a.panel,16,true));s.setContentDescription(label);items(s,values,index);l.addView(s,new LinearLayout.LayoutParams(-1,a.dp(46)));return s;
    }
    void items(Spinner s,List<String> values,int index){
        ArrayAdapter<String> ad=new ArrayAdapter<String>(a,android.R.layout.simple_spinner_dropdown_item,values){
            @Override public View getView(int p,View v,android.view.ViewGroup parent){
                LinearLayout row=a.row();TextView t=a.text(getItem(p),15);a.weighted(row,t,1);
                TextView arrow=a.text("",14);a.iconLabel(arrow,0xf282,"");arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);row.addView(arrow);row.setPadding(a.dp(8),0,a.dp(10),0);return row;
            }
        };
        s.setAdapter(ad);if(index>=0&&index<values.size())s.setSelection(index);
    }
    void listen(Spinner s,Runnable r){s.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
        public void onItemSelected(AdapterView<?> p,View v,int pos,long id){r.run();} public void onNothingSelected(AdapterView<?> p){}
    });}
    Spinner currency(LinearLayout l,String label,String code,boolean optional){
        List<String> labels=new ArrayList<>();if(optional)labels.add("بدون واحد سوم");
        for(String c:currencies)labels.add(name(c)+(c.equals("IRT")||name(c).equals(c)?"":" — "+c));
        return spinner(l,label,labels,Math.max(0,currencies.indexOf(code)+(optional?1:0)));
    }
    String selected(Spinner s,boolean optional){int i=s.getSelectedItemPosition()-(optional?1:0);return i<0?"":currencies.get(i);}
    void buttons(LinearLayout l,Button... buttons){LinearLayout r=a.row();for(Button b:buttons){
        b.setSingleLine(true);b.setEllipsize(android.text.TextUtils.TruncateAt.END);b.setPadding(a.dp(6),0,a.dp(6),0);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,a.dp(48),1);p.setMargins(a.dp(3),0,a.dp(3),0);r.addView(b,p);
    }l.addView(r);}
    interface ToggleChange{void accept(boolean second);}
    void unitToggle(LinearLayout parent,String label,String first,String second,boolean initial,ToggleChange change){
        parent.addView(a.text(label,13));LinearLayout row=a.row();row.setBackground(a.bg(a.panel,14));row.setPadding(a.dp(10),0,a.dp(10),0);
        TextView left=a.text(first,14),right=a.text(second,14);left.setGravity(android.view.Gravity.CENTER);right.setGravity(android.view.Gravity.CENTER);
        Switch toggle=new Switch(a);toggle.setShowText(false);toggle.setChecked(initial);
        int[][] states={{android.R.attr.state_checked},{}};
        toggle.setThumbTintList(new android.content.res.ColorStateList(states,new int[]{a.accent,a.ink}));
        toggle.setTrackTintList(new android.content.res.ColorStateList(states,new int[]{a.accent,a.border()}));
        Runnable mark=()->{boolean on=toggle.isChecked();left.setTypeface(a.font,on?0:1);right.setTypeface(a.font,on?1:0);toggle.setContentDescription(label+": "+(on?second:first));};
        toggle.setOnCheckedChangeListener((v,on)->{mark.run();change.accept(on);});mark.run();
        left.setOnClickListener(v->toggle.setChecked(false));right.setOnClickListener(v->toggle.setChecked(true));
        row.addView(left,new LinearLayout.LayoutParams(0,-1,1));row.addView(toggle,new LinearLayout.LayoutParams(-2,-1));row.addView(right,new LinearLayout.LayoutParams(0,-1,1));
        parent.addView(row,new LinearLayout.LayoutParams(-1,a.dp(48)));
    }
    LinearLayout section(LinearLayout parent){LinearLayout box=a.column();box.setBackground(a.outlined(a.surface,16,a.border(),1));box.setPadding(a.dp(10),a.dp(8),a.dp(10),a.dp(10));a.spaced(parent,box,8);return box;}
    void title(LinearLayout box,String label){TextView t=a.text(label,15);t.setTypeface(a.font,android.graphics.Typeface.BOLD);a.spaced(box,t,4); }
    Button action(int glyph,String label,Runnable click){Button b=a.button(label,click);a.iconLabel(b,glyph,label);b.setContentDescription(label);return b;}
    static String persianDigits(CharSequence text){return local(latin(text.toString()).replaceAll("[^0-9]",""));}
    void numbers(){LinearLayout b=body();EditText in=a.field("اعداد فارسی","",0,false,false);
        in.setHint("اعداد فارسی");in.setRawInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        in.setFilters(new android.text.InputFilter[]{(source,start,end,dest,dstart,dend)->{
            CharSequence part=source.subSequence(start,end);String digits=persianDigits(part);return digits.contentEquals(part)?null:digits;
        }});
        b.addView(in);TextView out=output(b);out.setTextDirection(View.TEXT_DIRECTION_LTR);
        Button copy=action(0xf759,"کپی خروجی",()->a.copy(out.getText().toString()));copy.setEnabled(false);buttons(b,copy,action(0xf78b,"پاک کردن",()->in.setText("")));
        watch(in,s->{out.setText(latin(s));copy.setEnabled(!s.isEmpty());});show(TOOLS[0],b);
    }
    static void append(StringBuilder b,String s){if(s.isEmpty())return;if(b.length()!=0)b.append(" و ");b.append(s);}
    static String words(String s){StringBuilder result=new StringBuilder();List<String> parts=new ArrayList<>();
        for(int end=s.length(),k=0;end>0;end-=3,k++){
            int n=Integer.parseInt(s.substring(Math.max(0,end-3),end));if(n==0)continue;
            StringBuilder bit=new StringBuilder();if(n!=1||k!=1){append(bit,HUNDREDS[n/100]);int q=n%100;if(q>=20){append(bit,TENS[q/10]);q%=10;}if(q>0)append(bit,SMALL[q]);}
            if(k>0){if(bit.length()>0)bit.append(' ');bit.append(SCALE[k]);}parts.add(bit.toString());
        }
        for(int i=parts.size()-1;i>=0;i--)append(result,parts.get(i));return result.length()==0?SMALL[0]:result.toString();
    }
    static String cleanInput(String raw){return latin(raw).trim().replace('٫','.').replace('−','-');}
    static String moneyWords(String raw,String unit){
        Matcher m=Pattern.compile("^([+-]?)([0-9]{1,21}|[0-9]{1,3}(?:[,٬][0-9]{3})+)?(?:\\.([0-9]{0,6}))?$").matcher(cleanInput(raw));
        if(!m.matches())return "";String whole=m.group(2)==null?"":m.group(2).replaceAll("[,٬]","");String frac=m.group(3)==null?"":m.group(3);
        if(whole.length()>21||(whole.isEmpty()&&frac.isEmpty()))return "";
        frac=frac.replaceAll("0+$","");return (m.group(1).equals("-")&&(whole.matches(".*[1-9].*")||!frac.isEmpty())?"منفی ":"")+words(whole)+(frac.isEmpty()?"":" و "+words(frac)+" "+FRACTION[frac.length()])+" "+name(unit);
    }
    void money(){LinearLayout b=body();List<String> units=new ArrayList<>(a.units);String[] code={a.wordUnit};
        EditText in=a.amountField("مبلغ",6,true);TextView out=a.selectableText("",16);out.setPadding(0,a.dp(4),0,a.dp(4));
        Button copy=action(0xf759,"کپی خروجی",()->a.copy(out.getText().toString()));
        Runnable refresh=()->{String raw=in.getText().toString(),s=moneyWords(raw,code[0]);out.setText(s);copy.setEnabled(!s.isEmpty());in.setError(s.isEmpty()&&!raw.isEmpty()?"حداکثر ۲۱ رقم صحیح و ۶ رقم اعشار":null);};
        if(units.size()==2){
            if(!units.contains(code[0]))code[0]=units.get(0);
            unitToggle(b,"واحد پول",name(units.get(0)),name(units.get(1)),code[0].equals(units.get(1)),on->{code[0]=units.get(on?1:0);a.wordUnit=code[0];a.save();refresh.run();});
        }else{
            Spinner currency=currency(b,"واحد پول",code[0],false);listen(currency,()->{code[0]=selected(currency,false);a.wordUnit=code[0];a.save();refresh.run();});
        }
        b.addView(in);b.addView(out);buttons(b,copy,action(0xf78b,"پاک کردن",()->in.setText("")));watch(in,s->refresh.run());refresh.run();show(TOOLS[1],b);
    }
    void settings(){LinearLayout b=body();boolean iran=a.units.equals(Arrays.asList("IRT","IRR"));
        Spinner mode=spinner(b,"چیدمان واحدهای شمارش",Arrays.asList("ایران — تومان و ریال","تک‌واحدی","دلخواه — دو یا سه واحد"),iran?0:a.units.size()==1?1:2);
        LinearLayout first=a.column(),other=a.column();b.addView(first);b.addView(other);
        Spinner s1=currency(first,"واحد اول",a.units.get(0),false),s2=currency(other,"واحد دوم",a.units.size()>1?a.units.get(1):"EUR",false),s3=currency(other,"واحد سوم",a.units.size()>2?a.units.get(2):"",true);
        Runnable visibility=()->{int i=mode.getSelectedItemPosition();first.setVisibility(i==0?View.GONE:View.VISIBLE);other.setVisibility(i==2?View.VISIBLE:View.GONE);};listen(mode,visibility);visibility.run();
        b.addView(a.text("تومان و ریال شمارش مشترک دارند. ارزهای دیگر جداگانه‌اند و به هم تبدیل نمی‌شوند.",14));
        b.addView(a.button("ذخیره واحدهای شمارش",()->{List<String> next=new ArrayList<>();int i=mode.getSelectedItemPosition();
            if(i==0)Collections.addAll(next,"IRT","IRR");else {next.add(selected(s1,false));if(i==2){next.add(selected(s2,false));String c=selected(s3,true);if(!c.isEmpty())next.add(c);}}
            if(new HashSet<>(next).size()!=next.size()){a.toast("واحد تکراری انتخاب نکنید.");return;}
            a.units.clear();a.units.addAll(next);a.select(next.contains(a.unit)?a.unit:next.get(0));a.toast("واحدهای شمارش ذخیره شدند");
        }));Spinner pref=currency(b,"واحد پیش‌فرض مبلغ به حروف",a.wordUnit,false);listen(pref,()->{a.wordUnit=selected(pref,false);a.save();});show(TOOLS[4],b);
    }
    static long gregorian(int y,int m,int d){Calendar c=new GregorianCalendar(UTC,Locale.US);c.clear();c.set(y,m-1,d);return c.getTimeInMillis()/DAY;}
    static long today(){Calendar c=Calendar.getInstance();return gregorian(c.get(Calendar.YEAR),c.get(Calendar.MONTH)+1,c.get(Calendar.DAY_OF_MONTH));}
    // March start of the civil Jalali year; leap cycle breaks are in Jalali years.
    static long newYear(int y){int[] breaks={-61,9,38,199,426,686,756,818,1111,1181,1210,1635,2060,2097,2192,2262,2324,2394,2456,3178};
        int gy=y+621,jp=breaks[0],jump=0,leapJ=-14;
        for(int i=1;i<breaks.length;i++){int jm=breaks[i];jump=jm-jp;if(y<jm)break;leapJ+=(jump/33)*8+(jump%33)/4;jp=jm;}
        int n=y-jp;leapJ+=(n/33)*8+((n%33)+3)/4;if(jump%33==4&&jump-n==4)leapJ++;
        int leapG=gy/4-((gy/100+1)*3)/4-150;return gregorian(gy,3,20+leapJ-leapG);
    }
    static long jalali(int y,int m,int d){return newYear(y)+(m<=7?(m-1)*31:186+(m-7)*30)+d-1;}
    static int[] parts(long date){Calendar c=new GregorianCalendar(UTC);c.setTimeInMillis(date*DAY);int y=c.get(Calendar.YEAR)-621;if(date<newYear(y))y--;
        int offset=(int)(date-newYear(y));return offset<186?new int[]{y,offset/31+1,offset%31+1}:new int[]{y,(offset-186)/30+7,(offset-186)%30+1};}
    static List<String> range(int start,int end){List<String> l=new ArrayList<>();for(int i=start;i<=end;i++)l.add(local(Integer.toString(i)));return l;}
    void datePicker(long initial,DateChange callback){
        LinearLayout b=body();int[] t=parts(initial);int start=Math.max(1,t[0]-120),end=Math.min(3176,t[0]+120);
        Spinner y=spinner(b,"سال",range(start,end),t[0]-start),m=spinner(b,"ماه",Arrays.asList(MONTHS),t[1]-1),d=spinner(b,"روز",range(1,31),t[2]-1);
        Runnable days=()->{int yy=start+y.getSelectedItemPosition(),mm=m.getSelectedItemPosition()+1;int max=mm<=6?31:mm<12?30:(int)(newYear(yy+1)-jalali(yy,12,1));
            if(d.getCount()!=max)items(d,range(1,max),Math.min(max-1,Math.max(0,d.getSelectedItemPosition())));};
        listen(y,days);listen(m,days);days.run();
        a.dialog().setTitle("انتخاب تاریخ شمسی").setView(b).setNegativeButton("انصراف",null).setPositiveButton("تأیید تاریخ",(dialog,w)->callback.set(jalali(start+y.getSelectedItemPosition(),m.getSelectedItemPosition()+1,d.getSelectedItemPosition()+1))).show();
    }
    interface DateChange{void set(long date);}
    static String checkMoney(String raw,boolean toman){Matcher m=Pattern.compile("^([0-9]{1,20}|[0-9]{1,3}(?:[,٬][0-9]{3})+)(?:\\.([0-9]?))?$").matcher(cleanInput(raw));if(!m.matches()||(!toman&&m.group(2)!=null))return "";
        String whole=m.group(1).replaceAll("[,٬]","");if(whole.length()>20)return "";
        String frac=m.group(2)==null||m.group(2).isEmpty()?"0":m.group(2);BigInteger r=number(toman?whole+frac:whole);
        String rial=r.toString(),tm=display(r,1),quot=r.divide(BigInteger.TEN).toString();int rem=r.mod(BigInteger.TEN).intValue();
        String tmWords=rem==0?words(quot)+" تومان":(quot.equals("0")?"":words(quot)+" تومان و ")+SMALL[rem]+" ریال";
        return fmt(rial)+" ریال\n"+words(rial)+" ریال\n"+fmt(tm)+" تومان\n"+tmWords;
    }
    void check(){LinearLayout b=body();long[] date={Long.MIN_VALUE};String[] share={"",""};boolean[] toman={false};
        LinearLayout dates=section(b);title(dates,"تاریخ سررسید");TextView dateOut=a.text("",14);
        final Runnable[] refreshDate=new Runnable[1];
        Button calendar=action(0xf1e8,"انتخاب تاریخ",()->datePicker(date[0]==Long.MIN_VALUE?today():date[0],x->{date[0]=x;refreshDate[0].run();}));
        Button todayButton=action(0xf1e2,"امروز",()->{date[0]=today();refreshDate[0].run();});a.tint(todayButton,a.panel,a.ink);
        a.spaced(dates,dateOut,6);buttons(dates,calendar,todayButton);
        LinearLayout amounts=section(b);title(amounts,"مبلغ چک");
        EditText amount=a.amountField("مبلغ چک",1,false);amount.setHint("مبلغ به ریال");
        unitToggle(amounts,"واحد ورود مبلغ","ریال","تومان",false,on->{toman[0]=on;amount.setHint(on?"مبلغ به تومان":"مبلغ به ریال");refreshDate[0].run();});
        a.spaced(amounts,amount,8);LinearLayout result=section(b);title(result,"پیش‌نمایش متن چک");TextView cash=output(result);
        Button copy=action(0xf759,"کپی متن چک",()->a.copy(share[0]+(!share[0].isEmpty()&&!share[1].isEmpty()?"\n\n":"")+share[1]));
        Runnable refresh=()->{share[0]="";String delta="";if(date[0]!=Long.MIN_VALUE){int[] p=parts(date[0]);String n=local(String.format(Locale.US,"%d/%02d/%02d",p[0],p[1],p[2]));String d=words(""+p[2]);d=d.endsWith("سه")?d.substring(0,d.length()-2)+"سوم":d.endsWith("سی")?d+"‌ام":d+"م";
                share[0]="تاریخ سررسید: "+n+"\nتاریخ به حروف: "+d+" "+MONTHS[p[1]-1]+" "+words(""+p[0]);long gap=date[0]-today();delta="\n"+(gap==0?"سررسید امروز است":local(""+Math.abs(gap))+" روز "+(gap>0?"تا سررسید":"از سررسید گذشته"));}
            dateOut.setText(share[0].isEmpty()?"هنوز تاریخی انتخاب نشده":share[0]+delta);String raw=amount.getText().toString();share[1]=checkMoney(raw,toman[0]);cash.setText(share[1]);result.setVisibility(share[1].isEmpty()?View.GONE:View.VISIBLE);amount.setError(!raw.isEmpty()&&share[1].isEmpty()?"مبلغ چک معتبر نیست.":null);copy.setEnabled(!share[0].isEmpty()||!share[1].isEmpty());};
        Button clear=action(0xf78b,"پاک کردن",()->{date[0]=Long.MIN_VALUE;amount.setText("");refresh.run();});a.tint(clear,a.panel,a.ink);
        watch(amount,s->refresh.run());buttons(b,copy,clear);
        refreshDate[0]=refresh;show(TOOLS[2],b);refresh.run();
    }
    JSONObject zones(){try(InputStream in=a.getAssets().open("timezones.json");ByteArrayOutputStream out=new ByteArrayOutputStream()){
        byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1)out.write(b,0,n);return new JSONObject(out.toString("UTF-8"));
    }catch(Exception e){return new JSONObject();}}
    static String region(String code){return new Locale("",code).getDisplayCountry(FA);}
    static String searchKey(String s){return s.toLowerCase(Locale.ROOT).replace('ي','ی').replace('ك','ک').replace('أ','ا').replace('آ','ا').replaceAll("[\\s\\p{M}‌-]+","");}
    static String flag(String code){return code.matches("[A-Z]{2}")?new String(new int[]{0x1f1e6+code.charAt(0)-'A',0x1f1e6+code.charAt(1)-'A'},0,2):"";}
    static String city(String id){switch(id){case "Asia/Tehran":return "تهران";case "Europe/Istanbul":return "استانبول";case "Europe/London":return "لندن";case "America/New_York":return "نیویورک";case "America/Los_Angeles":return "لس‌آنجلس";default:return id.substring(id.lastIndexOf('/')+1).replace('_',' ');}}
    void world(){LinearLayout b=body();JSONObject data=zones();List<String> keys=new ArrayList<>(),labels=new ArrayList<>();Iterator<String> it=data.keys();while(it.hasNext())keys.add(it.next());
        if(keys.isEmpty()){b.addView(a.text("داده‌های مناطق زمانی در دسترس نیست.",16));show(TOOLS[3],b);return;}
        Collator fa=Collator.getInstance(FA);Collections.sort(keys,(x,y)->fa.compare(region(x),region(y)));for(String k:keys)labels.add(region(k)+"  "+flag(k));
        Set<String> available=new HashSet<>(Arrays.asList(TimeZone.getAvailableIDs()));
        class Side {Spinner country,zone; TextView clock; List<String> ids=new ArrayList<>();
            Side(String caption,String init){LinearLayout card=section(b);country=picker(card,caption,labels,Math.max(0,keys.indexOf(init)),keys);zone=spinner(card,"شهر یا منطقه",Collections.emptyList(),0);clock=output(card);clock.setTextSize(23);clock.setTypeface(a.font,android.graphics.Typeface.BOLD);listen(country,this::update);update();}
            void update(){int p=country.getSelectedItemPosition();ids.clear();List<String> cities=new ArrayList<>();JSONArray arr=p<0?null:data.optJSONArray(keys.get(p));if(arr!=null)for(int i=0;i<arr.length();i++){String id=arr.optString(i);if(available.contains(id)){ids.add(id);cities.add(city(id));}}items(zone,cities,0);zone.setVisibility(cities.size()>1?View.VISIBLE:View.GONE);}
            TimeZone tz(){int p=zone.getSelectedItemPosition();return p<0||p>=ids.size()?null:TimeZone.getTimeZone(ids.get(p));}
        }
        Side first=new Side("کشور اول","IR"),second=new Side("کشور دوم","TR");TextView info=output(b);Dialog dialog=show(TOOLS[3],b);
        SimpleDateFormat clock=new SimpleDateFormat("HH:mm:ss",Locale.US);Runnable tick=new Runnable(){public void run(){if(!dialog.isShowing())return;Date now=new Date();TimeZone x=first.tz(),y=second.tz();
            for(Side side:new Side[]{first,second}){TimeZone z=side.tz();if(z!=null)clock.setTimeZone(z);side.clock.setText(z==null?"در دسترس نیست":local(clock.format(now)));}
            if(x==null||y==null)info.setText("منطقهٔ زمانی در دسترس نیست.");else {int delta=(y.getOffset(now.getTime())-x.getOffset(now.getTime()))/60000;int h=Math.abs(delta)/60,m=Math.abs(delta)%60;String distance=(h>0?local(""+h)+" ساعت":"")+(h>0&&m>0?" و ":"")+(m>0?local(""+m)+" دقیقه":"");info.setText(delta==0?"ساعت دو منطقه یکسان است.":"کشور دوم "+distance+" از کشور اول "+(delta>0?"جلوتر":"عقب‌تر")+" است.");}handler.postDelayed(this,1000);}};
        listen(first.zone,()->{handler.removeCallbacks(tick);handler.post(tick);});listen(second.zone,()->{handler.removeCallbacks(tick);handler.post(tick);});dialog.setOnDismissListener(d->handler.removeCallbacks(tick));handler.post(tick);
    }
}
