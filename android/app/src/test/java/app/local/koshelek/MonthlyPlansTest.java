package app.local.koshelek;

import java.time.YearMonth;
import java.util.Arrays;
import org.json.JSONArray;
import org.junit.Test;
import static org.junit.Assert.*;

public class MonthlyPlansTest {
 private final YearMonth month=YearMonth.of(2028,1);
 private final int id=Forecast.id(month);
 private JSONArray row(int type,int period,int day,long cents){
  return new JSONArray().put(type).put(period).put("test").put(cents).put(Integer.MAX_VALUE).put(day);
 }

 @Test public void ordersByDayAndKeepsOriginalIndices(){
  JSONArray data=new JSONArray().put(row(5,id,31,301)).put(row(5,id,0,50))
    .put(row(5,id,10,200)).put(row(5,id,1,100)).put(row(5,id,10,205));
  MonthlyPlans plans=new MonthlyPlans(data,month);
  assertEquals(Arrays.asList(3,4,2,0,1),plans.indices);
  assertEquals(856,plans.total);
  assertEquals(31,data.optJSONArray(0).optInt(5));
 }

 @Test public void excludesOtherMonthsAndCompletedPlans()throws Exception{
  JSONArray data=new JSONArray().put(row(5,id-1,31,40)).put(row(5,id+1,1,50))
    .put(row(2,id,1,60)).put(row(1,id,1,70)).put(row(5,id,2,3000000000L));
  assertEquals(3000000000L,new MonthlyPlans(data,month).total);
  data.getJSONArray(4).put(0,0);
  MonthlyPlans plans=new MonthlyPlans(data,month);
  assertTrue(plans.indices.isEmpty());
  assertEquals(0,plans.total);
 }

 @Test public void keepsEarlierPlansVisibleButCountsFromOpeningDay(){
  JSONArray data=new JSONArray()
    .put(row(5,id,20,200000)).put(row(5,id,10,100000))
    .put(row(5,id,15,50000)).put(row(5,id-1,31,80000))
    .put(row(5,id+1,1,70000));
  Forecast.init(data,month.atDay(15),1000000);
  MonthlyPlans plans=new MonthlyPlans(data,month);
  assertEquals(Arrays.asList(1,2,0),plans.indices);
  assertEquals(250000,plans.total);
  assertEquals(1000000-plans.total,Forecast.balance(data,month.atDay(15),month.atEndOfMonth()));
  assertEquals(0,new MonthlyPlans(data,month.minusMonths(1)).total);
  assertEquals(70000,new MonthlyPlans(data,month.plusMonths(1)).total);
 }

 @Test public void recurringIncludesPaidAndOnlyActiveRowsInDayOrder()throws Exception{
  JSONArray data=new JSONArray().put(row(2,id-1,31,900)).put(row(2,id,0,50))
   .put(row(2,id,11,400).put(id)).put(row(2,id,1,100))
   .put(row(2,id+1,2,500)).put(row(2,id-1,3,200).put(4,id))
   .put(row(5,id,7,300)).put(row(0,id,1,90));
  Forecast.init(data,month.atDay(15),100000);
  MonthlyPlans payments=new MonthlyPlans(data,month,true);
  assertEquals(Arrays.asList(3,2,0,1),payments.indices);
  assertEquals(1450,payments.total);
  assertEquals(1950,new MonthlyPlans(data,month.plusMonths(1),true).total);
  assertEquals(0,new MonthlyPlans(data,month.minusMonths(2),true).total);
 }
 @Test public void recurringUsesLastDayOfFebruary(){
  JSONArray data=new JSONArray().put(row(2,id,31,120)).put(row(2,id,28,30)).put(row(2,id,1,50));
  MonthlyPlans payments=new MonthlyPlans(data,month.plusMonths(1),true);
  assertEquals(Arrays.asList(2,1,0),payments.indices);
  assertEquals(29,Forecast.day(data.optJSONArray(0),month.plusMonths(1)));
  assertEquals(200,payments.total);
 }
}
