# Meal Planner (Java)

A console app for storing meals, planning a week of breakfasts, lunches and dinners, and exporting the plan to a text file. Data is kept in PostgreSQL, so it survives restarts.

Built as the [Meal Planner](https://hyperskill.org/projects/318) project on Hyperskill.

## Commands

| Command     | What it does                                                                        |
|-------------|-------------------------------------------------------------------------------------|
| `add`       | Adds a meal: category, name and comma-separated ingredients                          |
| `show`      | Lists the meals in a category with their ingredients                                 |
| `plan`      | Picks a breakfast, lunch and dinner for each day, replacing the previous plan        |
| `list plan` | Prints the saved plan                                                               |
| `save`      | Writes the saved plan to a file you name                                            |
| `exit`      | Quits                                                                               |

Names and ingredients may contain only English letters and spaces. `plan` needs at least one meal in every category.

## Example

```text
What would you like to do (add, show, plan, list plan, save, exit)?
> add
Which meal do you want to add (breakfast, lunch, dinner)?
> breakfast
Input the meal's name:
> oatmeal
Input the ingredients:
> oats, milk, banana
The meal has been added!
What would you like to do (add, show, plan, list plan, save, exit)?
> show
Which category do you want to print (breakfast, lunch, dinner)?
> breakfast
Category: breakfast

Name: oatmeal
Ingredients:
oats
milk
banana
```

(`> ` marks user input.)

## Setup

You need a JDK (17 or newer) and a PostgreSQL server on `localhost:5432`.

1. Clone the repository:

   ```bash
   git clone https://github.com/suite-mang/Meal-Planner-Java-.git
   cd Meal-Planner-Java-
   ```

2. Create the database:

   ```sql
   CREATE DATABASE meals_db;
   ```

3. Check the connection settings (`DB_URL`, `USER`, `PASS`) at the top of [`Main.java`](Meal%20Planner%20(Java)/task/src/mealplanner/Main.java). The defaults are user `postgres`, password `1111`, for local development only.

4. Open the folder in IntelliJ IDEA as a Gradle project and run `mealplanner.Main`.

The app creates its tables on first start.

To compile from the command line (use `gradlew.bat` on Windows):

```bash
./gradlew :Meal_Planner__Java_-task:classes
```

**Warning:** the Hyperskill tests use the same `meals_db` database and drop all three tables, so running them deletes your saved meals and plan.

## Code

The source is in `Meal Planner (Java)/task/src/mealplanner`:

| File            | Role                                                |
|-----------------|-----------------------------------------------------|
| `Main.java`     | Menu, prompts and input validation                  |
| `MealDao.java`  | All SQL: creates the tables, reads and writes data  |
| `Meal.java`     | A meal with its category and ingredients            |
| `DayPlan.java`  | The meals chosen for one day                        |
| `Category.java` | The meal categories                                 |

Database tables:

- `meals`: `meal_id`, `category`, `meal`
- `ingredients`: `ingredient_id`, `ingredient`, `meal_id`
- `plan`: `day`, `meal_category`, `meal_option`, `meal_id`

## Not implemented yet

- Generating a shopping list with ingredient counts from the weekly plan. `save` currently exports the plan itself.
