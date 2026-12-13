package mealplanner;

import java.time.DayOfWeek;
import java.time.format.TextStyle;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/** The meals chosen for one day of the week: one meal name per category. */
public class DayPlan {
  private final DayOfWeek day;
  // EnumMap keeps the categories in enum order: breakfast, lunch, dinner
  private final Map<Category, String> meals = new EnumMap<>(Category.class);

  DayPlan(DayOfWeek day) {
    this.day = day;
  }

  /** "Monday", as printed and as stored in the plan table. */
  String getDayName() {
    return day.getDisplayName(TextStyle.FULL, Locale.ENGLISH);
  }

  void setMeal(Category category, String meal) {
    meals.put(category, meal);
  }

  /** The chosen meals, in category order. Read-only. */
  Map<Category, String> getMeals() {
    return Collections.unmodifiableMap(meals);
  }

  /** The day's name, then one line per meal: "Breakfast: oatmeal". */
  @Override
  public String toString() {
    StringBuilder text = new StringBuilder(getDayName());
    meals.forEach((category, meal) ->
        text.append('\n').append(category.label()).append(": ").append(meal));
    return text.toString();
  }
}
