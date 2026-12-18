package gq.kirmanak.mealient.data.recipes.impl

import androidx.paging.InvalidatingPagingSourceFactory
import gq.kirmanak.mealient.database.recipe.RecipeStorage
import gq.kirmanak.mealient.logging.Logger
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RecipePagingSourceFactoryImpl @Inject constructor(
    private val recipeStorage: RecipeStorage,
    private val logger: Logger,
) : RecipePagingSourceFactory {

    private val query = AtomicReference<String>(null)

    private val slugFilter = AtomicReference<List<String>>(null)

    private val delegate = InvalidatingPagingSourceFactory {
        val currentQuery = query.get()
        val currentSlugs = slugFilter.get()
        logger.d { "Creating paging source, query is $currentQuery, slug filter ${currentSlugs?.size}" }
        recipeStorage.queryRecipes(currentQuery, currentSlugs)
    }

    override fun invoke() = delegate.invoke()

    override fun setQuery(newQuery: String?) {
        logger.v { "setQuery() called with: newQuery = $newQuery" }
        query.set(newQuery)
        invalidate()
    }

    override fun setSlugFilter(slugs: List<String>?) {
        logger.v { "setSlugFilter() called with: slugs = ${slugs?.size}" }
        slugFilter.set(slugs)
        invalidate()
    }

    override fun invalidate() = delegate.invalidate()
}