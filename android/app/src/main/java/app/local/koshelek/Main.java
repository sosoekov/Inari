package app.local.koshelek;
import android.app.*;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.math.BigDecimal;
import org.json.*;

public class Main extends Activity {
 static final int ink=0xff302639,accent=0xff6151bf,blush=0xffe6e1ff,lavender=0xffeee7fb,white=-1,grey=0xff685e70,bg=0xfffff9f6,red=0xffa82c60;
 Locale ru=new Locale("ru","RU");
 Vault vault;
 JSONArray data;
 YearMonth month=YearMonth.now();
 LinearLayout page;
 String[] types={"Расход","Доход","Ежемесячный платёж","Лимит расходов","Ежедневный лимит","Планируемый расход"};
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 void style(View v,int color,int pad){
  GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(18));v.setBackground(d);
  int p=dp(pad);v.setPadding(p,p,p,p);
 }
 LinearLayout box(LinearLayout parent,boolean row,int color,int pad){
  LinearLayout b=new LinearLayout(this);b.setOrientation(row?0:1);b.setGravity(Gravity.CENTER_VERTICAL);
  style(b,color,pad);
  if(parent!=null){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(8);parent.addView(b,lp);}
  return b;
 }
 android.graphics.Typeface regular,medium,bold,heading,subheading,logo,small;
 android.graphics.Typeface weight(int w){return font("manrope.ttf",w);}
 android.graphics.Typeface font(String file,int w){
  return new android.graphics.Typeface.Builder(getAssets(),file)
    .setFontVariationSettings("'wght' "+w).setFallback("sans-serif").build();
 }
 EditText field(){
  EditText e=new EditText(this);e.setTypeface(regular);e.setFontFeatureSettings("'tnum' 1");
  style(e,lavender,14);e.setTextColor(ink);e.setHintTextColor(grey);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
  lp.topMargin=dp(8);e.setLayoutParams(lp);
  return e;
 }
 AlertDialog showForm(AlertDialog.Builder builder){
  AlertDialog dialog=builder.create();
  GradientDrawable panel=new GradientDrawable();
  panel.setColor(bg);panel.setCornerRadius(dp(24));
  dialog.getWindow().setBackgroundDrawable(new InsetDrawable(panel,dp(16)));
  dialog.show();
  for(int action:new int[]{-1,-2,-3}){
   Button button=dialog.getButton(action);
   button.setTypeface(medium);button.setAllCaps(false);
   button.setTextColor(action==-3?red:accent);
  }
  return dialog;
 }
 TextView entry(LinearLayout parent,JSONArray r){
  String value=caption(r);
  int start=r.optString(2).length()+1;
  android.text.SpannableString text=new android.text.SpannableString(value);
  text.setSpan(new android.text.style.RelativeSizeSpan(13f/15f),start,value.length(),33);
  text.setSpan(new android.text.style.ForegroundColorSpan(grey),start,value.length(),33);
  TextView t=label(parent,"",15,ink);t.setText(text);return t;
 }
 TextView label(LinearLayout b,String s,int size,int color){
  TextView t=new TextView(this);t.setTypeface(s.contains("₽")?(size>=28?bold:medium):size<=13?small:regular);
  if(s.contains("₽")||s.matches("[0-9]{1,2}•?"))t.setFontFeatureSettings("'tnum' 1");
  if(size>=20)t.setLetterSpacing(-0.02f);
  if(size>=28&&s.contains("₽")){
   t.setMaxLines(1);t.setAutoSizeTextTypeUniformWithConfiguration(14,size,1,2);
  }
  t.setText(s);t.setTextSize(size);t.setTextColor(size>=28&&s.startsWith("-")?red:color);t.setPadding(0,dp(4),0,dp(4));b.addView(t);return t;
 }
 void grow(View t){t.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));}
 TextView button(LinearLayout b,String s,int color,int back,Runnable action){
  TextView t=label(b,s,16,color);t.setTypeface(medium);style(t,back,11);t.setGravity(17);t.setMinHeight(dp(48));t.setOnClickListener(v->action.run());return t;
 }
 public void onCreate(Bundle state){
  super.onCreate(state);small=weight(400);regular=weight(500);medium=weight(600);bold=weight(800);heading=font("onest.ttf",700);subheading=font("onest.ttf",600);logo=android.graphics.Typeface.createFromAsset(getAssets(),"unbounded.ttf");getWindow().addFlags(8192);
  getWindow().getDecorView().setSystemUiVisibility(8208);
  if(state!=null){
   month=YearMonth.parse(state.getString("m"));date=LocalDate.parse(state.getString("date"));tab=state.getInt("tab");
   String renderedDate=state.getString("lastDrawnDate");
   if(renderedDate!=null)lastDrawnDate=LocalDate.parse(renderedDate);
  }
  vault=new Vault(getNoBackupFilesDir());
  try{data=vault.open();Forecast.migrate(data);}catch(Exception e){
   new AlertDialog.Builder(this).setMessage("Не удалось открыть зашифрованные данные. Файл оставлен без изменений.").setCancelable(false).setPositiveButton("Закрыть",(d,i)->finish()).show();return;
  }
  draw();
  Updates.auto(this);
 }
 private LocalDate lastDrawnDate;
 private final BroadcastReceiver dateChanges=new BroadcastReceiver(){
  public void onReceive(Context context,Intent intent){refreshDate();}
 };
 @Override protected void onStart(){
  super.onStart();
  IntentFilter filter=new IntentFilter(Intent.ACTION_DATE_CHANGED);
  filter.addAction(Intent.ACTION_TIME_CHANGED);
  filter.addAction(Intent.ACTION_TIMEZONE_CHANGED);
  registerReceiver(dateChanges,filter);
 }
 @Override protected void onResume(){
  super.onResume();
  refreshDate();
 }
 @Override protected void onStop(){
  unregisterReceiver(dateChanges);
  super.onStop();
 }
 private void refreshDate(){
  if(lastDrawnDate!=null&&!lastDrawnDate.equals(LocalDate.now()))draw();
 }
 protected void onSaveInstanceState(Bundle s){
  super.onSaveInstanceState(s);
  s.putString("date",date.toString());s.putInt("tab",tab);s.putString("m",month.toString());
  if(lastDrawnDate!=null)s.putString("lastDrawnDate",lastDrawnDate.toString());
 }
 String money(long v){return String.format(ru,v%100==0?"%,.0f ₽":"%,.2f ₽",BigDecimal.valueOf(v,2));}
 int m(){return month.getYear()*12+month.getMonthValue();}
 boolean paid(JSONArray r){for(int j=6;j<r.length();j++)if(r.optInt(j)==m())return true;return false;}
 boolean visible(JSONArray r){return r.optInt(0)==2?r.optInt(1)<=m()&&m()<r.optInt(4):r.optInt(1)==m();}
 MonthStrip strip;
 class MonthStrip extends HorizontalScrollView {
  int step,velocity;
  boolean dragged;
  float origin;
  MonthStrip(){
   super(Main.this);
   setHorizontalScrollBarEnabled(false);
   LinearLayout row=box(null,true,0,0);
   addView(row);
   String[] names={"Янв","Фев","Мар","Апр","Май","Июн","Июл","Авг","Сен","Окт","Ноя","Дек"};
   step=Math.max(dp(60),(getResources().getDisplayMetrics().widthPixels-dp(32))/5);
   step=Math.max(step,Math.round(52*getResources().getDisplayMetrics().scaledDensity));
   for(int i=-15;i<=15;i++){
    final int offset=i;
    YearMonth item=month.plusMonths(i);
    boolean selected=i==0;
    String name=names[item.getMonthValue()-1];
    if(selected||item.getMonthValue()==1)name+="\n"+item.getYear();
    TextView t=button(row,name,selected?accent:grey,selected?lavender:0,()->choose(offset));
    t.setTextSize(15);t.setPadding(0,dp(2),0,dp(2));t.setSelected(selected);
    t.setTypeface(selected?medium:regular);
    t.setContentDescription(item.format(DateTimeFormatter.ofPattern("LLLL yyyy",ru)));
    t.setLayoutParams(new LinearLayout.LayoutParams(step,-2));
    t.setOnLongClickListener(v->{month=YearMonth.now();date=LocalDate.now();Main.this.draw();return true;});
   }
  }
  int center(){return 15*step+(step-getWidth())/2;}
  void choose(int offset){
   if(strip!=this)return;
   if(offset==0){smoothScrollTo(center(),0);return;}
   month=month.plusMonths(offset);
   date=month.equals(YearMonth.now())?LocalDate.now():month.atDay(1);
   Main.this.draw();
  }
  protected void onLayout(boolean changed,int l,int t,int r,int b){
   super.onLayout(changed,l,t,r,b);
   if(changed)scrollTo(center(),0);
  }
  public void fling(int speed){velocity=speed;}
  public boolean dispatchTouchEvent(MotionEvent e){
   int action=e.getActionMasked();
   if(action==MotionEvent.ACTION_DOWN){origin=e.getX();dragged=false;velocity=0;}
   if(action==MotionEvent.ACTION_MOVE&&Math.abs(e.getX()-origin)>ViewConfiguration.get(Main.this).getScaledTouchSlop())dragged=true;
   boolean handled=super.dispatchTouchEvent(e);
   if(action==MotionEvent.ACTION_UP&&dragged){
    int offset=Navigation.offset(getScrollX()-center(),step,velocity);
    post(()->choose(offset));
   }else if(action==MotionEvent.ACTION_CANCEL)smoothScrollTo(center(),0);
   return handled;
  }
 }
 FrameLayout pager;
 View[] screens;
 MonthStrip[] strips;
 ImageButton[] buttons;
 boolean enabled,track,drag;
 float startX,startY,shift;
 VelocityTracker speed;
 android.animation.ValueAnimator settling;

 void prepare(int index){
  if(index<0||index>=5||screens[index]!=null)return;
  int old=tab;LinearLayout saved=page;
  tab=index;strip=null;
  View child=buildScreen();
  screens[index]=child;strips[index]=strip;
  child.setVisibility(index==old?View.VISIBLE:View.INVISIBLE);
  pager.addView(child,new FrameLayout.LayoutParams(-1,-1));
  tab=old;strip=strips[old];page=saved;
 }
 void warm(){
  FrameLayout owner=pager;
  owner.postOnAnimation(()->{if(owner==pager&&enabled){prepare(tab-1);prepare(tab+1);}});
 }
 void slide(float x){
  shift=x;
  int next=tab+(x<0?1:-1);
  if(x!=0)prepare(next);
  for(int i=0;i<5;i++){
   View v=screens[i];if(v==null)continue;
   boolean show=i==tab||(x!=0&&i==next);
   if(show)v.setTranslationX(x+(i-tab)*pager.getWidth());
   v.setVisibility(show?View.VISIBLE:View.INVISIBLE);
  }
 }
 void settle(int next,float velocity){
  float end=(tab-next)*pager.getWidth();
  float distance=Math.abs(end-shift);
  android.animation.ValueAnimator anim=android.animation.ValueAnimator.ofFloat(shift,end);
  settling=anim;
  anim.setDuration((long)Math.max(120,Math.min(290,110+215*distance/Math.max(1,pager.getWidth())-Math.abs(velocity)*0.024f)));
  anim.setInterpolator(new android.view.animation.PathInterpolator(.2f,.65f,.3f,1f));
  anim.addUpdateListener(a->slide((Float)a.getAnimatedValue()));
  anim.addListener(new android.animation.AnimatorListenerAdapter(){
   public void onAnimationEnd(android.animation.Animator a){
    if(settling!=a)return;
    settling=null;tab=next;strip=strips[tab];slide(0);
    for(int i=0;i<5;i++){
     buttons[i].setSelected(i==tab);
     buttons[i].setColorFilter(i==tab?accent:0xff807b8e);
    }
    warm();
   }
  });
  anim.start();
 }
 public boolean dispatchTouchEvent(MotionEvent e){
  int action=e.getActionMasked();
  if(action==MotionEvent.ACTION_DOWN){
   if(settling!=null)settling.end();
   startX=e.getX();startY=e.getY();drag=false;
   track=enabled&&pager.getWidth()>0;
   if(strip!=null){
    int[] p=new int[2];strip.getLocationOnScreen(p);
    if(e.getRawY()>=p[1]&&e.getRawY()<p[1]+strip.getHeight())track=false;
   }
   if(speed==null)speed=VelocityTracker.obtain();else speed.clear();
  }
  if(speed!=null)speed.addMovement(e);
  if(action==MotionEvent.ACTION_POINTER_DOWN)track=false;
  float dx=e.getX()-startX,dy=e.getY()-startY;
  if(track&&!drag&&action==MotionEvent.ACTION_MOVE){
   int axis=Navigation.axis(dx,dy,ViewConfiguration.get(this).getScaledTouchSlop());
   if(axis<0)track=false;
   if(axis>0){
    drag=true;
    MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);
    super.dispatchTouchEvent(cancel);cancel.recycle();
   }
  }
  if(drag){
   if(action==MotionEvent.ACTION_MOVE&&track){
    slide(Navigation.position(tab,dx,pager.getWidth()));
   }
   if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
    speed.computeCurrentVelocity(1000);
    float velocity=speed.getXVelocity()/getResources().getDisplayMetrics().density;
    int next=track&&action==MotionEvent.ACTION_UP?Navigation.release(tab,shift,pager.getWidth(),velocity,dp(14)):tab;
    drag=false;track=false;settle(next,velocity);
   }
   return true;
  }
  return super.dispatchTouchEvent(e);
 }
 LocalDate date=LocalDate.now();
 int tab;
 void draw(){
  LocalDate today=LocalDate.now();
  if(lastDrawnDate!=null&&!lastDrawnDate.equals(today)){
   if(date.equals(lastDrawnDate)){date=today;month=YearMonth.from(today);}
   else if(tab==0&&month.equals(YearMonth.from(lastDrawnDate)))month=YearMonth.from(today);
  }
  lastDrawnDate=today;
  if(!YearMonth.from(date).equals(month))date=month.atDay(1);

  LinearLayout root=box(null,false,bg,0);
  root.setGravity(Gravity.TOP);
  if(settling!=null){android.animation.ValueAnimator old=settling;settling=null;old.cancel();}
  shift=0;drag=track=false;
  screens=new View[5];strips=new MonthStrip[5];buttons=new ImageButton[5];
  pager=new FrameLayout(this);
  root.addView(pager,new LinearLayout.LayoutParams(-1,0,1));
  root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
  enabled=Forecast.anchor(data)!=null;
  prepare(tab);
  if(!enabled){setContentView(root);root.requestApplyInsets();return;}
  warm();
  LinearLayout dock=box(root,true,white,0);
  dock.setBackgroundColor(white);
  dock.setLayoutParams(new LinearLayout.LayoutParams(-1,-2));
  root.setBackgroundColor(white);
  String[] names={"Главная","Календарь","Регулярные платежи","Внести","Настройки"};
  String[] icons={"home","calendar","card","add","settings"};
  for(int i=0;i<5;i++){
   final int k=i;
   ImageButton t=new ImageButton(this);buttons[i]=t;
   t.setBackgroundColor(white);
   t.setScaleType(ImageView.ScaleType.CENTER);
   t.setImageResource(getResources().getIdentifier("nav_"+icons[i],"drawable",getPackageName()));
   t.setColorFilter(tab==i?accent:0xff807b8e);
   t.setContentDescription(names[i]);t.setTooltipText(names[i]);t.setSelected(tab==i);
   t.setOnClickListener(v->{tab=k;draw();});
   dock.addView(t,new LinearLayout.LayoutParams(0,dp(52),1));
  }
  setContentView(root);root.requestApplyInsets();
 }
 LinearLayout buildScreen(){
  JSONArray a=Forecast.anchor(data);
  LinearLayout body=box(null,false,bg,0);
  body.setGravity(Gravity.TOP);
  body.setPadding(dp(16),dp(6),dp(16),0);
  body.setLayoutParams(new LinearLayout.LayoutParams(-1,0,1));
  String title=month.format(DateTimeFormatter.ofPattern("LLLL yyyy",ru));
  if(a!=null){
   String[] headings={"Главная","Календарь","Регулярные платежи","Внести операцию","Настройки"};
   LinearLayout header=box(body,true,0,0);
   TextView titleView=label(header,headings[tab],22,ink);titleView.setTypeface(heading);grow(titleView);
   if(tab==0||tab==2||(tab==1&&!date.isBefore(LocalDate.now()))){
    String hint=tab==0?"Внести операцию":tab==1?"Запланировать расход":"Добавить регулярный платёж";
    TextView plus=button(header,"+",accent,0,()->{if(tab==0){tab=3;draw();}else edit(tab==1?5:2,-1);});
    plus.setTextSize(30);plus.setMinWidth(dp(48));plus.setPadding(0,0,0,0);plus.setContentDescription(hint);plus.setTooltipText(hint);
   }
   strip=null;
   if(tab!=4){
    strip=new MonthStrip();
    body.addView(strip,new LinearLayout.LayoutParams(-1,-2));
   }
  }
  ScrollView scroll=new ScrollView(this);body.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  page=box(null,false,0,0);scroll.addView(page);
  page.setPadding(0,0,0,dp(14));

  if(a==null){

   label(page,"Inari",32,ink).setTypeface(logo);
   label(page,"Сколько денег у вас сейчас?",22,ink).setTypeface(heading);
   label(page,"Укажите остаток на сегодня. Старые операции и уже внесённые сегодня доходы и расходы в него входят. Планы и неоплаченные платежи на сегодня будут вычтены.",16,grey);
   EditText input=field();input.setHint("Текущий баланс, ₽");input.setInputType(12290);page.addView(input);
   button(box(page,false,0,0),"Начать учёт",white,accent,()->{
    try{
     long v=new BigDecimal(input.getText().toString().trim().replace(',','.')).movePointRight(2).longValueExact();
     if(v< -99999999999L||v>99999999999L)throw new ArithmeticException();
     Forecast.init(data,LocalDate.now(),v);commit();
    }catch(ArithmeticException|NumberFormatException e){input.setError("Введите сумму с точностью до копеек");}
   });
   return body;
  }
  LocalDate today=LocalDate.now(),from=Forecast.start(a);
  long out=0,due=0,limit=0;int idx=-1;
  for(int i=0;i<data.length();i++){
   JSONArray r=data.optJSONArray(i);if(!visible(r))continue;
   long v=r.optLong(3);int t=r.optInt(0);
   if(t==3){limit=v;idx=i;continue;}
   if(!Forecast.included(r,month,from)||t==1)continue;
   LocalDate when=month.atDay(Forecast.day(r,month));
   if(t==5||t==2&&!paid(r)||when.isAfter(today)&&t!=2)due+=v;
   else out+=v;

  }
  long daily=data.optJSONArray(settings()).optLong(3);
  final int pos=idx;
  if(tab==0){
   LinearLayout card=box(page,false,lavender,18);
   label(card,"Баланс на конец месяца с планами",15,ink);
   label(card,projection(month.atEndOfMonth()),30,ink);
   LinearLayout summary=box(page,false,white,14);
   pair(summary,"Расходы",money(out));
   pair(summary,"Платежи и планы",money(due));
   if(idx>=0)pair(summary,"Остаток лимита",money(limit-out-due));
   if(month.equals(YearMonth.now())){
    label(box(page,false,0,0),"На сегодня",18,ink).setTypeface(subheading);
    LinearLayout current=box(page,false,white,14);
    pair(current,"Текущий баланс",money(Forecast.current(data,today)));
    pair(current,"На покупки",daily>0?money(Forecast.remaining(data,today)):"Без лимита");
    pair(current,"Прогноз на вечер",projection(today));
   }
   section(false);
  }else if(tab==1)calendarPage(body);
  else if(tab==2)section(true);
  else if(tab==3)section(false);
  else{


   button(box(page,false,0,0),"Лимит расходов · "+title+"\n"+(idx<0?"Задать":money(limit)),ink,white,()->edit(3,pos));
   button(box(page,false,0,0),"Ежедневный лимит\n"+(daily==0?"Задать":money(daily)),ink,white,()->edit(4,settings()));
   label(page,"Из прогноза вычитается остаток лимита на сегодня и полный лимит на каждый следующий день. Планы и подписки учитываются отдельно.",14,grey);
   button(box(page,false,0,0),"Начальный баланс · "+from.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))+"\n"+money(a.optLong(3)),ink,white,()->correct(a));
   Updates.menu(this,page);
  }
  return body;
 }
 String projection(LocalDate target){
  if(target.isBefore(Forecast.start(Forecast.anchor(data))))return "До начала учёта";
  return money(Forecast.balance(data,LocalDate.now(),target));
 }
 void correct(JSONArray a){
  EditText input=field();input.setInputType(12290);
  input.setText(BigDecimal.valueOf(a.optLong(3),2).toPlainString());
  LinearLayout form=box(null,false,0,20);form.addView(input);
  AlertDialog d=showForm(new AlertDialog.Builder(this).setTitle("Начальный баланс").setMessage("Исправить исходную сумму без изменения даты начала учёта").setView(form).setPositiveButton("Сохранить",null).setNegativeButton("Отмена",null));
  d.getButton(-1).setOnClickListener(v->{
   try{
    long n=new BigDecimal(input.getText().toString().trim().replace(',','.')).movePointRight(2).longValueExact();
    if(n< -99999999999L||n>99999999999L)throw new ArithmeticException();
    a.put(3,n);d.dismiss();commit();
   }catch(Exception e){input.setError("Проверьте сумму");}
  });
 }
 void pair(LinearLayout card,String name,String value){
  LinearLayout row=box(card,true,0,0);grow(label(row,name,15,ink));label(row,value,17,value.startsWith("-")?red:ink);
 }
 void section(boolean recurring){
  MonthlyPlans plans=new MonthlyPlans(data,month,recurring);
  if(recurring)pair(box(page,false,lavender,12),"Итого за месяц",money(plans.total));
  if(tab==3)label(page,"Планы",18,ink).setTypeface(subheading);
  List<Integer> rows=new ArrayList<>(plans.indices);
  int planCount=rows.size();
  if(!recurring){
   for(int i=data.length()-1;i>=0;i--){
    JSONArray r=data.optJSONArray(i);int type=r.optInt(0);
    if((type==0||type==1)&&visible(r))rows.add(i);
   }
  }
  for(int pos=0;pos<=rows.size();pos++){
   if(tab==3&&pos==planCount){
    if(planCount==0)label(page,"На этот месяц планов нет",14,grey);
    pair(box(page,false,lavender,12),"Итого по планам",money(plans.total));
    button(box(page,false,0,0),"Запланировать расход",white,accent,()->edit(5,-1));
    page.addView(new Space(this),new LinearLayout.LayoutParams(-1,dp(12)));
    button(box(page,false,0,0),"Доход",ink,white,()->edit(1,-1));
    button(box(page,false,0,0),"Расход",ink,white,()->edit(0,-1));
   }
   if(pos==rows.size())break;
   if(!recurring&&pos==planCount)label(box(page,false,0,0),"Операции",18,ink).setTypeface(subheading);
   int index=rows.get(pos);
   JSONArray r=data.optJSONArray(index);int type=r.optInt(0);
   LinearLayout row=box(page,true,white,12);
   TextView name=entry(row,r);grow(name);
   label(row,(type==1?"+ ":type==0?"− ":"")+money(r.optLong(3)),17,type==1?accent:ink);
   if(type==5)button(row,"В расход",accent,bg,()->complete(index));
   if(recurring){
    CheckBox check=new CheckBox(this);check.setContentDescription("Оплачено");check.setChecked(paid(r));row.addView(check);
    check.setOnClickListener(v->{
     if(paid(r)){for(int k=6;k<r.length();k++)if(r.optInt(k)==m()){r.remove(k);break;}}
     else r.put(m());
     commit();
    });
   }
   row.setOnClickListener(v->edit(type,index));
  }
  if(rows.isEmpty())label(page,recurring?"Добавьте подписку, аренду или кредит.":"Здесь появятся доходы и разовые расходы.",14,grey);
  else label(page,recurring?"Галочка означает, что платёж внесён.":"Нажмите на запись, чтобы изменить её.",13,grey);
 }
 void commit(){
  try{vault.save(data);}catch(Exception e){Toast.makeText(this,"Ошибка записи. Откройте приложение заново.",1).show();finish();return;}
  draw();
 }
 void edit(int type,int index){
  JSONArray old=index<0?null:data.optJSONArray(index);
  LinearLayout form=box(null,false,0,20);
  EditText name=field(),amount=field();
  name.setHint("Название");name.setSingleLine();amount.setHint("Сумма, ₽");amount.setInputType(8194);
  if(type!=3&&type!=4)form.addView(name);form.addView(amount);
  boolean dated=type!=3&&type!=4;
  LocalDate initial=old!=null?month.atDay(Forecast.day(old,month)):tab==1?date:month.equals(YearMonth.now())?LocalDate.now():month.atDay(1);
  if(type==5&&old==null&&initial.isBefore(LocalDate.now()))initial=LocalDate.now();
  LocalDate[] chosen={initial};
  int[] recurringDay={old==null?initial.getDayOfMonth():old.optInt(5)};
  if(dated){
   label(form,type==2?"День списания каждый месяц":"Дата",14,grey);
   TextView pick=button(form,"",accent,lavender,()->{});
   DateTimeFormatter fmt=DateTimeFormatter.ofPattern("d MMMM yyyy",ru);
   Runnable refresh=()->pick.setText(type==2?(recurringDay[0]>0?recurringDay[0]+"-го числа":"Выбрать число"):chosen[0].format(fmt));
   refresh.run();
   pick.setOnClickListener(v->{
    if(type==2){
     LinearLayout grid=box(null,false,bg,8);
     ScrollView container=new ScrollView(this);container.addView(grid);
     AlertDialog days=new AlertDialog.Builder(this).setTitle("День списания").setView(container).setNegativeButton("Отмена",null).create();
     for(int i=1;i<=31;i+=6){
      LinearLayout line=box(grid,true,0,0);
      for(int j=i;j<i+6;j++){
       final int d=j;
       if(d>31){Space space=new Space(this);line.addView(space);grow(space);continue;}
       TextView cell=button(line,""+d,d==recurringDay[0]?white:ink,d==recurringDay[0]?accent:0,()->{
        recurringDay[0]=d;refresh.run();days.dismiss();
       });
       cell.setPadding(0,0,0,0);grow(cell);
      }
     }
     days.show();
    }else{
     LocalDate current=chosen[0];
     DatePickerDialog calendar=new DatePickerDialog(this,(picker,y,m,d)->{
      chosen[0]=LocalDate.of(y,m+1,d);refresh.run();
     },current.getYear(),current.getMonthValue()-1,current.getDayOfMonth());
     if(type==5&&old==null)calendar.getDatePicker().setMinDate(LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
     calendar.show();
    }
   });
  }
  if(type==4)label(form,"Сумма на обычные покупки за день. Сегодня учитывается остаток лимита, далее — вся сумма. Укажите 0, чтобы отключить.",15,ink);
  if(type==2)label(form,"В коротких месяцах списание переносится на последний день.",14,grey);
  if(old!=null){name.setText(old.optString(2));amount.setText(BigDecimal.valueOf(old.optLong(3),2).stripTrailingZeros().toPlainString());}
  if(type==2)label(form,"С этого месяца и далее. Прошлые месяцы сохранятся.",14,grey);
  if(type==3)label(form,"На выбранный месяц, включая неоплаченные обязательства.",14,grey);
  ScrollView wrap=new ScrollView(this);wrap.addView(form);
  AlertDialog.Builder builder=new AlertDialog.Builder(this).setTitle(types[type]).setView(wrap).setPositiveButton("Сохранить",null).setNegativeButton("Отмена",null);
  if(old!=null&&type!=4)builder.setNeutralButton(type==2?"Завершить":"Удалить",(d,i)->new AlertDialog.Builder(this).setMessage(type==2?"Убрать платёж с выбранного месяца и далее, включая отметки об оплате?":"Удалить запись?").setPositiveButton("Да",(a,b)->{truncate(index);commit();}).setNegativeButton("Отмена",null).show());
  AlertDialog dialog=showForm(builder);
  dialog.getButton(-1).setOnClickListener(v->{
   long cents;
   try{cents=new BigDecimal(amount.getText().toString().trim().replace(',','.')).movePointRight(2).longValueExact();if(cents<(type==4?0:1)||cents>99999999999L)throw new Exception();}
   catch(Exception e){amount.setError("До 999 999 999,99 ₽");return;}
   boolean single=dated&&type!=2;
   int n=single?chosen[0].getDayOfMonth():type==2?recurringDay[0]:0;
   if(type==2&&n==0){Toast.makeText(this,"Выберите день списания",Toast.LENGTH_SHORT).show();return;}
   if(type==5&&old==null&&chosen[0].isBefore(LocalDate.now())){Toast.makeText(this,"Выберите сегодня или будущую дату",Toast.LENGTH_SHORT).show();return;}
   int period=single?Forecast.id(YearMonth.from(chosen[0])):type==4?0:m();
   String title=name.getText().toString().trim();
   if(title.isEmpty())title=types[type];
   JSONArray r=new JSONArray().put(type).put(period).put(title).put(cents).put(old==null?Integer.MAX_VALUE:old.optInt(4,Integer.MAX_VALUE)).put(n);
   if(old!=null){
    if(type==0&&"planned".equals(old.optString(6)))r.put("planned");
    for(int k=6;k<old.length();k++)if(Math.abs(old.optInt(k))>=m())r.put(old.optInt(k));
    truncate(index);
   }
   if(single){date=chosen[0];month=YearMonth.from(date);}
   data.put(r);dialog.dismiss();commit();
  });
 }
 void truncate(int index){
  JSONArray r=data.optJSONArray(index);
  if(r.optInt(0)!=2||r.optInt(1)==m())data.remove(index);
  else try{r.put(4,m());}catch(JSONException e){throw new IllegalStateException(e);}
 }
 int settings(){for(int i=0;i<data.length();i++)if(data.optJSONArray(i).optInt(0)==4)return i;throw new IllegalStateException();}
 String caption(JSONArray r){
  int t=r.optInt(0);
  return r.optString(2)+"\n"+(!Forecast.included(r,month,Forecast.start(Forecast.anchor(data)))?"Вне расчёта · ":"")+(r.optInt(5)==0?"Укажите день":month.atDay(Forecast.day(r,month)).format(DateTimeFormatter.ofPattern("d MMM",ru)))+(t==5?" · план":t==2&&paid(r)?" · оплачено":"");
 }
 void complete(int index){
  LocalDate expenseDate=LocalDate.now();
  JSONArray plan=data.optJSONArray(index);
  new AlertDialog.Builder(this).setMessage("Перенести план в расходы за "+expenseDate.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))+"? Сумма будет учтена один раз.").setPositiveButton("Да",(a,b)->{
   try{Forecast.completePlan(plan,expenseDate);}catch(JSONException e){throw new IllegalStateException(e);}
   date=expenseDate;
   month=YearMonth.from(expenseDate);
   commit();
  }).setNegativeButton("Отмена",null).show();
 }
 public void onBackPressed(){if(tab!=0){tab=0;draw();}else super.onBackPressed();}
 void calendarPage(LinearLayout root){
  LocalDate today=LocalDate.now();
  LinearLayout card=box(page,false,lavender,14);
  label(card,(date.isBefore(today)?"По записям на ":"Прогноз на вечер · ")+date.format(DateTimeFormatter.ofPattern("d MMMM",ru)),15,ink);
  label(card,projection(date),30,ink);
  label(card,"Лимит · "+money(data.optJSONArray(settings()).optLong(3))+" в день   ›",14,ink).setOnClickListener(v->edit(4,settings()));
  LinearLayout grid=box(page,false,white,6),week=box(grid,true,0,0);
  for(String day:new String[]{"Пн","Вт","Ср","Чт","Пт","Сб","Вс"}){
   TextView t=label(week,day,13,grey);grow(t);t.setGravity(17);
  }
  boolean[] marks=new boolean[32];
  for(int j=0;j<data.length();j++){
   JSONArray r=data.optJSONArray(j);int t=r.optInt(0);
   if(visible(r)&&t!=3&&t!=4)marks[Forecast.day(r,month)]=true;
  }
  int skip=month.atDay(1).getDayOfWeek().getValue()-1;
  for(int i=0;i<42;i++){
   int n=i-skip+1;
   if(i%7==0){if(n>month.lengthOfMonth())break;week=box(grid,true,0,0);}
   boolean valid=n>0&&n<=month.lengthOfMonth(),selected=n==date.getDayOfMonth();
   TextView cell=label(week,valid?(""+n+(marks[n]?"•":"")):"",15,selected?white:ink);
   grow(cell);cell.setGravity(17);cell.setMinHeight(dp(39));
   if(valid){
    LocalDate chosen=month.atDay(n);
    style(cell,selected?accent:chosen.equals(today)?blush:0,0);
    cell.setOnClickListener(v->{date=chosen;draw();});
   }
  }
  label(page,"•  Дни с операциями и платежами",13,grey);
  int count=0;
  for(int j=data.length()-1;j>=0;j--){
   JSONArray r=data.optJSONArray(j);int t=r.optInt(0);
   if(t==3||t==4||!visible(r)||Forecast.day(r,month)!=date.getDayOfMonth())continue;
   final int index=j;count++;
   LinearLayout line=box(page,true,white,10);
   grow(entry(line,r));label(line,(t==1?"+ ":"− ")+money(r.optLong(3)),17,accent);
   line.setOnClickListener(v->edit(t,index));
   if(t==5)button(line,"В расход",accent,bg,()->complete(index));
  }
  if(count==0)label(page,"На этот день записей нет",15,ink);
  label(page,"До начала учёта платежи не вычитаются. После даты списания платёж учитывается даже без галочки. Сегодня вычитается остаток дневного лимита, далее — полный лимит.",13,grey);
 }
}
