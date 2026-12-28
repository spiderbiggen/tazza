package com.spiderbiggen.tazza.domain.usecases

import arrow.core.Either
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.models.FlavorTagId
import com.spiderbiggen.tazza.domain.models.GrindReference
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.models.UserBrewer
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.domain.repositories.MethodRepository
import com.spiderbiggen.tazza.domain.repositories.RecipeRepository
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import kotlin.reflect.KProperty
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

internal fun bean(id: String, roaster: String? = null, tags: List<String> = emptyList()) =
    Bean(
        id = BeanId(id),
        roasterId = roaster?.let(::RoasterId),
        name = "Bean $id",
        originCountry = null,
        process = null,
        variety = null,
        roastLevel = null,
        flavorNotes = emptyList(),
        flavorTags = tags.map(::FlavorTagId),
        isBlend = false,
        barcode = null,
    )

internal fun roaster(id: String, name: String) = Roaster(RoasterId(id), name, null, null)

/** What a repository has, which is complete at first. */
internal fun <T> stored(value: T) = MutableStateFlow(Stored(value, isComplete = true))

/** Lets a test read and set a value as a property. Setting it makes it complete. */
internal operator fun <T> MutableStateFlow<Stored<T>>.getValue(test: Any?, name: KProperty<*>): T =
    value.value

internal operator fun <T> MutableStateFlow<Stored<T>>.setValue(
    test: Any?,
    name: KProperty<*>,
    value: T,
) {
    this.value = Stored(value, isComplete = true)
}

/** Takes back that this was loaded, so there may be more than what is in it. */
internal fun <T> MutableStateFlow<Stored<T>>.forget() = update { it.copy(isComplete = false) }

/** The repositories, and the use cases that read from them. */
internal class FakeData {
    val beans = FakeBeans()
    val roasters = FakeRoasters()
    val flavorTags = FakeFlavorTags()
    val bags = FakeBags()
    val brews = FakeBrews()
    val methods = FakeMethods()
    val recipes = FakeRecipes()
    val grinders = FakeGrinders()
    val brewers = FakeBrewers()

    private val brewing = Brewing(bags, brews, methods, recipes)
    val observeBeans = ObserveBeansInRepositories(beans, roasters)
    val observeGear = ObserveGearInRepositories(grinders, brewers)
    val observeBags = ObserveBagsInRepositories(bags, brews, observeBeans)
    val observeHome = ObserveHomeInRepositories(brewing, grinders, observeBeans, observeGear)
    val observeBook = ObserveRecipeBookInRepositories(brewing, beans, brewers, observeGear)
    val observeCatalog =
        ObserveCatalogInRepositories(beans, roasters, grinders, brewers, flavorTags)
    val observeBeanDetail = ObserveBeanDetailInRepositories(beans, roasters, flavorTags)
    val observeBeanBrews = ObserveBeanBrewsInRepositories(brews, methods, grinders)
    val observeBrewStart = ObserveBrewStartInRepositories(brewing, beans, observeGear)
    val observeBagDetail =
        ObserveBagDetailInRepositories(bags, observeBeanDetail, observeBeanBrews, observeHome)
}

internal class FakeBeans : BeanRepository {
    val rows = stored(emptyList<Bean>())
    var saveResult: Either<DomainError, Unit> = Unit.right()
    val saved = mutableListOf<Bean>()

    override fun beans() = rows

    override suspend fun saveBean(bean: Bean) = saveResult.also { saved += bean }

    override suspend fun deleteBean(id: BeanId) = Unit.right()
}

internal class FakeRoasters : RoasterRepository {
    val rows = stored(emptyList<Roaster>())
    var saveResult: Either<DomainError, Unit> = Unit.right()
    val saved = mutableListOf<Roaster>()

    override fun roasters() = rows

    override suspend fun saveRoaster(roaster: Roaster) = saveResult.also { saved += roaster }

    override suspend fun deleteRoaster(id: RoasterId) = Unit.right()
}

internal class FakeFlavorTags : FlavorTagRepository {
    val rows = stored(emptyList<FlavorTag>())

    override fun flavorTags() = rows
}

internal class FakeBags : BagRepository {
    val rows = stored(emptyList<Bag>())

    override fun bags(beanId: BeanId?) = rows.map { stored ->
        stored.map { all -> all.filter { beanId == null || it.beanId == beanId } }
    }

    override suspend fun saveBag(bag: Bag) = Unit.right()

    override suspend fun deleteBag(id: BagId) = Unit.right()
}

internal class FakeBrews : BrewRepository {
    val rows = stored(emptyList<Brew>())

    override fun brews(beanId: BeanId?) = rows.map { stored ->
        stored.map { all -> all.filter { beanId == null || it.beanId == beanId } }
    }

    override suspend fun saveBrew(brew: Brew) = Unit.right()

    override suspend fun deleteBrew(id: BrewId) = Unit.right()
}

internal class FakeMethods : MethodRepository {
    val builtIn = stored(emptyList<Method>())
    val own = stored(emptyList<Method>())

    override fun methods() =
        combine(builtIn, own) { builtIn, own ->
            Stored(builtIn.value + own.value, builtIn.isComplete && own.isComplete)
        }

    override fun ownMethods() = own

    override suspend fun saveMethod(method: Method) = Unit.right()

    override suspend fun deleteMethod(id: MethodId) = Unit.right()
}

internal class FakeRecipes : RecipeRepository {
    val rows = stored(emptyList<Recipe>())

    override fun recipes() = rows

    override suspend fun saveRecipe(recipe: Recipe) = Unit.right()

    override suspend fun deleteRecipe(id: RecipeId) = Unit.right()
}

internal class FakeGrinders : GrinderRepository {
    val models = stored(emptyList<GrinderModel>())
    val own = stored(emptyList<UserGrinder>())
    val references = stored(emptyMap<UserGrinderId, List<GrindReference>>())

    override fun models() = models

    override fun ownGrinders() = own

    override fun references() = references

    override suspend fun saveGrinder(grinder: UserGrinder) = Unit.right()

    override suspend fun deleteGrinder(id: UserGrinderId) = Unit.right()

    override suspend fun saveReferences(id: UserGrinderId, references: List<GrindReference>) =
        Unit.right()
}

internal class FakeBrewers : BrewerRepository {
    val models = stored(emptyList<BrewerModel>())
    val own = stored(emptyList<UserBrewer>())

    override fun models() = models

    override fun ownBrewers() = own

    override suspend fun saveBrewer(brewer: UserBrewer) = Unit.right()

    override suspend fun deleteBrewer(id: UserBrewerId) = Unit.right()
}
