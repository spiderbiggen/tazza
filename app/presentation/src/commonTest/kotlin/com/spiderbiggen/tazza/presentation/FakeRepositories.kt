package com.spiderbiggen.tazza.presentation

import arrow.core.Either
import arrow.core.getOrElse
import arrow.core.left
import arrow.core.right
import coil3.ComponentRegistry
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.Bean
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
import com.spiderbiggen.tazza.domain.models.Stored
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
import com.spiderbiggen.tazza.domain.repositories.DataPart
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
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import com.spiderbiggen.tazza.domain.repositories.ShopImportRepository
import com.spiderbiggen.tazza.presentation.preview.aliasedModel
import com.spiderbiggen.tazza.presentation.preview.bambinoPlus
import com.spiderbiggen.tazza.presentation.preview.espressoMethod
import com.spiderbiggen.tazza.presentation.preview.nameOnlyBean
import com.spiderbiggen.tazza.presentation.preview.pourOverMethod
import com.spiderbiggen.tazza.presentation.preview.sampleOrigins
import com.spiderbiggen.tazza.presentation.preview.sampleShop
import kotlin.reflect.KProperty
import kotlin.time.Duration
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.koin.dsl.module

/**
 * Rows of one kind: what the [server] has, and what is [stored] on the device, which is nothing
 * until it is loaded. An edit changes both.
 */
internal class FakeRows<T>(var server: Either<DomainError, List<T>>) {
    val stored = MutableStateFlow(Stored(emptyList<T>(), isComplete = false))

    /** Brings the rows to the device, or gives why the server does not. */
    fun load(): DomainError? =
        server.fold(
            { it },
            {
                stored.value = Stored(it, isComplete = true)
                null
            },
        )

    fun change(edit: (List<T>) -> List<T>) {
        server = server.map(edit)
        stored.update { it.map(edit) }
    }
}

/** Lets a test read and set what the server has as a property. */
internal operator fun <T> FakeRows<T>.getValue(
    fake: Any?,
    name: KProperty<*>,
): Either<DomainError, List<T>> = server

internal operator fun <T> FakeRows<T>.setValue(
    fake: Any?,
    name: KProperty<*>,
    value: Either<DomainError, List<T>>,
) {
    server = value
}

/** Holds beans and what is saved. */
internal class FakeBeanRepository(beans: List<Bean> = listOf(nameOnlyBean)) : BeanRepository {
    val rows = FakeRows(beans.right())
    var beans by rows
    var saveResult: Either<DomainError, Unit> = Unit.right()

    /** Every attempt to save, also the failed ones. */
    val attempts = mutableListOf<Bean>()

    /** How long the server takes, for a test of what is shown until then. */
    var latency = Duration.ZERO

    override fun beans() = rows.stored

    /** Brings one bean to the device, or takes it away when it is gone. */
    fun load(id: BeanId): DomainError? =
        rows.server.fold(
            { it },
            { all ->
                val bean = all.find { it.id == id }
                rows.stored.update { stored ->
                    stored.map { old -> old.filter { it.id != id } + listOfNotNull(bean) }
                }
                if (bean == null) DomainError.NotFound else null
            },
        )

    override suspend fun deleteBean(id: BeanId) = saveResult.onRight {
        rows.change { all -> all.filter { it.id != id } }
    }

    override suspend fun saveBean(bean: Bean) = saveResult.also {
        delay(latency)
        attempts += bean
        if (it.isRight())
            rows.change { all ->
                // As the server does: the user who is logged in added it, and that never changes.
                val creator = all.find { old -> old.id == bean.id }?.createdBy ?: UserId("me")
                all.filter { old -> old.id != bean.id } + bean.copy(createdBy = creator)
            }
    }
}

