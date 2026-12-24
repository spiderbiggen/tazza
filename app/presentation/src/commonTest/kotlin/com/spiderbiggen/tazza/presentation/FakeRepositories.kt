package com.spiderbiggen.tazza.presentation

import arrow.core.Either
import arrow.core.flatMap
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanFilter
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.domain.repositories.MethodRepository
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import com.spiderbiggen.tazza.presentation.preview.aliasedModel
import com.spiderbiggen.tazza.presentation.preview.nameOnlyBean
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.koin.dsl.module

/** Holds [beans] and what is saved, and counts how often the whole list is loaded. */
internal class FakeBeanRepository(beans: List<Bean> = listOf(nameOnlyBean)) : BeanRepository {
    private val beans = beans.toMutableList()
    private val mutableSaves = MutableSharedFlow<Unit>()
    override val saves = mutableSaves.asSharedFlow()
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

    override suspend fun saveBean(bean: Bean) = saveResult.also {
        attempts += bean
        if (it.isRight()) {
            beans.removeAll { old -> old.id == bean.id }
            beans += bean
            mutableSaves.emit(Unit)
        }
    }
}

/** Holds [roasters], and records every attempt to save one in [attempts]. */
internal class FakeRoasterRepository(
    var roasters: Either<DomainError, List<Roaster>> = emptyList<Roaster>().right()
) : RoasterRepository {
    var saveResult: Either<DomainError, Unit> = Unit.right()
    val attempts = mutableListOf<Roaster>()

    override suspend fun getRoasters() = roasters

    override suspend fun getRoaster(id: RoasterId): Either<DomainError, Roaster> =
        roasters.flatMap { all ->
            all.find { it.id == id }?.right() ?: DomainError.NotFound.left()
        }

    override suspend fun saveRoaster(roaster: Roaster) = saveResult.also {
        attempts += roaster
        if (it.isRight()) {
            roasters = roasters.map { all -> all.filter { it.id != roaster.id } + roaster }
        }
    }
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
    val attempts = mutableListOf<Triple<String, String, String>>()

    override suspend fun isLoggedIn() = isLoggedIn

    override suspend fun login(username: String, password: String, deviceName: String) =
        loginResult.also {
            attempts += Triple(username, password, deviceName)
            if (it.isRight()) {
                isLoggedIn = true
                mutableLogins.emit(Unit)
            }
        }

    override suspend fun logout() = Unit.right().also { isLoggedIn = false }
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
        saveResult.onRight { brews = brews.map { listOf(brew) + it } }.also { saved += brew }
}

/** One espresso method, and one grinder with one dial unless [own] says otherwise. */
internal class FakeGear(
    var own: List<UserGrinder> =
        listOf(UserGrinder(UserGrinderId("own"), aliasedModel.id, null, null))
) : MethodRepository, GrinderRepository {
    var models: Either<DomainError, List<GrinderModel>> = listOf(aliasedModel).right()
    var saveResult: Either<DomainError, Unit> = Unit.right()

    /** Every attempt to save, also the failed ones. */
    val attempts = mutableListOf<UserGrinder>()

    override suspend fun getMethods() =
        listOf(Method(MethodId("espresso"), "Espresso", MethodCategory.Espresso)).right()

    override suspend fun getModels() = models

    override suspend fun getOwnGrinders() = own.right()

    override suspend fun saveGrinder(grinder: UserGrinder) = saveResult.also {
        attempts += grinder
        if (it.isRight()) own = own.filter { it.id != grinder.id } + grinder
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
) = module {
    single { DeviceName("Test device") }
    single<AuthRepository> { auth }
    single<BrewRepository> { brews }
    single<MethodRepository> { gear }
    single<GrinderRepository> { gear }
    single<BeanRepository> { beans }
    single<RoasterRepository> { roasters }
    single<FlavorTagRepository> { flavorTags }
}
