package app.local.koshelek;
import java.time.*;
import java.time.temporal.ChronoUnit;
import org.json.*;

class Forecast {
 static int id(YearMonth y){return y.getYear()*12+y.getMonthValue();}
 static YearMonth ym(int i){return YearMonth.of((i-1)/12,(i-1)%12+1);}
 static int day(JSONArray r,YearMonth y){return Math.min(y.lengthOfMonth(),Math.max(1,r.optInt(5)));}
 static boolean paid(JSONArray r,int m){for(int i=6;i<r.length();i++)if(r.optInt(i)==m)return true;return false;}
 static void migrate(JSONArray data)throws JSONException{
  for(int i=0;i<data.length();i++)if(data.getJSONArray(i).optInt(0)==4)return;
  for(int i=0;i<data.length();i++){
   JSONArray r=data.getJSONArray(i);
   for(int k=r.length();k>5;k--)r.put(k,r.get(k-1));
   r.put(5,r.optInt(0)==2?0:1);
  }
  data.put(new JSONArray().put(4).put(0).put("").put(0));
 }
 static JSONArray anchor(JSONArray data){
  for(int i=0;i<data.length();i++)if(data.optJSONArray(i).optInt(0)==6)return data.optJSONArray(i);
  return null;
 }
 static LocalDate start(JSONArray a){return LocalDate.parse(a.optString(2));}
 static void init(JSONArray data,LocalDate now,long cents){
  int m=id(YearMonth.from(now));
  for(int i=0;i<data.length();i++){
   JSONArray r=data.optJSONArray(i);int t=r.optInt(0);
   if((t==0||t==1)&&r.optInt(1)==m&&day(r,ym(m))==now.getDayOfMonth()||
      t==2&&paid(r,m))r.put(-m);
  }
  data.put(new JSONArray().put(6).put(0).put(now.toString()).put(cents));
 }
 static boolean included(JSONArray r,YearMonth month,LocalDate from){
  int m=id(month);
  return !month.atDay(day(r,month)).isBefore(from)&&!(paid(r,-m)&&id(YearMonth.from(from))==m&&(r.optInt(0)==2||day(r,month)==from.getDayOfMonth()));
 }
 static long remaining(JSONArray data,LocalDate today){
  YearMonth month=YearMonth.from(today);
  JSONArray a=anchor(data);
  LocalDate from=a==null?LocalDate.MIN:start(a);
  long limit=0,spent=0;
  for(int i=0;i<data.length();i++){
   JSONArray r=data.optJSONArray(i);
   if(r.optInt(0)==4)limit=r.optLong(3);
   if(r.optInt(0)==0&&r.optInt(1)==id(month)&&day(r,month)==today.getDayOfMonth()
      &&included(r,month,from)&&!"planned".equals(r.optString(6)))spent+=r.optLong(3);
  }
  return Math.max(0,limit-spent);
 }
 static long current(JSONArray data,LocalDate today){
  return calculate(data,today,today,true);
 }
 static long balance(JSONArray data,LocalDate today,LocalDate target){
  return calculate(data,today,target,false);
 }
 static void completePlan(JSONArray plan,LocalDate date)throws JSONException{
  if(plan.optInt(0)!=5)return;
  plan.put(0,0).put(1,id(YearMonth.from(date))).put(5,date.getDayOfMonth()).put(6,"planned");
 }
 private static long calculate(JSONArray data,LocalDate today,LocalDate target,boolean current){

  JSONArray a=anchor(data);
  LocalDate from=a==null?LocalDate.of(1,1,1):start(a);
  long total=a==null?0:a.optLong(3);
  int first=id(YearMonth.from(from)),last=id(YearMonth.from(target)),now=id(YearMonth.from(today));
  for(int i=0;i<data.length();i++){
   JSONArray r=data.optJSONArray(i);long amount=r.optLong(3);int start=r.optInt(1);
   switch(r.optInt(0)){
    case 4:
     if(!current&&!target.isBefore(today))
      total-=remaining(data,today)+amount*ChronoUnit.DAYS.between(today,target);
     break;
    case 2:
     int begin=Math.max(first,start),end=Math.min(last,r.optInt(4)-1);
     if(begin<=end&&!included(r,ym(begin),from))begin++;
     if(end>=begin){
      total-=amount*(end-begin+1L);
      if(end==last && (day(r,ym(last))>target.getDayOfMonth()||current&&day(r,ym(last))==target.getDayOfMonth()) && !(last==now&&paid(r,last)))total+=amount;
     }
     break;
    case 6:case 3:break;
    case 5:
     // Uncompleted plans affect forecasts only from today onward.
     if(!current&&start>=now&&start<=last){
      YearMonth month=ym(start);
      LocalDate scheduled=month.atDay(day(r,month));
      if(!scheduled.isBefore(today)&&!scheduled.isAfter(target)&&included(r,month,from))total-=amount;
     }
     break;
    default:
     if(start>=first&&included(r,ym(start),from)&&(start<last || start==last&&day(r,ym(last))<=target.getDayOfMonth()))
      total+=r.optInt(0)==1?amount:-amount;
   }
  }
  return total;
 }
}
