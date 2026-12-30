package gq.kirmanak.mealient.datasource.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GetRecipeResponse(
    @SerialName("id") val remoteId: String,
    @SerialName("name") val name: String,
    @SerialName("recipeYield") val recipeYield: String = "",
    @SerialName("recipeIngredient") val ingredients: List<GetRecipeIngredientResponse> = emptyList(),
    @SerialName("recipeInstructions") val instructions: List<GetRecipeInstructionResponse> = emptyList(),
    @SerialName("settings") val settings: GetRecipeSettingsResponse? = null,
)

@Serializable
data class GetRecipeSettingsResponse(
    // Removed in Mealie v3
    @SerialName("disableAmount") val disableAmount: Boolean = false,
)

@Serializable
data class GetRecipeIngredientResponse(
    @SerialName("note") val note: String = "",
    @SerialName("unit") val unit: GetUnitResponse? = null,
    @SerialName("food") val food: GetFoodResponse? = null,
    @SerialName("quantity") val quantity: Double? = null,
    @SerialName("display") val display: String = "",
    @SerialName("referenceId") val referenceId: String,
    @SerialName("title") val title: String? = null,
    // Removed in Mealie v3, default so that recipes still load
    @SerialName("isFood") val isFood: Boolean = false,
    @SerialName("disableAmount") val disableAmount: Boolean = false,
)

@Serializable
data class GetRecipeInstructionResponse(
    @SerialName("id") val id: String = "", // nullable since Mealie v3
    @SerialName("title") val title: String = "",
    // Step heading which replaces "Step N" in the Mealie web UI, may hold the only text of the step
    @SerialName("summary") val summary: String = "",
    @SerialName("text") val text: String,
    @SerialName("ingredientReferences") val ingredientReferences: List<GetRecipeInstructionIngredientReference> = emptyList(),
)

@Serializable
data class GetRecipeInstructionIngredientReference(
    @SerialName("referenceId") val referenceId: String,
)