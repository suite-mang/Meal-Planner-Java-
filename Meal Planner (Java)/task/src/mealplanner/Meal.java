package mealplanner;

import java.util.List;

public class Meal {
  private final Category category;
  private final String name;
  private final List<String> ingredients;

  Meal(Category category, String name, List<String> ingredients) {
    this.category = category;
    this.name = name;
    this.ingredients = ingredients;
  }

  Category getCategory() { return category; }
  String getName() { return name; }
  List<String> getIngredients() { return ingredients; }

  /** Name and ingredients, one per line. The category is printed by showMeals. */
  @Override
  public String toString() {
    return "Name: " + name + "\n"
        + "Ingredients:\n"
        + String.join("\n", ingredients);
  }
}
