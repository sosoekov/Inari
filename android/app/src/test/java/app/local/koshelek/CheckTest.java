package app.local.koshelek;
import java.time.*;
import org.json.*;
public class CheckTest {
 @org.junit.Test public void verify()throws Exception{
 LocalDate today=LocalDate.of(2028,2,25);
 int m=Forecast.id(YearMonth.from(today));
 JSONArray a=new JSONArray("[[1,"+m+",'salary',100000,99999],[2,"+m+",'rent',30000,99999,"+m+"]]");
 Forecast.migrate(a);Forecast.migrate(a);
 assert a.length()==3;
 JSONArray r=a.getJSONArray(1);
 assert Forecast.paid(r,m);
 r.put(5,31);
 a.getJSONArray(2).put(3,1000);
 assert Forecast.balance(a,today,today)==70000;
 r.remove(6);
 assert Forecast.balance(a,today,today.plusDays(3))==97000;
 assert Forecast.balance(a,today,today.plusDays(4))==66000;
 a.put(new JSONArray().put(5).put(m).put("plan").put(20000).put(99999).put(27));
 assert Forecast.balance(a,today,today.plusDays(1))==99000;
 assert Forecast.balance(a,today,today.plusDays(2))==78000;
 a.getJSONArray(3).put(0,0);
 assert Forecast.balance(a,today,today.plusDays(2))==78000;
 a.remove(3);
 assert Forecast.balance(a,today,today.plusDays(5))==65000;
 assert Forecast.balance(a,today,today.plusDays(35))==5000;
 System.out.println("OK");
 }}