/** Holds roasters, and records every attempt to save one in [attempts]. */
internal class FakeRoasterRepository(
    roasters: Either<DomainError, List<Roaster>> = emptyList<Roaster>().right()
) : RoasterRepository {
    val rows = FakeRows(roasters)
    var roasters by rows
    var saveResult: Either<DomainError, Unit> = Unit.right()
    val attempts = mutableListOf<Roaster>()

    override fun roasters() = rows.stored

    /** Brings one roaster to the device, or takes it away when it is gone. */
    fun load(id: RoasterId): DomainError? =
        rows.server.fold(
            { it },
            { all ->
                val roaster = all.find { it.id == id }
                rows.stored.update { stored ->
                    stored.map { old -> old.filter { it.id != id } + listOfNotNull(roaster) }
                }
                if (roaster == null) DomainError.NotFound else null
            },
        )

    override suspend fun saveRoaster(roaster: Roaster) = saveResult.also {
        attempts += roaster
        if (it.isRight()) rows.change { all -> all.filter { it.id != roaster.id } + roaster }
    }

    override suspend fun deleteRoaster(id: RoasterId) = saveResult.onRight {
        rows.change { all -> all.filter { it.id != id } }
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
    origins: Either<DomainError, List<Origin>> = sampleOrigins.right()
) : OriginRepository {
    val rows = FakeRows(origins)
    var origins by rows

    override fun origins() = rows.stored
}

internal class FakeFlavorTagRepository(
    tags: Either<DomainError, List<FlavorTag>> = emptyList<FlavorTag>().right()
) : FlavorTagRepository {
    val rows = FakeRows(tags)
    var tags by rows

    override fun flavorTags() = rows.stored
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

/** Records every attempt in [saved]; a successful one is on top of the brews. */
internal class FakeBrewRepository : BrewRepository {
    val rows = FakeRows(emptyList<Brew>().right())
    var brews by rows
    var saveResult: Either<DomainError, Unit> = Unit.right()
    val saved = mutableListOf<Brew>()

    override fun brews(beanId: BeanId?) =
        rows.stored.map { stored ->
            stored.map { all -> all.filter { beanId == null || it.beanId == beanId } }
        }

    override suspend fun saveBrew(brew: Brew) =
        saveResult
            .onRight {
                // One that is corrected keeps its place.
                rows.change { all ->
                    if (all.none { it.id == brew.id }) listOf(brew) + all
                    else all.map { if (it.id == brew.id) brew else it }
                }
            }
            .also { saved += brew }

    override suspend fun deleteBrew(id: BrewId) = saveResult.onRight {
        rows.change { all -> all.filter { it.id != id } }
    }
}

/** Holds bags. Every attempt to change one is in [saved] or [deleted], also the failed ones. */
internal class FakeBagRepository(bags: Either<DomainError, List<Bag>> = emptyList<Bag>().right()) :
    BagRepository {
    val rows = FakeRows(bags)
    var bags by rows
    var changeResult: Either<DomainError, Unit> = Unit.right()
    val saved = mutableListOf<Bag>()
    val deleted = mutableListOf<BagId>()

    override fun bags(beanId: BeanId?) =
        rows.stored.map { stored ->
            stored.map { all -> all.filter { beanId == null || it.beanId == beanId } }
        }

    override suspend fun saveBag(bag: Bag) = changeResult.also {
        saved += bag
        if (it.isRight()) rows.change { all -> all.filter { it.id != bag.id } + bag }
    }

    override suspend fun deleteBag(id: BagId) = changeResult.also {
        deleted += id
        if (it.isRight()) rows.change { all -> all.filter { it.id != id } }
    }
}

/** Espresso and pour-over, and one grinder with one dial unless [own] says otherwise. */
internal class FakeGear(
    own: List<UserGrinder> = listOf(UserGrinder(UserGrinderId("own"), aliasedModel.id, null, null))
) : MethodRepository, GrinderRepository {
    val ownRows = FakeRows(own.right())
    val modelRows = FakeRows(listOf(aliasedModel).right())
    val methodRows = FakeRows(emptyList<Method>().right())
    var own: List<UserGrinder>
        get() = ownRows.server.getOrElse { emptyList() }
        set(value) {
            ownRows.server = value.right()
        }

    var models by modelRows
    var ownMethods by methodRows
    private val storedReferences = MutableStateFlow(emptyMap<UserGrinderId, List<GrindReference>>())

    /** The settings of the grinder that was changed last. */
    var references = emptyList<GrindReference>()
        private set

    var saveResult: Either<DomainError, Unit> = Unit.right()

    /** Every attempt to save, also the failed ones. */
    val attempts = mutableListOf<UserGrinder>()

    override fun methods() =
        methodRows.stored.map { own ->
            own.map { listOf(espressoMethod, pourOverMethod) + it }
        }

    override fun ownMethods() = methodRows.stored

    override suspend fun saveMethod(method: Method) = saveResult.onRight {
        methodRows.change { all -> all.filter { it.id != method.id } + method }
    }

    override suspend fun deleteMethod(id: MethodId) = saveResult.onRight {
        methodRows.change { all -> all.filter { it.id != id } }
    }

    /** How long the server takes, for a test of what is shown until then. */
    var latency = Duration.ZERO

    override fun references() =
        combine(ownRows.stored, storedReferences) { own, references ->
            Stored(references, own.isComplete)
        }

    override suspend fun saveReferences(id: UserGrinderId, references: List<GrindReference>) =
        saveResult.onRight {
            delay(latency)
            this.references = references
            storedReferences.update { it + (id to references) }
        }

    override fun models() = modelRows.stored

    override fun ownGrinders() = ownRows.stored

    override suspend fun saveGrinder(grinder: UserGrinder) = saveResult.also {
        attempts += grinder
        if (it.isRight()) ownRows.change { all -> all.filter { it.id != grinder.id } + grinder }
    }

    override suspend fun deleteGrinder(id: UserGrinderId) = saveResult.also {
        if (it.isRight()) ownRows.change { all -> all.filter { it.id != id } }
    }
}

/** One brewer model, and the user's own brewers. */
internal class FakeBrewerRepository : BrewerRepository {
    val ownRows = FakeRows(emptyList<UserBrewer>().right())
    val modelRows = FakeRows(listOf(bambinoPlus).right())
    val own: List<UserBrewer>
        get() = ownRows.server.getOrElse { emptyList() }

    var models by modelRows
    var changeResult: Either<DomainError, Unit> = Unit.right()

    override fun models() = modelRows.stored

    override fun ownBrewers() = ownRows.stored

    override suspend fun saveBrewer(brewer: UserBrewer) = changeResult.onRight {
        ownRows.change { all -> all.filter { it.id != brewer.id } + brewer }
    }

    override suspend fun deleteBrewer(id: UserBrewerId) = changeResult.onRight {
        ownRows.change { all -> all.filter { it.id != id } }
    }
}

/** Changes the models of [gear] and [brewers], unless [result] says otherwise. */
internal class FakeModelRepository(
    private val gear: FakeGear = FakeGear(),
    private val brewers: FakeBrewerRepository = FakeBrewerRepository(),
) : ModelRepository {
    var result: Either<DomainError, Unit> = Unit.right()

    override suspend fun saveGrinder(model: GrinderModel) = result.onRight {
        gear.modelRows.change { all -> all.filter { it.id != model.id } + model }
    }

    override suspend fun deleteGrinder(id: GrinderModelId) = result.onRight {
        gear.modelRows.change { all -> all.filter { it.id != id } }
    }

    override suspend fun saveBrewer(model: BrewerModel) = result.onRight {
        brewers.modelRows.change { all -> all.filter { it.id != model.id } + model }
    }

    override suspend fun deleteBrewer(id: BrewerModelId) = result.onRight {
        brewers.modelRows.change { all -> all.filter { it.id != id } }
    }
}

internal class FakeRecipeRepository(recipes: List<Recipe> = emptyList()) : RecipeRepository {
    val rows = FakeRows(recipes.right())
    val recipes: List<Recipe>
        get() = rows.server.getOrElse { emptyList() }

    var changeResult: Either<DomainError, Unit> = Unit.right()

    override fun recipes() = rows.stored

    override suspend fun saveRecipe(recipe: Recipe) = changeResult.onRight {
        rows.change { all -> all.filter { it.id != recipe.id } + recipe }
    }

    override suspend fun deleteRecipe(id: RecipeId) = changeResult.onRight {
        rows.change { all -> all.filter { it.id != id } }
    }
}

/** Loads what the repositories hold on their server. It gives nothing for a part it lacks. */
internal class FakeRefresher(
    private val beans: FakeBeanRepository = FakeBeanRepository(),
    private val roasters: FakeRoasterRepository = FakeRoasterRepository(),
    private val flavorTags: FakeFlavorTagRepository = FakeFlavorTagRepository(),
    private val origins: FakeOriginRepository = FakeOriginRepository(),
    private val bags: FakeBagRepository = FakeBagRepository(),
    private val brews: FakeBrewRepository = FakeBrewRepository(),
    private val gear: FakeGear = FakeGear(),
    private val brewers: FakeBrewerRepository = FakeBrewerRepository(),
    private val recipes: FakeRecipeRepository = FakeRecipeRepository(),
) : Refresher {
    /** Holds every request back until it is completed, when set. */
    var gate: CompletableDeferred<Unit>? = null

    /** The parts of each request. */
    val requests = mutableListOf<Set<DataPart>>()

    override suspend fun refresh(parts: Set<DataPart>): Map<DataPart, DomainError> {
        requests += parts
        gate?.await()
        return parts.mapNotNull { part -> load(part)?.let { part to it } }.toMap()
    }

    private fun load(part: DataPart): DomainError? =
        when (part) {
            DataPart.Bags -> bags.rows.load()
            DataPart.Brews -> brews.rows.load()
            DataPart.OwnGrinders -> gear.ownRows.load()
            DataPart.OwnBrewers -> brewers.ownRows.load()
            DataPart.Methods -> gear.methodRows.load()
            DataPart.Recipes -> recipes.rows.load()
            DataPart.Beans -> beans.rows.load()
            DataPart.Roasters -> roasters.rows.load()
            DataPart.GrinderModels -> gear.modelRows.load()
            DataPart.BrewerModels -> brewers.modelRows.load()
            DataPart.FlavorTags -> flavorTags.rows.load()
            DataPart.Origins -> origins.rows.load()
        }

    override suspend fun refreshBean(id: BeanId): Either<DomainError, Unit> {
        gate?.await()
        return beans.load(id)?.left() ?: Unit.right()
    }

    override suspend fun refreshRoaster(id: RoasterId): Either<DomainError, Unit> {
        gate?.await()
        return roasters.load(id)?.left() ?: Unit.right()
    }
}

/**
 * What a use case observes: what is [stored] on the device, and what the server [answer]s, which is
 * stored by a refresh of [parts]. The rest that a view model needs comes from [others].
 */
internal class FakeSource<T>(
    var answer: Either<DomainError, T>,
    private val empty: T,
    private val parts: Set<DataPart> = DataPart.entries.toSet(),
    private val others: Refresher? = null,
) : Refresher {
    val stored = MutableStateFlow(Stored(empty, isComplete = false))

    /** Holds every request back until it is completed, when set. */
    var gate: CompletableDeferred<Unit>? = null

    /** How often this was refreshed. */
    var loads = 0
        private set

    /** Lets the device have [value] before anything is refreshed. */
    fun store(value: T) {
        stored.value = Stored(value, isComplete = true)
    }

    override suspend fun refresh(parts: Set<DataPart>): Map<DataPart, DomainError> {
        val (own, rest) = parts.partition { it in this.parts }
        val failures = if (rest.isEmpty()) null else others?.refresh(rest.toSet())
        if (own.isEmpty()) return failures.orEmpty()
        loads++
        gate?.await()
        val part = own.find { it.isPersonal } ?: own.first()
        return failures.orEmpty() + load().fold({ mapOf(part to it) }, { emptyMap() })
    }

    override suspend fun refreshBean(id: BeanId): Either<DomainError, Unit> {
        gate?.await()
        return load()
    }

    override suspend fun refreshRoaster(id: RoasterId): Either<DomainError, Unit> = load()

    private fun load(): Either<DomainError, Unit> =
        answer.map(::store).onLeft { if (it == DomainError.NotFound) store(empty) }
}

/** Binds these repositories together. */
internal fun fakeRepositories(
    beans: FakeBeanRepository,
    auth: AuthRepository = FakeAuthRepository(),
    brews: FakeBrewRepository = FakeBrewRepository(),
    gear: FakeGear = FakeGear(),
    roasters: FakeRoasterRepository = FakeRoasterRepository(),
    flavorTags: FakeFlavorTagRepository = FakeFlavorTagRepository(),
    bags: FakeBagRepository = FakeBagRepository(),
    brewers: FakeBrewerRepository = FakeBrewerRepository(),
    imports: ShopImportRepository = FakeShopImportRepository(),
    recipes: FakeRecipeRepository = FakeRecipeRepository(),
    origins: FakeOriginRepository = FakeOriginRepository(),
    refresher: Refresher =
        FakeRefresher(
            beans,
            roasters,
            flavorTags,
            origins,
            bags,
            brews,
            gear,
            brewers,
            recipes,
        ),
) = module {
    single<ExportRepository> { FakeExportRepository() }
    single { imports }
    single { refresher }
    single<OfflineEditsRepository> { NoOfflineEdits }
    single<ImageRepository> { FakeImageRepository() }
    // Without these, no photo can be loaded.
    single { ComponentRegistry() }
    single<ModelRepository> { FakeModelRepository(gear, brewers) }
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
    single<OriginRepository> { origins }
}
