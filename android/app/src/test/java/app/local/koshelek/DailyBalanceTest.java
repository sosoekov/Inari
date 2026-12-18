package app.local.koshelek;

import java.time.LocalDate;
import java.time.YearMonth;
import org.json.JSONArray;
import org.junit.Test;
import static org.junit.Assert.*;

public class DailyBalanceTest {
 private final LocalDate opening = LocalDate.of(2026, 12, 17);
 private final JSONArray data = new JSONArray();

 public DailyBalanceTest() throws Exception {
  Forecast.migrate(data);
  Forecast.init(data, opening, 4_000_000);
 }

 private JSONArray add(int type, LocalDate date, String name, long cents) {
  JSONArray row = new JSONArray().put(type).put(Forecast.id(YearMonth.from(date)))
      .put(name).put(cents).put(Integer.MAX_VALUE).put(date.getDayOfMonth());
  data.put(row);
  return row;
 }

 @Test public void unusedLimitExpiresAtMidnight() throws Exception {
  data.getJSONArray(0).put(3, 100_000);
  add(0, opening, "Покупка", 40_000);
  LocalDate next = opening.plusDays(1);

  assertEquals(3_900_000, Forecast.balance(data, opening, opening));
  assertEquals(3_960_000, Forecast.current(data, next));
  assertEquals(3_960_000, Forecast.balance(data, next, opening));
  assertEquals(3_860_000, Forecast.balance(data, next, next));
  assertEquals(3_760_000, Forecast.balance(data, next, next.plusDays(1)));
 }

 @Test public void restartAndMissedDaysRecalculateFromHistory() throws Exception {
  data.getJSONArray(0).put(3, 100_000);
  add(0, opening, "Покупка", 140_000);
  add(1, opening.plusDays(1), "Доход", 50_000);
  add(0, opening.plusDays(2), "Покупка", 20_000);
  LocalDate next = opening.plusDays(1);
  assertEquals(0, Forecast.remaining(data, opening));
  assertEquals(3_860_000, Forecast.balance(data, next, opening));
  LocalDate reopened = opening.plusDays(4);
  String saved = data.toString();
  JSONArray restored = new JSONArray(saved);

  assertEquals(3_890_000, Forecast.current(data, reopened));
  assertEquals(3_890_000, Forecast.current(restored, reopened));
  assertEquals(3_790_000, Forecast.balance(restored, reopened, reopened));
  assertEquals(saved, restored.toString());

  restored.getJSONArray(2).put(3, 160_000);
  assertEquals(3_870_000, Forecast.current(restored, reopened));
  assertEquals(3_770_000, Forecast.balance(restored, reopened, reopened));
 }

 @Test public void overduePlanDoesNotBecomeAnActualExpense() throws Exception {
  data.getJSONArray(0).put(3, 100_000);
  LocalDate scheduled = opening.plusDays(1);
  add(5, scheduled, "Подарок", 100_000);
  assertEquals(3_800_000, Forecast.balance(data, scheduled, scheduled));
  assertEquals(4_000_000, Forecast.current(data, scheduled));

  LocalDate next = scheduled.plusDays(1);
  assertEquals(4_000_000, Forecast.current(data, next));
  assertEquals(4_000_000, Forecast.balance(data, next, scheduled));
  assertEquals(3_900_000, Forecast.balance(data, next, next));
  assertEquals(5, data.getJSONArray(2).getInt(0));
 }

 @Test public void openingBalanceAlreadyIncludesExistingEntries() throws Exception {
  data.remove(1);
  add(0, opening.minusDays(1), "История", 10_000);
  add(0, opening, "Учтённый расход", 40_000);
  add(1, opening, "Учтённый доход", 50_000);
  Forecast.init(data, opening, 4_000_000);
  add(0, opening, "Новый расход", 30_000);

  LocalDate next = opening.plusDays(1);
  JSONArray restored = new JSONArray(data.toString());
  assertEquals(3_970_000, Forecast.current(restored, next));
  assertEquals(6, restored.length());
  assertEquals("История", restored.getJSONArray(1).getString(2));
 }

 @Test public void completedPlanUsesPurchaseDateInSameMonth() throws Exception {
  assertPlanMovesToPurchaseDate(LocalDate.of(2026, 12, 20));
 }

 @Test public void completedPlanUsesPurchaseDateAcrossMonths() throws Exception {
  assertPlanMovesToPurchaseDate(LocalDate.of(2027, 1, 20));
 }

 private void assertPlanMovesToPurchaseDate(LocalDate scheduled) throws Exception {
  LocalDate purchase = opening.plusDays(1);
  LocalDate next = purchase.plusDays(1);
  JSONArray plan = add(5, scheduled, "Подарок", 100_000);

  assertEquals(4_000_000, Forecast.current(data, purchase));
  assertEquals(3_900_000, Forecast.balance(data, purchase, scheduled));
  Forecast.completePlan(plan, purchase);
  Forecast.completePlan(plan, next);

  assertEquals(3, data.length());
  assertSame(plan, data.getJSONArray(2));
  assertEquals(0, plan.getInt(0));
  assertEquals(Forecast.id(YearMonth.from(purchase)), plan.getInt(1));
  assertEquals("Подарок", plan.getString(2));
  assertEquals(100_000, plan.getLong(3));
  assertEquals(purchase.getDayOfMonth(), plan.getInt(5));
  assertEquals(4_000_000, Forecast.balance(data, purchase, opening));
  assertEquals(3_900_000, Forecast.current(data, purchase));
  assertEquals(3_900_000, Forecast.current(data, next));
  assertEquals(3_900_000, Forecast.balance(data, next, scheduled));
 }
}
