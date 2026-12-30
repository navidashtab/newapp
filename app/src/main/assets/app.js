'use strict';
(() => {
const $ = id => document.getElementById(id), host = window.BankNoteHost;
const fa = '۰۱۲۳۴۵۶۷۸۹', ar = '٠١٢٣٤٥٦٧٨٩';
const latin = s => String(s ?? '').replace(/[۰-۹٠-٩]/g, x => String(fa.includes(x) ? fa.indexOf(x) : ar.indexOf(x)));
const local = s => String(s).replace(/\d/g, x => fa[Number(x)]);
const digits = s => latin(s).replace(/\D/g, '').slice(0,18);
const clean = s => String(s).replace(/^0+(?=\d)/,'') || '0';
// Decimal string arithmetic keeps totals exact without depending on BigInt support.
function add(a,b){let out='', c=0; for(let i=a.length-1,j=b.length-1;i>=0||j>=0||c;i--,j--){const n=+(a[i]||0)+ +(b[j]||0)+c;out=(n%10)+out;c=Math.floor(n/10);}return clean(out);}
function mul(a,b){let out='0', tail='';for(let j=b.length-1;j>=0;j--){let p='',c=0;for(let i=a.length-1;i>=0;i--){const n=+a[i]* +b[j]+c;p=(n%10)+p;c=Math.floor(n/10);}out=add(out,(c?String(c):'')+p+tail);tail+='0';}return out;}
const toman = r => r.length === 1 ? (r === '0' ? r : '0.'+r) : r.slice(0,-1)+(r.endsWith('0')?'':'.'+r.slice(-1));
function fmt(s){const [a,b]=String(s).split('.');return local(a.replace(/\B(?=(\d{3})+(?!\d))/g,'٬')+(b?'٫'+b:''));}
const iranUnit=k=>k==='IRT'||k==='IRR';
function precision(k){if(iranUnit(k))return k==='IRT'?1:0;try{return new Intl.NumberFormat('en',{style:'currency',currency:k}).resolvedOptions().maximumFractionDigits;}catch(_){return 2;}}
function denomInput(s){const [a,b]=latin(s).replace(/٫/g,'.').split('.'), p=precision(unit);return latin(a).replace(/\D/g,'').slice(0,19-p)+(p&&b!==undefined?'.'+digits(b).slice(0,p):'');}
function toMinor(s){const [a,b='']=denomInput(s).split('.');return clean((a||'0')+b.padEnd(precision(unit),'0'));}
let saved={};try{saved=JSON.parse(host?host.load():localStorage.getItem('banknote-v2'))||{};}catch(_){}
const legacyUnit=saved.unit==='rial'?'IRR':'IRT';
let unit=legacyUnit, counts=Array.from({length:5},(_,i)=>[digits(saved.counts?.[i]?.[0]),digits(saved.counts?.[i]?.[1])]);
let values=['2000000','1000000','500000','100000','50000'].map((v,i)=>{
 const item=saved.values?.[i];if(typeof item==='string'&&/^\d{1,19}$/.test(item))return clean(item);
 const old=digits(saved.legacy?.[i]);return old?clean(legacyUnit==='IRR'?old:old+'0'):v;
});
let editing=false, draft=[], systemDark=host?host.isDark():matchMedia('(prefers-color-scheme: dark)').matches;
let theme=['light','dark'].includes(saved.theme)?saved.theme:'system';
let wordsCurrency=typeof saved.wordsCurrency==='string'?saved.wordsCurrency:'IRT';
let cashUnits=['IRT','IRR'];
const ledgers=Object.assign(Object.create(null),saved.cashLedgers);
ledgers.IR={values,counts};
const ledgerKey=k=>iranUnit(k)?'IR':k;
function loadLedger(){
 const entry=ledgers[ledgerKey(unit)];
 const presets={USD:[100,50,20,10,5],EUR:[100,50,20,10,5],GBP:[50,20,10,5,0],TRY:[200,100,50,20,10]};
 values=Array.from({length:5},(_,i)=>{const v=entry?.values?.[i];return typeof v==='string'&&/^\d{1,19}$/.test(v)?v:String((presets[unit]?.[i]||0)*10**precision(unit));});
 counts=Array.from({length:5},(_,i)=>[digits(entry?.counts?.[i]?.[0]),digits(entry?.counts?.[i]?.[1])]);
}
function store(){ledgers[ledgerKey(unit)]={values,counts};const ir=ledgers.IR;const state=JSON.stringify({values:ir.values,counts:ir.counts,unit:unit==='IRR'?'rial':'toman',cashUnit:unit,cashUnits,cashLedgers:ledgers,theme,wordsCurrency});try{if(host)host.save(state);else localStorage.setItem('banknote-v2',state);}catch(_){}}
function paint(){const dark=theme==='dark'||(theme==='system'&&systemDark);document.documentElement.dataset.theme=dark?'dark':'light';$('theme').innerHTML='<i class="bi '+(dark?'sun':'moon')+'" aria-hidden="true"></i>';$('theme').setAttribute('aria-label',dark?'فعال کردن تم روشن':'فعال کردن تم تاریک');if(host)host.theme(dark);}
window.bankSystemTheme = dark => {systemDark=dark;paint();};
if(!host){const media=matchMedia('(prefers-color-scheme: dark)');if(media.addListener)media.addListener(e=>window.bankSystemTheme(e.matches));}
let changingTheme=false, themeTimer;
$('theme').onclick=()=>{
 if(changingTheme)return;
 const root=document.documentElement, button=$('theme');
 const apply=()=>{theme=root.dataset.theme==='dark'?'light':'dark';paint();store();};
 if(matchMedia('(prefers-reduced-motion: reduce)').matches){apply();return;}
 if(typeof document.startViewTransition==='function'){
  changingTheme=true;
  const transition=document.startViewTransition(apply);
  transition.finished.then(()=>{changingTheme=false;},()=>{changingTheme=false;});
 }else{
  root.classList.add('theme-fade');clearTimeout(themeTimer);apply();
  if(button.animate)button.firstElementChild.animate([{transform:'rotate(-30deg) scale(.75)',opacity:.35},{transform:'rotate(0deg) scale(1)',opacity:1}],{duration:430,easing:'cubic-bezier(.2,.75,.2,1)'});
  themeTimer=setTimeout(()=>root.classList.remove('theme-fade'),560);
 }
};
function display(r){const p=precision(unit);if(!p)return r;const s=r.padStart(p+1,'0'), b=s.slice(-p).replace(/0+$/,'');return s.slice(0,-p)+(b?'.'+b:'');}
const cashName=k=>k==='IRR'?'ریال':currencyName(k);
let totalText='';function calc(){let total='0',pieces='0';for(let i=0;i<5;i++){const n=add(clean(counts[i][0]+'00'),clean(counts[i][1]));pieces=add(pieces,n);total=add(total,mul(editing?toMinor(draft[i]):values[i],n));}$('total').textContent=fmt(display(total));$('pieces').textContent=fmt(pieces);$('unitLabel').textContent=cashName(unit);totalText=$('total').textContent+' '+$('unitLabel').textContent;}
function input(name, value, decimal, callback, isDenom=false){
 const el=document.createElement('input');
 const show=s=>fmt(s)+(s.endsWith('.')?'٫':'');
 const normalize=s=>isDenom?denomInput(s):digits(s);
 el.type='text';el.inputMode=decimal?'decimal':'numeric';el.autocomplete='off';el.spellcheck=false;
 el.placeholder='۰';el.value=show(value);el.setAttribute('aria-label',name);
 function update(){
  const raw=el.value, at=el.selectionStart==null?raw.length:el.selectionStart;
  const left=normalize(raw.slice(0,at)).length, next=normalize(raw), shown=show(next);
  if(raw!==shown){
   el.value=shown;let pos=0, count=0;
   while(pos<shown.length&&count<left){if(shown[pos]!=='٬')count++;pos++;}
   el.setSelectionRange(pos,pos);
  }
  callback(next);calc();
 }
 el.oninput=e=>{if(!e.isComposing)update();};el.oncompositionend=update;
 el.addEventListener('beforeinput',e=>{
  const at=el.selectionStart, raw=el.value;
  if(!e.cancelable||at!==el.selectionEnd)return;
  const back=e.inputType==='deleteContentBackward'&&raw[at-1]==='٬';
  const forward=e.inputType==='deleteContentForward'&&raw[at]==='٬';
  if(back||forward){e.preventDefault();el.setRangeText('',back?at-2:at,back?at:at+2,'start');update();}
 });
 return el;
}
function render(){const rows=$('rows');rows.textContent='';values.forEach((r,i)=>{const tr=rows.insertRow(), cell=tr.insertCell(), label='، ردیف '+local(i+1);if(editing){cell.append(input('مبلغ اسکناس'+label,draft[i],precision(unit)>0,v=>draft[i]=v,true));}else{const s=document.createElement('span');s.className='denom';s.textContent=fmt(display(r));cell.append(s);}['بسته','قطعه'].forEach((n,j)=>tr.insertCell().append(input(n+label,counts[i][j],false,v=>{counts[i][j]=v;store();})));});$('edit').innerHTML=editing?'<i class="bi check" aria-hidden="true"></i> <span>ذخیره مبالغ</span>':'<i class="bi pencil" aria-hidden="true"></i> <span>ویرایش مبالغ</span>';renderCashUnits();calc();}
function commit(){if(editing){values=draft.map(toMinor);editing=false;store();}}
function switchCashUnit(k){if(unit!==k){commit();store();unit=k;loadLedger();}store();render();}
function renderCashUnits(){const group=$('cashUnits');group.textContent='';cashUnits.forEach(k=>{const b=document.createElement('button');b.type='button';b.textContent=cashName(k);b.setAttribute('aria-pressed',String(unit===k));b.onclick=()=>{if(k!==unit){switchCashUnit(k);group.querySelector('[aria-pressed="true"]').focus();}};group.append(b);});}
$('edit').onclick=()=>{if(editing){commit();render();toast('مبالغ ذخیره شد');}else{editing=true;draft=values.map(display);render();const first=$('rows').querySelector('input');first.focus();first.select();}};
let focus, action, timer;function close(){if($('overlay').hidden)return;$('overlay').hidden=true;focus?.focus();}
function showDialog(title, toolsMode){focus=document.activeElement;$('modalTitle').textContent=title;$('toolsContent').hidden=!toolsMode;$('modalText').hidden=toolsMode;$('modalActions').hidden=toolsMode;$('overlay').hidden=false;}
function dialog(title,text,button,callback){action=callback;$('modalText').textContent=text;$('confirm').textContent=button;$('cancel').hidden=!callback;showDialog(title,false);(callback?$('cancel'):$('confirm')).focus();}
const source=$('numberSource'), result=$('numberResult'), copyNumber=$('copyNumber');
function convertNumber(){result.value=latin(source.value);copyNumber.disabled=!result.value;}
const toolList=$('toolList'), backToTools=$('backToTools');
let activeTool, toolTrigger;
function showToolList(restore=false){
 if(activeTool)activeTool.hidden=true;
 activeTool=null;toolList.hidden=false;backToTools.hidden=true;$('modalTitle').textContent='ابزارها';
 if(restore)toolTrigger?.focus();
}
$('openTools').onclick=()=>{showToolList();showDialog('ابزارها',true);$('close').focus();};
toolList.addEventListener('click',e=>{
 const trigger=e.target.closest('button[data-tool]');
 if(!trigger)return;
 const panel=$(trigger.dataset.tool);
 if(!panel)return;
 if(panel.id==='currencySettings')fillCashSettings();
 activeTool=panel;toolTrigger=trigger;toolList.hidden=true;panel.hidden=false;backToTools.hidden=false;$('modalTitle').textContent=trigger.querySelector('strong').textContent;backToTools.focus();
});
backToTools.onclick=()=>showToolList(true);
source.addEventListener('input',convertNumber);
$('clearNumber').onclick=()=>{source.value='';convertNumber();source.focus();};
copyNumber.onclick=()=>copyText(result.value,'خروجی کپی شد');
const currencyChoice=$('currencyChoice'), moneyAmount=$('moneyAmount'), moneyOutput=$('moneyWordsResult');
const currencyNames={IRT:'تومان',IRR:'ریال ایران',USD:'دلار آمریکا',GBP:'پوند بریتانیا',IQD:'دینار عراق',KWD:'دینار کویت',EUR:'یورو',AED:'درهم امارات',SAR:'ریال عربستان',TRY:'لیر ترکیه'};
const currencyCodes='AED AFN ALL AMD ANG AOA ARS AUD AWG AZN BAM BBD BDT BGN BHD BIF BMD BND BOB BRL BSD BTN BWP BYN BZD CAD CDF CHF CLP CNY COP CRC CUC CUP CVE CZK DJF DKK DOP DZD EGP ERN ETB EUR FJD FKP GBP GEL GHS GIP GMD GNF GTQ GYD HKD HNL HRK HTG HUF IDR ILS INR IQD IRR ISK JMD JOD JPY KES KGS KHR KMF KPW KRW KWD KYD KZT LAK LBP LKR LRD LSL LYD MAD MDL MGA MKD MMK MNT MOP MRU MUR MVR MWK MXN MYR MZN NAD NGN NIO NOK NPR NZD OMR PAB PEN PGK PHP PKR PLN PYG QAR RON RSD RUB RWF SAR SBD SCR SDG SEK SGD SHP SLE SLL SOS SRD SSP STN SVC SYP SZL THB TJS TMT TND TOP TRY TTD TWD TZS UAH UGX USD UYU UZS VES VND VUV WST XAF XCD XCG XDR XOF XPF XSU YER ZAR ZMW ZWG ZWL XAD'.split(' ');
let currencyDisplay;try{currencyDisplay=new Intl.DisplayNames(['fa'],{type:'currency'});}catch(_){}
const currencyName=code=>currencyNames[code]||(currencyDisplay?currencyDisplay.of(code):code);
const availableCurrencies=new Set([...Object.keys(currencyNames),...currencyCodes,...(Intl.supportedValuesOf?Intl.supportedValuesOf('currency'):[])]);
if(!availableCurrencies.has(wordsCurrency))wordsCurrency='IRT';
const common=Object.keys(currencyNames);
const orderedCurrencies=[...common,...Array.from(availableCurrencies).filter(code=>!common.includes(code)).sort((a,b)=>currencyName(a).localeCompare(currencyName(b),'fa'))];
const optionFor=code=>new Option(currencyName(code)+(code==='IRT'||currencyName(code)===code?'':' — '+code),code);
orderedCurrencies.forEach(code=>currencyChoice.add(optionFor(code)));
const restoredUnits=Array.isArray(saved.cashUnits)?[...new Set(saved.cashUnits.filter(k=>availableCurrencies.has(k)))].slice(0,3):[];
if(restoredUnits.length)cashUnits=restoredUnits;
unit=cashUnits.includes(saved.cashUnit)?saved.cashUnit:cashUnits.includes(legacyUnit)?legacyUnit:cashUnits[0];loadLedger();
const cashPreset=$('cashPreset'), cashSlots=[1,2,3].map(i=>$('cashSlot'+i)), cashStatus=$('cashSettingsStatus');
cashSlots.forEach((select,i)=>{if(i===2)select.add(new Option('بدون واحد سوم',''));orderedCurrencies.forEach(code=>select.add(optionFor(code)));});
function showCashSlots(){const mode=cashPreset.value;$('cashSlots').hidden=mode==='iran';$('cashSlotLabel2').hidden=$('cashSlotLabel3').hidden=mode!=='custom';cashStatus.textContent='';}
function fillCashSettings(){cashPreset.value=cashUnits.length===1?'single':cashUnits.length===2&&cashUnits[0]==='IRT'&&cashUnits[1]==='IRR'?'iran':'custom';cashSlots.forEach((select,i)=>select.value=cashUnits[i]??['USD','EUR',''][i]);showCashSlots();}
cashPreset.onchange=showCashSlots;
$('applyCashUnits').onclick=()=>{
 const mode=cashPreset.value;
 const next=mode==='iran'?['IRT','IRR']:cashSlots.slice(0,mode==='single'?1:3).map(s=>s.value).filter(Boolean);
 if(new Set(next).size!==next.length){cashStatus.textContent='واحد تکراری انتخاب نکنید.';return;}
 cashUnits=next;switchCashUnit(next.includes(unit)?unit:next[0]);cashStatus.textContent='واحدهای صفحهٔ شمارش ذخیره شدند.';
};
currencyChoice.value=wordsCurrency;
const smallWords='صفر یک دو سه چهار پنج شش هفت هشت نه ده یازده دوازده سیزده چهارده پانزده شانزده هفده هجده نوزده'.split(' ');
const tensWords=['','','بیست','سی','چهل','پنجاه','شصت','هفتاد','هشتاد','نود'];
const hundredsWords=['','صد','دویست','سیصد','چهارصد','پانصد','ششصد','هفتصد','هشتصد','نهصد'];
const scaleWords=['','هزار','میلیون','میلیارد','تریلیون','کوادریلیون','کوینتیلیون'];
const fractionWords=['','دهم','صدم','هزارم','ده‌هزارم','صد‌هزارم','میلیونیم'];
function integerWords(text){
 const groups=[];
 for(let end=text.length,scale=0;end>0;end-=3,scale++){
  const n=Number(text.slice(Math.max(0,end-3),end));if(!n)continue;
  const parts=[], h=Math.floor(n/100), r=n%100;
  if(h)parts.push(hundredsWords[h]);
  if(r<20){if(r)parts.push(smallWords[r]);}else{parts.push(tensWords[Math.floor(r/10)]);if(r%10)parts.push(smallWords[r%10]);}
  groups.unshift((n===1&&scale===1?'':parts.join(' و ')+' ')+(scaleWords[scale]||''));
 }
 return groups.map(s=>s.trim()).join(' و ')||smallWords[0];
}
function updateMoneyWords(){
 $('moneyCurrencyName').textContent=currencyName(wordsCurrency);
 const raw=latin(moneyAmount.value).trim().replace(/٫/g,'.').replace(/−/g,'-');
 const match=raw.match(/^([+-]?)(\d{1,21}|\d{1,3}(?:[,٬]\d{3})+)?(?:\.(\d{0,6}))?$/);
 const whole=match?.[2]?.replace(/[,٬]/g,'')||'', fraction=match?.[3]||'';
 const valid=!!match&&!!(whole||fraction)&&whole.length<=21;
 const frac=fraction.replace(/0+$/,'');
 moneyOutput.value=valid?((match[1]==='-'&&(/[1-9]/.test(whole)||frac)?'منفی ':'')+integerWords(whole)+(frac?' و '+integerWords(frac)+' '+fractionWords[frac.length]:'')+' '+currencyName(wordsCurrency)):'';
 $('moneyError').hidden=!raw||valid;$('copyMoneyWords').disabled=!valid;
}
currencyChoice.onchange=()=>{wordsCurrency=currencyChoice.value;store();updateMoneyWords();};
function groupTypedAmount(el){
 const original=el.value, at=el.selectionStart??original.length;
 const ungroup=s=>latin(s).replace(/[,٬]/g,'').replace(/٫/g,'.');
 const raw=ungroup(original);if(!/^[+−-]?\d*(?:\.\d*)?$/.test(raw))return;
 const [whole,fraction]=raw.split('.'), shown=local(whole.replace(/\B(?=(\d{3})+(?!\d))/g,'٬')+(fraction===undefined?'':'٫'+fraction));
 if(shown===original)return;
 const count=ungroup(original.slice(0,at)).length;let cursor=0,left=count;
 while(cursor<shown.length&&left>0){if(shown[cursor]!=='٬')left--;cursor++;}
 el.value=shown;el.setSelectionRange(cursor,cursor);
}
moneyAmount.oninput=e=>{if(!e.isComposing){groupTypedAmount(moneyAmount);updateMoneyWords();}};
moneyAmount.oncompositionend=moneyAmount.oninput;
$('clearMoneyWords').onclick=()=>{moneyAmount.value='';updateMoneyWords();moneyAmount.focus();};
$('copyMoneyWords').onclick=()=>copyText(moneyOutput.value,'خروجی کپی شد');
updateMoneyWords();
const checkAmount=$('checkAmount'), checkUnit=$('checkUnit'), copyCheck=$('copyCheck');
const persianMonths='فروردین اردیبهشت خرداد تیر مرداد شهریور مهر آبان آذر دی بهمن اسفند'.split(' ');
const checkCalendar=new Intl.DateTimeFormat('fa-IR-u-ca-persian-nu-latn',{year:'numeric',month:'numeric',day:'numeric',timeZone:'UTC'});
let checkDateText='', checkMoneyText='', checkDate=null;
const picker=$('jalaliPicker'), yearSelect=$('checkYear'), monthSelect=$('checkMonth'), daySelect=$('checkDay'), toggleDate=$('toggleCheckDate');
function jalaliParts(date){const p={};checkCalendar.formatToParts(date).forEach(({type,value})=>p[type]=value);return p;}
function jalaliDate(year,month,day){
 const wanted=year*10000+month*100+day, dayMs=86400000;
 let lo=Math.floor(Date.UTC(year+621,2,17)/dayMs), hi=Math.floor(Date.UTC(year+622,2,25)/dayMs);
 while(lo<=hi){const mid=Math.floor((lo+hi)/2), d=new Date(mid*dayMs), p=jalaliParts(d), key=+p.year*10000+ +p.month*100+ +p.day;
  if(key===wanted)return d;if(key<wanted)lo=mid+1;else hi=mid-1;
 }
 return null;
}
const thisYear=Number(jalaliParts(new Date(todayISO()+'T00:00:00Z')).year);
for(let y=Math.max(1,thisYear-120);y<=thisYear+120;y++)yearSelect.add(new Option(local(y),y));
persianMonths.forEach((m,i)=>monthSelect.add(new Option(m,i+1)));
function fillCheckDays(preferred=Number(daySelect.value)||1){
 const year=+yearSelect.value, month=+monthSelect.value;
 const max=month<=6?31:month<12?30:jalaliDate(year,12,30)?30:29;
 daySelect.textContent='';for(let d=1;d<=max;d++)daySelect.add(new Option(local(d),d));daySelect.value=Math.min(preferred,max);
}
function showJalaliPicker(open){picker.hidden=!open;toggleDate.setAttribute('aria-expanded',String(open));if(!open)return;const p=jalaliParts(checkDate||new Date(todayISO()+'T00:00:00Z'));yearSelect.value=p.year;monthSelect.value=p.month;fillCheckDays(+p.day);}
yearSelect.onchange=monthSelect.onchange=()=>fillCheckDays();
toggleDate.onclick=()=>showJalaliPicker(picker.hidden);
$('applyCheckDate').onclick=()=>{checkDate=jalaliDate(+yearSelect.value,+monthSelect.value,+daySelect.value);showJalaliPicker(false);updateCheckDate();toggleDate.focus();};
function todayISO(){const now=new Date();return [now.getFullYear(),now.getMonth()+1,now.getDate()].map(n=>String(n).padStart(2,'0')).join('-');}
function ordinalDay(day){const word=integerWords(day);if(word.endsWith('سه'))return word.slice(0,-2)+'سوم';if(word.endsWith('سی'))return word+'‌ام';return word+'م';}
function refreshCheckCopy(){copyCheck.disabled=!checkDateText&&!checkMoneyText;copyCheck.textContent=checkDateText&&checkMoneyText?'کپی تاریخ و مبلغ':checkDateText?'کپی تاریخ':checkMoneyText?'کپی مبلغ':'کپی تاریخ و مبلغ';}
function updateCheckDate(){
 checkDateText='';
 if(checkDate){
  const date=checkDate, parts=jalaliParts(date);
  const label=local([parts.year,parts.month.padStart(2,'0'),parts.day.padStart(2,'0')].join('/'));
  const words=ordinalDay(parts.day)+' '+persianMonths[Number(parts.month)-1]+' '+integerWords(parts.year);
  const gap=Math.round((date.getTime()-Date.parse(todayISO()+'T00:00:00Z'))/86400000);
  $('checkDateNumber').textContent=label;$('checkDateWords').textContent=words;
  $('checkDateDistance').textContent=gap===0?'سررسید امروز است':local(Math.abs(gap))+' روز '+(gap>0?'تا سررسید':'از سررسید گذشته');
  checkDateText='تاریخ سررسید: '+label+'\nتاریخ به حروف: '+words;
 }
 $('checkDateResult').hidden=!checkDateText;refreshCheckCopy();
}
function updateCheckAmount(){
 const raw=latin(checkAmount.value).trim().replace(/٫/g,'.');
 const m=raw.match(/^(\d{1,20}|\d{1,3}(?:[,٬]\d{3})+)(?:\.(\d?))?$/);
 const whole=m?m[1].replace(/[,٬]/g,''):'';
 const inToman=checkUnit.value==='toman';
 const valid=!!m&&whole.length<=20&&(inToman||m[2]===undefined);
 const err=$('checkError');err.hidden=!raw||valid;
 err.textContent=inToman?'مبلغ تومان را با حداکثر ۲۰ رقم صحیح و یک رقم اعشار وارد کنید.':'مبلغ ریال را به‌صورت عدد صحیح تا ۲۰ رقم وارد کنید.';
 checkMoneyText='';
 if(valid){
  const rial=clean(inToman?whole+(m[2]||'0'):whole), tm=toman(rial), [a,b]=tm.split('.');
  const rNumber=fmt(rial)+' ریال', tNumber=fmt(tm)+' تومان';
  const rWords=integerWords(rial)+' ریال';
  const tWords=b?(a==='0'?integerWords(b)+' ریال':integerWords(a)+' تومان و '+integerWords(b)+' ریال'):integerWords(a)+' تومان';
  $('checkRialNumber').textContent=rNumber;$('checkRialWords').textContent=rWords;
  $('checkTomanNumber').textContent=tNumber;$('checkTomanWords').textContent=tWords;
  checkMoneyText=[rNumber,rWords,tNumber,tWords].join('\n');
 }
 $('checkMoneyResult').hidden=!valid;refreshCheckCopy();
}
$('checkToday').onclick=()=>{checkDate=new Date(todayISO()+'T00:00:00Z');showJalaliPicker(false);updateCheckDate();};
checkAmount.oninput=e=>{if(!e.isComposing){groupTypedAmount(checkAmount);updateCheckAmount();}};
checkAmount.oncompositionend=checkAmount.oninput;
checkUnit.onchange=updateCheckAmount;
copyCheck.onclick=()=>copyText([checkDateText,checkMoneyText].filter(Boolean).join('\n\n'),'خروجی چک‌یار کپی شد');
$('clearCheck').onclick=()=>{checkDate=null;checkAmount.value='';showJalaliPicker(false);updateCheckDate();updateCheckAmount();};
const worldZones=window.bankTimeZones||{IR:['Asia/Tehran'],TR:['Europe/Istanbul']};
let regionNames;try{regionNames=new Intl.DisplayNames('fa',{type:'region'});}catch(_){}
const localRegions={IR:'ایران',TR:'ترکیه',US:'آمریکا',GB:'بریتانیا'};
const regionName=code=>localRegions[code]||(regionNames?regionNames.of(code):code);
const cityNames={'Asia/Tehran':'تهران','Europe/Istanbul':'استانبول','America/New_York':'نیویورک','America/Los_Angeles':'لس‌آنجلس','Europe/London':'لندن'};
const zoneFormatters=new Map();
function zoneFormatter(zone){if(!zoneFormatters.has(zone)){
 let fmt;try{fmt=new Intl.DateTimeFormat('en-GB',{timeZone:zone,year:'numeric',month:'2-digit',day:'2-digit',hour:'2-digit',minute:'2-digit',second:'2-digit',hourCycle:'h23'});}catch(_){}
 zoneFormatters.set(zone,fmt);
 }return zoneFormatters.get(zone);}
const worldSides=['A','B'].map(side=>({country:$('worldCountry'+side),zone:$('worldZone'+side),label:$('worldLabel'+side),clock:$('worldClock'+side)}));
const countries=Object.keys(worldZones).sort((a,b)=>regionName(a).localeCompare(regionName(b),'fa'));
function updateWorldZones(side){
 side.zone.textContent='';const zones=worldZones[side.country.value]||[];
 zones.filter(zoneFormatter).forEach(zone=>side.zone.add(new Option(cityNames[zone]||zone.split('/').pop().replace(/_/g,' '),zone)));
 side.zone.hidden=side.label.hidden=side.zone.options.length<2;
}
function worldClock(side,now){
 const formatter=zoneFormatter(side.zone.value);if(!formatter){side.clock.textContent='در دسترس نیست';return null;}
 const p={};formatter.formatToParts(now).forEach(({type,value})=>p[type]=value);
 side.clock.textContent=local(p.hour+':'+p.minute+':'+p.second);
 return Math.round((Date.UTC(+p.year,+p.month-1,+p.day,+p.hour%24,+p.minute,+p.second)-now.getTime())/60000);
}
function updateWorldTime(now=new Date()){
 const [a,b]=worldSides.map(side=>worldClock(side,now));const info=$('worldDifference');
 if(a===null||b===null){info.textContent='منطقهٔ زمانی در این دستگاه در دسترس نیست.';return;}
 const delta=b-a, hours=Math.floor(Math.abs(delta)/60), minutes=Math.abs(delta)%60;
 const distance=[hours?local(hours)+' ساعت':'',minutes?local(minutes)+' دقیقه':''].filter(Boolean).join(' و ');
 info.textContent=delta?`ساعت کشور دوم ${distance} از کشور اول ${delta>0?'جلوتر':'عقب‌تر'} است.`:'ساعت دو کشور در مناطق انتخاب‌شده یکسان است.';
}
worldSides.forEach((side,i)=>{
 countries.forEach(code=>side.country.add(new Option(regionName(code),code)));side.country.value=i?'TR':'IR';updateWorldZones(side);
 side.country.onchange=()=>{updateWorldZones(side);updateWorldTime();};side.zone.onchange=()=>updateWorldTime();
});
updateWorldTime();setInterval(()=>{if(activeTool===$('worldTimeTool')&&!$('overlay').hidden)updateWorldTime();},1000);
$('close').onclick=$('cancel').onclick=close;$('confirm').onclick=()=>{const fn=action;close();if(fn)fn();};$('overlay').onclick=e=>{if(e.target===$('overlay'))close();};
document.addEventListener('keydown',e=>{if($('overlay').hidden)return;if(e.key==='Escape'){close();e.preventDefault();}if(e.key==='Tab'){const buttons=Array.from($('overlay').querySelectorAll('button:not(:disabled), textarea, input, select')).filter(el=>!el.closest('[hidden]'));const i=buttons.indexOf(document.activeElement);if((e.shiftKey&&i<=0)||(!e.shiftKey&&(i<0||i===buttons.length-1))){e.preventDefault();buttons[e.shiftKey?buttons.length-1:0].focus();}}});
$('about').onclick=()=>dialog('راهنما و درباره','تعداد بسته و قطعه را وارد کنید. هر بسته ۱۰۰ برگ است. برای تغییر مبلغ هر ردیف، «ویرایش مبالغ» را بزنید.\n\nنوشته‌شده توسط نوید آشتاب\nنسخهٔ ۲٫۰٫۷','بستن');
$('clear').onclick=()=>dialog('پاک کردن شمارش؟','تعداد بسته‌ها و قطعه‌ها پاک می‌شود. مبلغ اسکناس‌ها تغییر نمی‌کند.','پاک کردن',()=>{counts=counts.map(()=>['','']);store();render();toast('شمارش پاک شد');});
function toast(s){clearTimeout(timer);$('toast').textContent=s;$('toast').hidden=false;timer=setTimeout(()=>$('toast').hidden=true,2000);}
async function copyText(text,message){const previous=document.activeElement;try{if(host)host.copy(text);else if(navigator.clipboard)await navigator.clipboard.writeText(text);else{const field=document.createElement('textarea');field.value=text;document.body.append(field);let ok;try{field.select();ok=document.execCommand('copy');}finally{field.remove();previous?.focus();}if(!ok)throw Error();}toast(message);}catch(_){toast('کپی در این محیط در دسترس نیست');}}
$('copy').onclick=()=>copyText(totalText,'مجموع کپی شد');
// Android normally shrinks WebView via adjustResize; visualViewport also covers
// browsers which resize only the visible area instead of the layout viewport.
const viewport = window.visualViewport, workspace = $('workspace');
let frame = 0;
function fitViewport(){
 cancelAnimationFrame(frame);
 frame=requestAnimationFrame(()=>{
  const height=Math.floor(Math.min(window.innerHeight,viewport?viewport.height:window.innerHeight));
  if(height>0){document.documentElement.style.setProperty('--viewport-height',height+'px');document.documentElement.classList.toggle('compact',height<=480);document.documentElement.classList.toggle('tight',height<=335);}
  const focused=document.activeElement;
  if(focused && focused.tagName==='INPUT' && workspace.contains(focused)){
   const field=focused.getBoundingClientRect(), area=workspace.getBoundingClientRect();
   if(field.bottom>area.bottom-3)workspace.scrollTop+=field.bottom-area.bottom+3;
   if(field.top<area.top+3)workspace.scrollTop+=field.top-area.top-3;
  }
 });
}
window.addEventListener('resize',fitViewport);
if(viewport)viewport.addEventListener('resize',fitViewport);
workspace.addEventListener('focusin',fitViewport);
fitViewport();
paint();render();store();
})();
