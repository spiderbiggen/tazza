package com.spiderbiggen.tazza.presentation

import arrow.core.Either
import arrow.core.flatMap
import arrow.core.left
import arrow.core.right
import coil3.ComponentRegistry
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanFilter
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.models.GrindReference
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.ImageId
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.Origin
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.models.ShopImport
import com.spiderbiggen.tazza.domain.models.ShopImportId
import com.spiderbiggen.tazza.domain.models.User
import com.spiderbiggen.tazza.domain.models.UserBrewer
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.models.UserId
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import com.spiderbiggen.tazza.domain.repositories.CatalogChanges
import com.spiderbiggen.tazza.domain.repositories.ExportKind
import com.spiderbiggen.tazza.domain.repositories.ExportRepository
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.domain.repositories.ImageRepository
import com.spiderbiggen.tazza.domain.repositories.MethodRepository
import com.spiderbiggen.tazza.domain.repositories.ModelRepository
import com.spiderbiggen.tazza.domain.repositories.NoOfflineEdits
import com.spiderbiggen.tazza.domain.repositories.OfflineEditsRepository
import com.spiderbiggen.tazza.domain.repositories.OriginRepository
import com.spiderbiggen.tazza.domain.repositories.RecipeRepository
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import com.spiderbiggen.tazza.domain.repositories.ShopImportRepository
import com.spiderbiggen.tazza.presentation.preview.aliasedModel
import com.spiderbiggen.tazza.presentation.preview.bambinoPlus
import com.spiderbiggen.tazza.presentation.preview.espressoMethod
import com.spiderbiggen.tazza.presentation.preview.nameOnlyBean
import com.spiderbiggen.tazza.presentation.preview.pourOverMethod
import com.spiderbiggen.tazza.presentation.preview.sampleOrigins
import com.spiderbiggen.tazza.presentation.preview.sampleShop
import kotlin.time.Duration
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.koin.dsl.module

/** Holds [beans] and what is saved, and counts how often the whole list is loaded. */
internal class FakeBeanRepository(
    beans: List<Bean> = listOf(nameOnlyBean),
    private val changes: CatalogChanges = CatalogChanges(),
) : BeanRepository {
    val beans = beans.toMutableList()
    var saveResult: Either<DomainError, Unit> = Unit.right()

    /** Every attempt to save, also the failed ones. */
    val attempts = mutableListOf<Bean>()
    var listLoads = 0
        private set

    override suspend fun getBeans(filter: BeanFilter): Either<DomainError, List<Bean>> {
        listLoads++
        return beans.toList().right()
    }

    override suspend fun getBean(id: BeanId): Either<DomainError, Bean> =
        beans.find { it.id == id }?.right() ?: DomainError.NotFound.left()

    override suspend fun deleteBean(id: BeanId) = saveResult.onRight {
        beans.removeAll { it.id == id }
        changes.announce()
    }

    /** How long the server takes, for a test of what is shown until then. */
    var latency = Duration.ZERO

    override suspend fun saveBean(bean: Bean) = saveResult.also {
        delay(latency)
        attempts += bean
        if (it.isRight()) {
            // As the server does: the user who is logged in added it, and that never changes.
            val creator = beans.find { old -> old.id == bean.id }?.createdBy ?: UserId("me")
            beans.removeAll { old -> old.id == bean.id }
            beans += bean.copy(createdBy = creator)
            changes.announce()
        }
    }
}

/** Holds [roasters], and records every attempt to save one in [attempts]. */
internal class FakeRoasterRepository(
    var roasters: Either<DomainError, List<Roaster>> = emptyList<Roaster>().right(),
    private val changes: CatalogChanges = CatalogChanges(),
) : RoasterRepository {
    var saveResult: Either<DomainError, Unit> = Unit.right()
    val attempts = mutableListOf<Roaster>()

    /** How long the server takes, for a test of what is shown until then. */
    var latency = Duration.ZERO

    override suspend fun getRoasters() = roasters.also { delay(latency) }

    override suspend fun getRoaster(id: RoasterId): Either<DomainError, Roaster> =
        roasters.flatMap { all ->
            all.find { it.id == id }?.right() ?: DomainError.NotFound.left()
        }

    override suspend fun saveRoaster(roaster: Roaster) = saveResult.also {
        attempts += roaster
        if (it.isRight()) {
            roasters = roasters.map { all -> all.filter { it.id != roaster.id } + roaster }
            changes.announce()
        }
    }

    override suspend fun deleteRoaster(id: RoasterId) = saveResult.onRight {
        roasters = roasters.map { all -> all.filter { it.id != id } }
        changes.announce()
    }
}

