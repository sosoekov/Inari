package app.local.koshelek;
import java.time.*;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;
public class EveningTest {
 LocalDate today=LocalDate.of(2028,2,29);
 int m=Forecast.id(YearMonth.from(today));
 JSONArray data=new JSONArray();
 JSONArray add(int type,long cents){
  JSONArray r=new JSONArray().put(type).put(m).put("test").put(cents).put(Integer.MAX_VALUE).put(29);
  data.put(r);return r;
 }
 public EveningTest(){Forecast.init(data,today,5030000);add(4,100000);add(0,30000);}
 @Test public void partial(){
  assertEquals(5000000,Forecast.current(data,today));
  assertEquals(70000,Forecast.remaining(data,today));
  assertEquals(4930000,Forecast.balance(data,today,today));
  assertEquals(4830000,Forecast.balance(data,today,today.plusDays(1)));
 }
 @Test public void over(){
  add(0,80000);
  assertEquals(0,Forecast.remaining(data,today));
  assertEquals(4920000,Forecast.balance(data,today,today));
 }
 @Test public void payments()throws Exception{
  JSONArray rent=add(2,10000),plan=add(5,50000);
  assertEquals(5000000,Forecast.current(data,today));
  assertEquals(4870000,Forecast.balance(data,today,today));
  rent.put(m);plan.put(0,0).put(6,"planned");
  assertEquals(4940000,Forecast.current(data,today));
  assertEquals(4870000,Forecast.balance(data,today,today));
 }
}
