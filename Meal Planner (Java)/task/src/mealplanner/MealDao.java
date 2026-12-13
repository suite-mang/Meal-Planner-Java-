package mealplanner;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Reads and writes meals and the weekly plan in the PostgreSQL database meals_db. */
public class MealDao {

  // ---------- Tables ("if not exists", so saved data survives a restart) ----------

  private static final String CREATE_MEALS = """
      create table if not exists meals (
        category varchar(1024) NOT NULL,
        meal     varchar(1024) NOT NULL,
        meal_id  integer       NOT NULL)
      """;
  private static final String CREATE_INGREDIENTS = """
      create table if not exists ingredients (
        ingredient    varchar(1024) NOT NULL,
        ingredient_id integer       NOT NULL,
        meal_id       integer       NOT NULL)
      """;
  private static final String CREATE_PLAN = """
      create table if not exists plan (
        day           varchar(16)   NOT NULL,
        meal_category varchar(1024) NOT NULL,
        meal_option   varchar(1024) NOT NULL,
        meal_id       integer       NOT NULL)
      """;

  // ---------- Queries ----------

  private static final String FIND_ALL_MEALS =
      "select meal_id, category, meal from meals order by meal_id";
  private static final String FIND_MEALS_BY_CATEGORY =
      "select meal_id, category, meal from meals where category = ? order by meal_id";
  private static final String FIND_MEAL_NAMES =
      "select meal from meals where category = ? order by meal";
  private static final String FIND_INGREDIENTS =
      "select ingredient from ingredients where meal_id = ? order by ingredient_id";
  private static final String INSERT_MEAL =
      "insert into meals (category, meal, meal_id) values (?, ?, ?)";
  private static final String INSERT_INGREDIENT =
      "insert into ingredients (ingredient, ingredient_id, meal_id) values (?, ?, ?)";

  private static final String DELETE_PLAN = "delete from plan";
  // The select copies the chosen meal's meal_id from the meals table.
  private static final String INSERT_PLAN_ROW = """
      insert into plan (day, meal_category, meal_option, meal_id)
      select ?, category, meal, meal_id from meals
      where category = ? and meal = ?
      limit 1
      """;
  private static final String FIND_PLAN = "select day, meal_category, meal_option from plan";

  private final Connection connection;

  public MealDao(Connection connection) throws SQLException {
    this.connection = connection;
    try (Statement st = connection.createStatement()) {
      st.executeUpdate(CREATE_MEALS);
      st.executeUpdate(CREATE_INGREDIENTS);
      st.executeUpdate(CREATE_PLAN);
    }
  }

  // ---------- Meals ----------

  /** Every meal with its ingredients, in the order they were added. */
  public List<Meal> findAll() throws SQLException {
    try (PreparedStatement ps = connection.prepareStatement(FIND_ALL_MEALS)) {
      return readMeals(ps);
    }
  }

  /** The meals of one category with their ingredients, in the order they were added. */
  public List<Meal> findByCategory(Category category) throws SQLException {
    try (PreparedStatement ps = connection.prepareStatement(FIND_MEALS_BY_CATEGORY)) {
      ps.setString(1, category.key());
      return readMeals(ps);
    }
  }

  /** Just the names of one category's meals, in alphabetical order. */
  public List<String> findMealNames(Category category) throws SQLException {
    List<String> names = new ArrayList<>();
    try (PreparedStatement ps = connection.prepareStatement(FIND_MEAL_NAMES)) {
      ps.setString(1, category.key());
      try (ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
          names.add(rs.getString("meal"));
        }
      }
    }
    return names;
  }

  /** Saves a meal and its ingredients; both tables share the same meal_id. */
  public void save(Meal meal) throws SQLException {
    int mealId = nextId("meals", "meal_id");
    int ingredientId = nextId("ingredients", "ingredient_id");

    try (PreparedStatement ps = connection.prepareStatement(INSERT_MEAL)) {
      ps.setString(1, meal.getCategory().key());
      ps.setString(2, meal.getName());
      ps.setInt(3, mealId);
      ps.executeUpdate();
    }

    try (PreparedStatement ps = connection.prepareStatement(INSERT_INGREDIENT)) {
      for (String ingredient : meal.getIngredients()) {
        ps.setString(1, ingredient);
        ps.setInt(2, ingredientId++);
        ps.setInt(3, mealId);
        ps.executeUpdate();
      }
    }
  }

  // ---------- Plan ----------

  /** Replaces the stored plan: deletes the old rows, then saves one row per day and meal. */
  public void savePlan(List<DayPlan> plan) throws SQLException {
    try (Statement st = connection.createStatement()) {
      st.executeUpdate(DELETE_PLAN);
    }

    try (PreparedStatement ps = connection.prepareStatement(INSERT_PLAN_ROW)) {
      for (DayPlan day : plan) {
        for (Map.Entry<Category, String> meal : day.getMeals().entrySet()) {
          ps.setString(1, day.getDayName());
          ps.setString(2, meal.getKey().key());
          ps.setString(3, meal.getValue());
          ps.executeUpdate();
        }
      }
    }
  }

  /** The stored plan, Monday to Sunday; days with no rows are left out. Empty if there is no plan. */
  public List<DayPlan> findPlan() throws SQLException {
    // EnumMap keeps the days in week order, whatever order the rows come back in
    Map<DayOfWeek, DayPlan> days = new EnumMap<>(DayOfWeek.class);

    try (Statement st = connection.createStatement();
         ResultSet rs = st.executeQuery(FIND_PLAN)) {
      while (rs.next()) {
        DayOfWeek day = DayOfWeek.valueOf(rs.getString("day").toUpperCase()); // "Monday" -> MONDAY
        Category category = Category.fromKey(rs.getString("meal_category"));
        if (category != null) {
          days.computeIfAbsent(day, DayPlan::new).setMeal(category, rs.getString("meal_option"));
        }
      }
    }
    return new ArrayList<>(days.values());
  }

  // ---------- Helpers ----------

  /** Runs a meal query (parameters already set) and loads each meal's ingredients. */
  private List<Meal> readMeals(PreparedStatement mealQuery) throws SQLException {
    List<Meal> result = new ArrayList<>();
    // Nested result sets need separate statements
    try (ResultSet meals = mealQuery.executeQuery();
         PreparedStatement ingredientQuery = connection.prepareStatement(FIND_INGREDIENTS)) {
      while (meals.next()) {
        int mealId = meals.getInt("meal_id");
        Category category = Category.fromKey(meals.getString("category"));
        result.add(new Meal(category, meals.getString("meal"), readIngredients(ingredientQuery, mealId)));
      }
    }
    return result;
  }

  private List<String> readIngredients(PreparedStatement ingredientQuery, int mealId) throws SQLException {
    List<String> ingredients = new ArrayList<>();
    ingredientQuery.setInt(1, mealId);
    try (ResultSet rs = ingredientQuery.executeQuery()) {
      while (rs.next()) {
        ingredients.add(rs.getString("ingredient"));
      }
    }
    return ingredients;
  }

  /** Highest id in the table + 1 (or 1 if the table is empty). */
  private int nextId(String table, String column) throws SQLException {
    try (Statement st = connection.createStatement();
         ResultSet rs = st.executeQuery("select coalesce(max(" + column + "), 0) + 1 from " + table)) {
      rs.next();
      return rs.getInt(1);
    }
  }
}
