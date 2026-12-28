package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.Bags
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.domain.models.RecipeBook
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** The [RecipeBook] of the logged-in user, which is complete once all that is theirs is there. */
fun interface ObserveRecipeBook {
    operator fun invoke(): Flow<Stored<RecipeBook>>

    companion object {
        /** What to refresh for it. */
        val parts =
            ObserveGear.parts +
                setOf(DataPart.Recipes, DataPart.Methods, DataPart.Bags, DataPart.Beans)
    }
}

/** The [ObserveRecipeBook] that reads from the repositories. */
class ObserveRecipeBookInRepositories(
    private val brewing: Brewing,
    private val beans: BeanRepository,
    private val brewers: BrewerRepository,
    private val observeGear: ObserveGear,
) : ObserveRecipeBook {
    override fun invoke(): Flow<Stored<RecipeBook>> {
        val rows =
            combine(
                brewing.recipes.recipes(),
                brewing.methods.methods(),
                brewing.methods.ownMethods(),
                brewing.bags.bags(),
                ::OwnRows,
            )
        return combine(rows, beans.beans(), observeGear(), brewers.models()) {
            own,
            beans,
            gear,
            models ->
            Stored(
                RecipeBook(
                    recipes = own.recipes.value,
                    methods = own.methods.value,
                    ownMethods = own.ownMethods.value.map { it.id }.toSet(),
                    beans = beans.value,
                    openBeans =
                        own.bags.value.filterNot { it.isFinished }.map { it.beanId }.toSet(),
                    gear = gear.value,
                    brewers = models.value,
                ),
                isComplete = own.areComplete && gear.isComplete,
            )
        }
    }

    private class OwnRows(
        val recipes: Stored<List<Recipe>>,
        val methods: Stored<List<Method>>,
        val ownMethods: Stored<List<Method>>,
        val bags: Stored<List<Bag>>,
    ) {
        val areComplete =
            recipes.isComplete && methods.isComplete && ownMethods.isComplete && bags.isComplete
    }
}
