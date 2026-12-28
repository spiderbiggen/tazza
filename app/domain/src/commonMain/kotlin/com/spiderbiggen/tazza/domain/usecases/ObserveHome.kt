package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BeanWithRoaster
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.Gear
import com.spiderbiggen.tazza.domain.models.GrindReference
import com.spiderbiggen.tazza.domain.models.Home
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.RecentBrew
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * The [Home] of the logged-in user. It is complete once everything of the user is there; what
 * refers to a part of the catalog that is not there is left out.
 */
fun interface ObserveHome {
    operator fun invoke(): Flow<Stored<Home>>

    companion object {
        /** What to refresh for it. */
        val parts =
            ObserveBags.parts + ObserveGear.parts + setOf(DataPart.Methods, DataPart.Recipes)
    }
}

/** The [ObserveHome] that reads from the repositories. */
class ObserveHomeInRepositories(
    private val brewing: Brewing,
    private val grinders: GrinderRepository,
    private val observeBeans: ObserveBeans,
    private val observeGear: ObserveGear,
) : ObserveHome {
    override fun invoke(): Flow<Stored<Home>> {
        val rows =
            combine(
                brewing.bags.bags(),
                brewing.brews.brews(),
                brewing.recipes.recipes(),
                grinders.references(),
                ::OwnRows,
            )
        return combine(
            rows,
            brewing.methods.methods(),
            observeBeans(),
            observeGear(),
        ) { own, methods, beans, gear ->
            Stored(
                own.toHome(methods.value, beans.value, gear.value),
                isComplete = own.areComplete && methods.isComplete && gear.isComplete,
            )
        }
    }

    private class OwnRows(
        private val bags: Stored<List<Bag>>,
        private val brews: Stored<List<Brew>>,
        private val recipes: Stored<List<Recipe>>,
        private val references: Stored<Map<UserGrinderId, List<GrindReference>>>,
    ) {
        val areComplete =
            bags.isComplete && brews.isComplete && recipes.isComplete && references.isComplete

        fun toHome(methods: List<Method>, beans: List<BeanWithRoaster>, gear: Gear): Home {
            val beansById = beans.associateBy { it.bean.id }
            val methodNames = methods.associate { it.id to it.name }
            return Home(
                bags =
                    overviews(bags.value, brews.value, beansById).filterNot { it.bag.isFinished },
                methods = methods,
                gear = gear,
                recent =
                    brews.value.take(RECENT).mapNotNull { brew ->
                        beansById[brew.beanId]?.let {
                            RecentBrew(brew, it.bean.name, methodNames[brew.methodId])
                        }
                    },
                brews = brews.value,
                recipes = recipes.value,
                references = references.value,
            )
        }
    }

    private companion object {
        const val RECENT = 3
    }
}
