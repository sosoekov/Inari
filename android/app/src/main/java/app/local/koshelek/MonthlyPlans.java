package app.local.koshelek;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.json.JSONArray;

final class MonthlyPlans {
 final List<Integer> indices=new ArrayList<>();
 final long total;

 MonthlyPlans(JSONArray data,YearMonth month){
  this(data,month,false);
 }

 MonthlyPlans(JSONArray data,YearMonth month,boolean recurring){
  int id=Forecast.id(month);
  JSONArray anchor=Forecast.anchor(data);
  LocalDate from=anchor==null?LocalDate.MIN:Forecast.start(anchor);
  long sum=0;
  // Keep the original indices for editing and completing plans.
  for(int i=data.length()-1;i>=0;i--){
   JSONArray row=data.optJSONArray(i);
   if(recurring){
    if(row.optInt(0)!=2||row.optInt(1)>id||row.optInt(4)<=id)continue;
   }else if(row.optInt(0)!=5||row.optInt(1)!=id)continue;
   indices.add(i);
   if(recurring||Forecast.included(row,month,from))sum+=row.optLong(3);
  }
  total=sum;
  indices.sort(Comparator.comparingInt(i->{
   JSONArray row=data.optJSONArray(i);
   return row.optInt(5)>0?Forecast.day(row,month):32;
  }));
 }
}
