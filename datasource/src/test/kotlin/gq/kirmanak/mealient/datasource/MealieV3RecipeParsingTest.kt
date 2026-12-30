package gq.kirmanak.mealient.datasource

import com.google.common.truth.Truth.assertThat
import gq.kirmanak.mealient.datasource.models.GetRecipeResponse
import kotlinx.serialization.json.Json
import org.junit.Test

class MealieV3RecipeParsingTest {

    private val json = Json {
        coerceInputValues = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    // Shape of GET /api/recipes/{slug} on Mealie v3: no isFood/disableAmount, step id may be null
    private val v3Recipe = """
        {
          "id": "8a5d1c9e-0000-4000-8000-000000000001",
          "name": "Test",
          "recipeYield": "4 Portionen",
          "settings": {"public": false, "showNutrition": false, "showAssets": false,
                       "landscapeView": false, "disableComments": false, "locked": false},
          "recipeIngredient": [
            {"quantity": 200.0, "unit": {"id": "u1", "name": "g"}, "food": {"id": "f1", "name": "Spaghetti"},
             "referencedRecipe": null, "note": "", "display": "200 g Spaghetti", "title": null,
             "originalText": null, "substitutions": [], "referenceId": "r1"},
            {"quantity": 0, "unit": null, "food": null, "note": "Salz", "display": "Salz",
             "title": null, "referenceId": "r2"}
          ],
          "recipeInstructions": [
            {"id": null, "title": "", "summary": "Nudeln", "text": "Kochen",
             "ingredientReferences": [{"referenceId": "r1"}], "noteReferences": [], "durationSeconds": null}
          ]
        }
    """.trimIndent()

    @Test
    fun `when parsing Mealie v3 recipe expect success`() {
        val recipe = json.decodeFromString<GetRecipeResponse>(v3Recipe)
        assertThat(recipe.ingredients).hasSize(2)
        assertThat(recipe.ingredients[0].display).isEqualTo("200 g Spaghetti")
        assertThat(recipe.ingredients[0].isFood).isFalse()
        assertThat(recipe.ingredients[0].disableAmount).isFalse()
        assertThat(recipe.settings?.disableAmount).isFalse()
        assertThat(recipe.instructions.single().id).isEmpty()
        assertThat(recipe.instructions.single().summary).isEqualTo("Nudeln")
        assertThat(recipe.instructions.single().text).isEqualTo("Kochen")
    }
}