/** Stores photos under the ids "photo-1", "photo-2" and so on. */
internal class FakeImageRepository : ImageRepository {
    var uploadError: DomainError? = null
    var deleteResult: Either<DomainError, Unit> = Unit.right()
    /** How long the server takes, for a test of what is shown until then. */
    var latency = Duration.ZERO
    val uploads = mutableListOf<ByteArray>()
    val deleted = mutableListOf<String>()

    override suspend fun upload(file: ByteArray): Either<DomainError, ImageId> {
        delay(latency)
        uploads += file
        return uploadError?.left() ?: ImageId("photo-${uploads.size}").right()
    }

    override suspend fun delete(id: ImageId): Either<DomainError, Unit> {
        deleted += id.value
        return deleteResult
    }
}

internal class FakeShopImportRepository(
    var shop: Either<DomainError, ShopImport> = sampleShop.right(),
    private val beans: FakeBeanRepository? = null,
) : ShopImportRepository {
    var addResult: Either<DomainError, Unit> = Unit.right()
    val addresses = mutableListOf<String>()
    val attempts = mutableListOf<Pair<String, Set<BeanId>>>()

    override suspend fun readShop(address: String) = shop.also { addresses += address }

    override suspend fun addBeans(
        id: ShopImportId,
        roasterName: String,
        beans: Set<BeanId>,
    ): Either<DomainError, Unit> {
        attempts += roasterName to beans
        if (addResult.isRight()) {
            val chosen = shop.getOrNull()?.products.orEmpty().map { it.bean }
            chosen.filter { it.id in beans }.forEach { this.beans?.saveBean(it) }
        }
        return addResult
    }
}

internal class FakeOriginRepository(
    var origins: Either<DomainError, List<Origin>> = sampleOrigins.right()
) : OriginRepository {
    override suspend fun getOrigins() = origins
}

internal class FakeFlavorTagRepository(
    var tags: Either<DomainError, List<FlavorTag>> = emptyList<FlavorTag>().right()
) : FlavorTagRepository {
    override suspend fun getFlavorTags() = tags
}

/** Logs in with any credentials unless [loginResult] says otherwise, and records [attempts]. */
internal class FakeAuthRepository(var isLoggedIn: Boolean = true) : AuthRepository {
    private val mutableLogins = MutableSharedFlow<Unit>()
    override val logins = mutableLogins.asSharedFlow()
    var loginResult: Either<DomainError, Unit> = Unit.right()
    /** How long the server takes, for a test of what is shown until then. */
    var latency = Duration.ZERO
    val attempts = mutableListOf<Triple<String, String, String>>()

    var user = User(UserId("me"), "barista")

    override suspend fun isLoggedIn() = isLoggedIn

    override suspend fun getUser(): Either<DomainError, User> =
        if (isLoggedIn) user.right() else DomainError.Unauthorized.left()

    override suspend fun login(username: String, password: String, deviceName: String) =
        loginResult.also {
            attempts += Triple(username, password, deviceName)
            delay(latency)
            if (it.isRight()) {
                isLoggedIn = true
                mutableLogins.emit(Unit)
            }
        }

    var logoutResult: Either<DomainError, Unit> = Unit.right()

    /** Like a browser, where only the server can end the login. */
    var needsServerToLogOut = false

    override suspend fun logout() = logoutResult.also {
        if (it.isRight() || !needsServerToLogOut) isLoggedIn = false
    }
}

