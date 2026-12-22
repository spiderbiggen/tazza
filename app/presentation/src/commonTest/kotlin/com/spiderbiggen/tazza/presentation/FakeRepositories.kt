package com.spiderbiggen.tazza.presentation

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanFilter
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.FinerIs
import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId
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
import com.spiderbiggen.tazza.presentation.preview.nameOnlyBean
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.koin.dsl.module

/** Holds [beans] and counts how often the whole list is loaded. */
internal class FakeBeanRepository(private val beans: List<Bean> = listOf(nameOnlyBean)) :
    BeanRepository {
    var listLoads = 0
        private set

    override suspend fun getBeans(filter: BeanFilter): Either<DomainError, List<Bean>> {
        listLoads++
        return beans.right()
    }

    override suspend fun getBean(id: BeanId): Either<DomainError, Bean> =
        beans.find { it.id == id }?.right() ?: DomainError.NotFound.left()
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

/** One espresso method and one grinder with one dial. */
internal object FakeGear : MethodRepository, GrinderRepository {
    private val model =
        GrinderModel(
            GrinderModelId("model"),
            "Sage",
            "the Smart Grinder Pro",
            FinerIs.Lower,
            DialRange(1.0, 60.0, 1.0),
            fine = null,
        )

    override suspend fun getMethods() =
        listOf(Method(MethodId("espresso"), "Espresso", MethodCategory.Espresso)).right()

    override suspend fun getModels() = listOf(model).right()

    override suspend fun getOwnGrinders() =
        listOf(UserGrinder(UserGrinderId("own"), model.id, null, null)).right()
}

/** Binds these repositories together with ones that hold no roasters or flavour tags. */
internal fun fakeRepositories(
    beans: BeanRepository,
    auth: AuthRepository = FakeAuthRepository(),
    brews: BrewRepository = FakeBrewRepository(),
) = module {
    single { DeviceName("Test device") }
    single<AuthRepository> { auth }
    single<BrewRepository> { brews }
    single<MethodRepository> { FakeGear }
    single<GrinderRepository> { FakeGear }
    single<BeanRepository> { beans }
    single<RoasterRepository> {
        object : RoasterRepository {
            override suspend fun getRoasters() = emptyList<Roaster>().right()

            override suspend fun getRoaster(id: RoasterId) = DomainError.NotFound.left()
        }
    }
    single<FlavorTagRepository> {
        object : FlavorTagRepository {
            override suspend fun getFlavorTags() = emptyList<FlavorTag>().right()
        }
    }
}
