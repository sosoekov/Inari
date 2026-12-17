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
}