/** Gives the parts of [file], and then [result]. */
internal class FakeExportRepository(
    var file: List<String> = listOf("one,", "two"),
    var result: Either<DomainError, Unit> = Unit.right(),
) : ExportRepository {
    override suspend fun export(kind: ExportKind, write: suspend (ByteArray) -> Unit) =
        try {
            file.forEach { write(it.encodeToByteArray()) }
            result
        } catch (e: IllegalStateException) {
            DomainError.Unavailable(e).left()
        }
}

/** Records every attempt in [saved]; a successful one is on top of the next [getBrews]. */
internal class FakeBrewRepository : BrewRepository {
    var brews: Either<DomainError, List<Brew>> = emptyList<Brew>().right()
    var saveResult: Either<DomainError, Unit> = Unit.right()
    val saved = mutableListOf<Brew>()
    var loads = 0
        private set

    override suspend fun getBrews(beanId: BeanId?) = brews.also { loads++ }

    override suspend fun saveBrew(brew: Brew) =
        saveResult
            .onRight {
                // One that is corrected keeps its place.
                brews = brews.map { all ->
                    if (all.none { it.id == brew.id }) listOf(brew) + all
                    else all.map { if (it.id == brew.id) brew else it }
                }
            }
            .also { saved += brew }

    override suspend fun deleteBrew(id: BrewId) = saveResult.onRight {
        brews = brews.map { all -> all.filter { it.id != id } }
    }
}

/** Holds [bags]. Every attempt to change one is in [saved] or [deleted], also the failed ones. */
internal class FakeBagRepository(
    var bags: Either<DomainError, List<Bag>> = emptyList<Bag>().right()
) : BagRepository {
    var changeResult: Either<DomainError, Unit> = Unit.right()
    val saved = mutableListOf<Bag>()
    val deleted = mutableListOf<BagId>()

    override suspend fun getBags(beanId: BeanId?) = bags.map { all ->
        all.filter { beanId == null || it.beanId == beanId }
    }

    override suspend fun saveBag(bag: Bag) = changeResult.also {
        saved += bag
        if (it.isRight()) bags = bags.map { all -> all.filter { it.id != bag.id } + bag }
    }

    override suspend fun deleteBag(id: BagId) = changeResult.also {
        deleted += id
        if (it.isRight()) bags = bags.map { all -> all.filter { it.id != id } }
    }
}

/** Espresso and pour-over, and one grinder with one dial unless [own] says otherwise. */
internal class FakeGear(
    var own: List<UserGrinder> =
        listOf(UserGrinder(UserGrinderId("own"), aliasedModel.id, null, null))
) : MethodRepository, GrinderRepository {
    var models: Either<DomainError, List<GrinderModel>> = listOf(aliasedModel).right()
    var references = emptyList<GrindReference>()
    var ownMethods: Either<DomainError, List<Method>> = emptyList<Method>().right()
    var saveResult: Either<DomainError, Unit> = Unit.right()

    /** Every attempt to save, also the failed ones. */
    val attempts = mutableListOf<UserGrinder>()

    override suspend fun getMethods() = listOf(espressoMethod, pourOverMethod).right()

    override suspend fun getOwnMethods() = ownMethods

    override suspend fun saveMethod(method: Method) = saveResult.onRight {
        ownMethods = ownMethods.map { all -> all.filter { it.id != method.id } + method }
    }

    override suspend fun deleteMethod(id: MethodId) = saveResult.onRight {
        ownMethods = ownMethods.map { all -> all.filter { it.id != id } }
    }

    /** How long the server takes, for a test of what is shown until then. */
    var latency = Duration.ZERO

    override suspend fun getReferences(id: UserGrinderId) = references.right()

    override suspend fun saveReferences(id: UserGrinderId, references: List<GrindReference>) =
        saveResult.onRight {
            delay(latency)
            this.references = references
        }

    override suspend fun getModels() = models

    override suspend fun getOwnGrinders() = own.right()

    override suspend fun saveGrinder(grinder: UserGrinder) = saveResult.also {
        attempts += grinder
        if (it.isRight()) own = own.filter { it.id != grinder.id } + grinder
    }

    override suspend fun deleteGrinder(id: UserGrinderId) = saveResult.also {
        if (it.isRight()) own = own.filter { it.id != id }
    }
}

