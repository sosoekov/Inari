package app.local.koshelek;
import java.time.*;
import org.json.*;
public class OpeningTest {
 @org.junit.Test public void verify()throws Exception{
 LocalDate today=LocalDate.of(2026,12,15);
 int m=Forecast.id(YearMonth.from(today));
 JSONArray a=new JSONArray();
 Forecast.migrate(a);
 a.put(new JSONArray("[2,"+(m-1)+",'rent',500,99999,10]"));
 a.put(new JSONArray("[0,"+m+",'past',300,99999,1]"));
 a.put(new JSONArray("[1,"+m+",'salary',10000,99999,15]"));
 a.put(new JSONArray("[2,"+m+",'paid',200,99999,20,"+m+"]"));
 Forecast.init(a,today,10000);
 assert Forecast.balance(a,today,today)==10000;
 a.put(new JSONArray("[0,"+m+",'lunch',100,99999,15]"));
 a.put(new JSONArray("[2,"+m+",'past rent',50,99999,12]"));
 a.put(new JSONArray("[5,"+m+",'plan',150,99999,16]"));
 a.getJSONArray(0).put(3,10);
 a=new JSONArray(a.toString());
 assert Forecast.balance(a,today,today)==9900;
 assert Forecast.balance(a,today,today.plusDays(1))==9740;
 assert Forecast.balance(a,today,today.plusDays(16))==9590;
 assert Forecast.balance(a,today,today.plusDays(36))==8640;
 System.out.println("Opening OK");
 }}
