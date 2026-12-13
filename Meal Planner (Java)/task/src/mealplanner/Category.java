package mealplanner;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * The meal categories. This is the only place they are listed: menus, prompts,
 * plans and the database all follow this order. To add one, e.g. SNACK, add it here.
 */
public enum Category {
  BREAKFAST, LUNCH, DINNER;

  /** Lowercase, as the user types it and the database stores it: "breakfast". */
  public String key() {
    return name().toLowerCase();
  }

  /** Capitalized, as printed in a plan: "Breakfast". */
  public String label() {
    return name().charAt(0) + name().substring(1).toLowerCase();
  }

  /** The category with this key, or null if there is none ("snack" -> null). */
  public static Category fromKey(String key) {
    for (Category category : values()) {
      if (category.key().equals(key)) {
        return category;
      }
    }
    return null;
  }

  /** "breakfast, lunch, dinner", for prompts and error messages. */
  public static String allKeys() {
    return Arrays.stream(values()).map(Category::key).collect(Collectors.joining(", "));
  }
}
