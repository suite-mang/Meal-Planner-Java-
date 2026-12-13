package mealplanner;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;


public class Main {
  private static final String DB_URL = "jdbc:postgresql:meals_db";
  private static final String USER = "postgres";
  private static final String PASS = "1111";

  // ---------- Messages ----------

  private static final String MENU = "What would you like to do (add, show, plan, list plan, save, exit)?";
  private static final String CATEGORY_LIST = Category.allKeys(); // "breakfast, lunch, dinner"
  private static final String WRONG_CATEGORY = "Wrong meal category! Choose from: " + CATEGORY_LIST + ".";
  private static final String WRONG_FORMAT = "Wrong format. Use letters only!";
  private static final String NO_MEALS = "No meals found.";
  private static final String NO_SUCH_MEAL = "This meal doesn’t exist. Choose a meal from the list above.";
  private static final String NO_PLAN = "Unable to save. Plan your meals first.";

  private final Scanner sc = new Scanner(System.in);
  private final MealDao dao;

  Main(MealDao dao) {
    this.dao = dao;
  }

  public static void main(String[] args) throws SQLException {
    try (Connection connection = DriverManager.getConnection(DB_URL, USER, PASS)) {
      connection.setAutoCommit(true);
      new Main(new MealDao(connection)).run();
    }
  }

  // ---------- Menu ----------

  private void run() throws SQLException {
    while (true) {
      System.out.println(MENU);
      switch (readLine()) {
        case "add" -> addMeal();
        case "show" -> showMeals();
        case "plan" -> makePlan();
        case "list plan" -> listPlan();
        case "save" -> saveplan();
        case "exit" -> {
          System.out.println("Bye!");
          return;
        }
        default -> { } // unknown command: ask again
      }
    }
  }

  // ---------- add / show ----------

  private void addMeal() throws SQLException {
    System.out.println("Which meal do you want to add (" + CATEGORY_LIST + ")?");
    Category category = readCategory();

    System.out.println("Input the meal's name:");
    String name = readMealName();

    System.out.println("Input the ingredients:");
    List<String> ingredients = readIngredients();

    dao.save(new Meal(category, name, ingredients));
    System.out.println("The meal has been added!");
  }

  private void showMeals() throws SQLException {
    System.out.println("Which category do you want to print (" + CATEGORY_LIST + ")?");
    Category category = readCategory();

    List<Meal> meals = dao.findByCategory(category);
    if (meals.isEmpty()) {
      System.out.println(NO_MEALS);
      return;
    }

    System.out.println("Category: " + category.key()); // printed once, above all its meals
    for (Meal meal : meals) {
      System.out.println();
      System.out.println(meal);
    }
    System.out.println();
  }

  // ---------- plan / list plan ----------

  /** Asks for every day's meals, then saves the plan (replacing the old one) and prints it. */
  private void makePlan() throws SQLException {
    Map<Category, List<String>> options = loadMealOptions();
    if (options.values().stream().anyMatch(List::isEmpty)) {
      System.out.println(NO_MEALS); // a plan needs at least one meal in every category
      return;
    }

    List<DayPlan> plan = new ArrayList<>();
    for (DayOfWeek day : DayOfWeek.values()) { // Monday to Sunday
      plan.add(planDay(day, options));
    }

    dao.savePlan(plan);
    printPlan(plan);
  }

  /** The meal names the user can pick from, per category, in alphabetical order. */
  private Map<Category, List<String>> loadMealOptions() throws SQLException {
    Map<Category, List<String>> options = new EnumMap<>(Category.class);
    for (Category category : Category.values()) {
      options.put(category, dao.findMealNames(category));
    }
    return options;
  }

  /** Asks for one meal per category for this day. */
  private DayPlan planDay(DayOfWeek day, Map<Category, List<String>> options) {
    DayPlan dayPlan = new DayPlan(day);
    System.out.println(dayPlan.getDayName());

    options.forEach((category, names) ->
        dayPlan.setMeal(category, chooseMeal(names, category, dayPlan.getDayName())));

    System.out.printf("Yeah! We planned the meals for %s.%n", dayPlan.getDayName());
    System.out.println();
    return dayPlan;
  }

  private void saveplan() throws SQLException {
    List<DayPlan> plan = dao.findPlan();
    if (plan.isEmpty()) {
      System.out.println(NO_PLAN);
      return;
    }
    System.out.println("Input a filename:");
    String fileName = readLine();
    try (PrintWriter writer = new PrintWriter(new FileWriter(fileName))) {
      for (DayPlan item : plan) {
        writer.println(item);
      }
    } catch (IOException e) {
      System.out.println("Could not write the file: " + e.getMessage());
    }

  }

  /** Prints the options and asks until the user types one of them. */
  private String chooseMeal(List<String> names, Category category, String dayName) {
    names.forEach(System.out::println);
    System.out.printf("Choose the %s for %s from the list above:%n", category.key(), dayName);

    String choice = readLine();
    while (!names.contains(choice)) {
      System.out.println(NO_SUCH_MEAL);
      choice = readLine();
    }
    return choice;
  }

  private void listPlan() throws SQLException {
    List<DayPlan> plan = dao.findPlan();
    if (plan.isEmpty()) {
      System.out.println(NO_PLAN);
      return;
    }
    printPlan(plan);
  }

  private void printPlan(List<DayPlan> plan) {
    for (DayPlan day : plan) {
      System.out.println(day);
      System.out.println();
    }
  }

  // ---------- Input: each method asks again until the input is valid ----------

  private String readLine() {
    return sc.nextLine().trim();
  }

  private Category readCategory() {
    Category category = Category.fromKey(readLine());
    while (category == null) {
      System.out.println(WRONG_CATEGORY);
      category = Category.fromKey(readLine());
    }
    return category;
  }

  private String readMealName() {
    String name = readLine();
    while (!isLettersOnly(name)) {
      System.out.println(WRONG_FORMAT);
      name = readLine();
    }
    return name;
  }

  private List<String> readIngredients() {
    List<String> ingredients = parseIngredients(readLine());
    while (ingredients == null) {
      System.out.println(WRONG_FORMAT);
      ingredients = parseIngredients(readLine());
    }
    return ingredients;
  }

  /** Returns the trimmed ingredients, or null if any of them is invalid. */
  private static List<String> parseIngredients(String line) {
    List<String> result = new ArrayList<>();
    // limit -1 keeps trailing empty parts, so "salmon, rice," is rejected
    for (String part : line.split(",", -1)) {
      String ingredient = part.trim();
      if (!isLettersOnly(ingredient)) {
        return null;
      }
      result.add(ingredient);
    }
    return result;
  }

  /** Letters and spaces only, not blank ("peanut butter" is valid). */
  private static boolean isLettersOnly(String s) {
    return !s.isBlank() && s.matches("[a-zA-Z ]+");
  }
}