/** One brewer model, and the user's [own] brewers. */
internal class FakeBrewerRepository(var own: List<UserBrewer> = emptyList()) : BrewerRepository {
    var changeResult: Either<DomainError, Unit> = Unit.right()

    var models: Either<DomainError, List<BrewerModel>> = listOf(bambinoPlus).right()

    override suspend fun getModels() = models

    override suspend fun getOwnBrewers() = own.right()

    override suspend fun saveBrewer(brewer: UserBrewer) = changeResult.onRight {
        own = own.filter { it.id != brewer.id } + brewer
    }

    override suspend fun deleteBrewer(id: UserBrewerId) = changeResult.onRight {
        own = own.filter { it.id != id }
    }
}

/** Changes the models of [gear] and [brewers], unless [result] says otherwise. */
internal class FakeModelRepository(
    private val gear: FakeGear = FakeGear(),
    private val brewers: FakeBrewerRepository = FakeBrewerRepository(),
    private val changes: CatalogChanges = CatalogChanges(),
) : ModelRepository {
    var result: Either<DomainError, Unit> = Unit.right()

    override suspend fun saveGrinder(model: GrinderModel) = result.onRight {
        gear.models = gear.models.map { all -> all.filter { it.id != model.id } + model }
        changes.announce()
    }

    override suspend fun deleteGrinder(id: GrinderModelId) = result.onRight {
        gear.models = gear.models.map { all -> all.filter { it.id != id } }
        changes.announce()
    }

    override suspend fun saveBrewer(model: BrewerModel) = result.onRight {
        brewers.models = brewers.models.map { all -> all.filter { it.id != model.id } + model }
        changes.announce()
    }

    override suspend fun deleteBrewer(id: BrewerModelId) = result.onRight {
        brewers.models = brewers.models.map { all -> all.filter { it.id != id } }
        changes.announce()
    }
}

internal class FakeRecipeRepository(var recipes: List<Recipe> = emptyList()) : RecipeRepository {
    var changeResult: Either<DomainError, Unit> = Unit.right()

    override suspend fun getRecipes() = recipes.right()

    override suspend fun saveRecipe(recipe: Recipe) = changeResult.onRight {
        recipes = recipes.filter { it.id != recipe.id } + recipe
    }

    override suspend fun deleteRecipe(id: RecipeId) = changeResult.onRight {
        recipes = recipes.filter { it.id != id }
    }
}

/** Binds these repositories together. */
internal fun fakeRepositories(
    beans: BeanRepository,
    auth: AuthRepository = FakeAuthRepository(),
    brews: BrewRepository = FakeBrewRepository(),
    gear: FakeGear = FakeGear(),
    roasters: RoasterRepository = FakeRoasterRepository(),
    flavorTags: FlavorTagRepository = FakeFlavorTagRepository(),
    bags: BagRepository = FakeBagRepository(),
    brewers: FakeBrewerRepository = FakeBrewerRepository(),
    changes: CatalogChanges = CatalogChanges(),
    imports: ShopImportRepository = FakeShopImportRepository(),
    recipes: RecipeRepository = FakeRecipeRepository(),
) = module {
    single<ExportRepository> { FakeExportRepository() }
    single { imports }
    single { changes }
    single<OfflineEditsRepository> { NoOfflineEdits }
    single<ImageRepository> { FakeImageRepository() }
    // Without these, no photo can be loaded.
    single { ComponentRegistry() }
    single<ModelRepository> { FakeModelRepository(gear, brewers, changes) }
    single { DeviceName("Test device") }
    single<AuthRepository> { auth }
    single<BrewRepository> { brews }
    single<BagRepository> { bags }
    single<BrewerRepository> { brewers }
    single<MethodRepository> { gear }
    single<GrinderRepository> { gear }
    single<RecipeRepository> { recipes }
    single<BeanRepository> { beans }
    single<RoasterRepository> { roasters }
    single<FlavorTagRepository> { flavorTags }
    single<OriginRepository> { FakeOriginRepository() }
}
