package com.spiderbiggen.tazza.data.offline

import arrow.core.right
import com.spiderbiggen.tazza.data.load
import com.spiderbiggen.tazza.data.one
import com.spiderbiggen.tazza.data.read
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.FinerIs
import com.spiderbiggen.tazza.domain.models.GrindReference
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.models.TempControl
import com.spiderbiggen.tazza.domain.models.UserBrewer
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.models.UserId
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.domain.repositories.MethodRepository
import com.spiderbiggen.tazza.domain.repositories.ModelRepository
import com.spiderbiggen.tazza.domain.repositories.OriginRepository
import com.spiderbiggen.tazza.domain.repositories.RecipeRepository
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest

/** Each repository when the server was there once, and then not any more. */
class OfflineRepositoriesTest {
    private val server = FakeServer()
    private val koin = server.koin

    private suspend fun bags(bean: BeanId? = null) =
        koin.read(DataPart.Bags) { get<BagRepository>().bags(bean) }.map { it.id.value }

    private suspend fun brews(bean: BeanId? = null) =
        koin.read(DataPart.Brews) { get<BrewRepository>().brews(bean) }

    private suspend fun references(id: UserGrinderId) =
        koin.read(DataPart.OwnGrinders) { get<GrinderRepository>().references() }[id].orEmpty()

    private suspend fun ownGrinders() =
        koin.read(DataPart.OwnGrinders) { get<GrinderRepository>().ownGrinders() }

    private suspend fun grinderModels() =
        koin.read(DataPart.GrinderModels) { get<GrinderRepository>().models() }

    private suspend fun ownBrewers() =
        koin.read(DataPart.OwnBrewers) { get<BrewerRepository>().ownBrewers() }

    private suspend fun recipes() =
        koin.read(DataPart.Recipes) { get<RecipeRepository>().recipes() }

    private suspend fun beans() = koin.read(DataPart.Beans) { get<BeanRepository>().beans() }

    private suspend fun goOffline() {
        server.isDown = true
        server.later()
    }

    /** Checks that [rows] gives [expected] with the server, and still without it. */
    private suspend fun <T> assertKept(expected: T, rows: suspend () -> T) {
        server.login()
        assertEquals(expected, rows())
        goOffline()
        assertEquals(expected, rows())
    }

    private fun bean(id: String, name: String = "Bean $id") =
        """{"id":"$id","name":"$name","is_blend":false,"created_by":"u1",
            "process":"washed","flavor_tags":["fruity"],$TIMES}"""

    private fun recipe(id: String, name: String, isBuiltIn: Boolean) =
        """{"id":"$id","name":"$name","method_id":"m1","dose_g":15.0,"target_g":250.0,
            "is_builtin":$isBuiltIn,"is_public":$isBuiltIn,$TIMES}"""

    @Test
    fun `given usual settings when changed without the server then they are sent later`() =
        runTest {
            val grinders = koin.get<GrinderRepository>()
            val id = UserGrinderId("g1")
            fun usual(main: Double) =
                listOf(
                    GrindReference(
                        MethodId("m1"),
                        GrindSetting(main),
                        Instant.parse("2026-12-24T08:00:00Z"),
                        mapOf(BeanId("b1") to -1.0),
                    )
                )
            server.login()
            assertEquals(emptyList<GrindReference>(), references(id))
            assertEquals(Unit.right(), grinders.saveReferences(id, usual(12.0)))
            assertEquals(usual(12.0), references(id))
            goOffline()

            assertEquals(Unit.right(), grinders.saveReferences(id, usual(11.0)))
            assertEquals(usual(11.0), references(id))

            server.isDown = false
            server.later()
            assertEquals(usual(11.0), references(id))
            assertEquals(
                List(2) { "PUT /api/v1/me/grinders/g1/references" },
                server.writes.map { it.toString() },
            )
        }

    @Test
    fun `given bags when read then the latest roast is first and one without a date last`() =
        runTest {
            fun bag(id: String, bean: String, roasted: String) =
                """{"id":"$id","bean_id":"$bean",$roasted$TIMES}"""
            server.changes =
                mapOf(
                    "bags" to
                        listOf(
                                bag("p1", "b1", ""),
                                bag("p2", "b1", """"roasted_on":"2026-12-01","""),
                                bag("p3", "b2", """"roasted_on":"2026-12-05","""),
                            )
                            .toString()
                )
            assertKept(listOf("p3", "p2", "p1")) {
                bags()
            }
            assertEquals(
                listOf("p2", "p1"),
                bags(BeanId("b1")),
            )
        }

    @Test
    fun `given brews when one is logged offline then it is the latest`() = runTest {
        val brews = koin.get<BrewRepository>()
        server.changes =
            mapOf(
                "brews" to
                    """[{"id":"w1","bean_id":"b1","brewed_at":"2026-12-01T08:00:00Z",
                        "dose_g":18.0,"grind":{"main":12.0},"method_id":"m1",
                        "user_grinder_id":"g1",$TIMES}]"""
            )
        assertKept(listOf("w1")) { brews().map { it.id.value } }
        val brew =
            Brew(
                id = BrewId("w2"),
                brewedAt = Instant.parse("2026-12-24T07:00:00Z"),
                beanId = BeanId("b2"),
                grinderId = UserGrinderId("g1"),
                methodId = MethodId("m1"),
                grind = GrindSetting(14.0),
                doseG = 15.0,
            )

        assertEquals(Unit.right(), brews.saveBrew(brew))

        assertEquals(brew, brews().first())
        assertEquals(listOf(brew), brews(BeanId("b2")))

        assertEquals(Unit.right(), brews.deleteBrew(BrewId("w1")))
        assertEquals(listOf(brew), brews())
    }

    @Test
    fun `given grinders when the server is gone then models and own ones can be used`() = runTest {
        val grinders = koin.get<GrinderRepository>()
        val models = koin.get<ModelRepository>()
        server.changes =
            mapOf(
                "user_grinders" to """[{"id":"g1","grinder_id":"n1",$TIMES}]""",
                "grind_references" to
                    """[{"user_grinder_id":"g1","references":[{"method_id":"m1",
                        "grind":{"main":12.0},"set_at":"2026-12-01T08:00:00Z"}]}]""",
            )
        server.responses["/api/v1/grinders"] =
            """[{"id":"n1","brand":"Comandante","name":"C40","finer_is":"lower",
                "setting_type":"single","main":{"min":0.0,"max":40.0,"step":1.0}}]"""
        assertKept(1 to 1) {
            ownGrinders().size to grinderModels().size
        }
        val own = UserGrinder(UserGrinderId("g2"), GrinderModelId("n2"), null, null)
        val model =
            GrinderModel(
                GrinderModelId("n2"),
                "1Zpresso",
                "J",
                FinerIs.Lower,
                DialRange(0.0, 90.0, 1.0),
                fine = null,
                createdBy = UserId("u1"),
            )

        assertEquals(Unit.right(), models.saveGrinder(model))
        assertEquals(Unit.right(), grinders.saveGrinder(own))

        assertEquals(model, grinderModels().first())
        assertEquals(
            setOf("g1", "g2"),
            ownGrinders().map { it.id.value }.toSet(),
        )
        assertEquals(1, references(UserGrinderId("g1")).size)
        assertEquals(emptyList<Nothing>(), references(own.id))

        assertEquals(Unit.right(), grinders.deleteGrinder(own.id))
        assertEquals(1, ownGrinders().size)
        assertIs<DomainError.Unavailable>(models.deleteGrinder(model.id).leftOrNull())
    }

    @Test
    fun `given brewers when the server is gone then models and own ones can be used`() = runTest {
        val brewers = koin.get<BrewerRepository>()
        val models = koin.get<ModelRepository>()
        assertKept(emptyList()) { ownBrewers() }
        val own = UserBrewer(UserBrewerId("e1"), BrewerModelId("k1"), "mine")
        val model =
            BrewerModel(
                BrewerModelId("k1"),
                "Hario",
                "V60",
                MethodCategory.Filter,
                TempControl.entries.first(),
                createdBy = UserId("u1"),
            )

        assertEquals(Unit.right(), models.saveBrewer(model))
        assertEquals(Unit.right(), brewers.saveBrewer(own))

        assertEquals(listOf(model), koin.read(DataPart.BrewerModels) { brewers.models() })
        assertEquals(listOf(own), ownBrewers())
        assertEquals(Unit.right(), brewers.deleteBrewer(own.id))
        assertEquals(emptyList(), ownBrewers())
        assertIs<DomainError.Unavailable>(models.deleteBrewer(model.id).leftOrNull())
    }

    @Test
    fun `given methods and recipes when the server is gone then they are kept`() = runTest {
        val methods = koin.get<MethodRepository>()
        server.changes =
            mapOf(
                "methods" to """[{"id":"m2","name":"Mine","category":"other"}]""",
                "recipes" to "[${recipe("c2", "Mine", false)}]",
            )
        server.responses["/api/v1/methods"] = """[{"id":"m1","name":"V60","category":"filter"}]"""
        server.responses["/api/v1/recipes"] =
            "[${recipe("c1", "Classic", true)},${recipe("c3", "Of someone else", false)}]"

        assertKept(listOf("V60", "Mine", "Classic", "Mine")) {
            koin.read(DataPart.Methods) { methods.methods() }.map { it.name } +
                recipes().map { it.name }
        }
        val recipes = koin.get<RecipeRepository>()
        val mine = recipes().last()
        val another = mine.copy(id = RecipeId("c4"), name = "Another", isPublic = true)

        assertEquals(Unit.right(), recipes.saveRecipe(another))
        assertEquals(Unit.right(), recipes.deleteRecipe(mine.id))

        val stored = recipes().last()
        assertEquals(another, stored.copy(updatedAt = another.updatedAt))
        val moka = Method(MethodId("m3"), "Moka pot", MethodCategory.Other)
        assertEquals(Unit.right(), methods.saveMethod(moka))
        assertEquals(Unit.right(), methods.deleteMethod(MethodId("m2")))
        assertEquals(listOf(moka), koin.read(DataPart.Methods) { methods.ownMethods() })
    }

    @Test
    fun `given beans when the server is gone then they are kept and can be added`() = runTest {
        val beans = koin.get<BeanRepository>()
        server.responses["/api/v1/beans"] = "[${bean("b1")}]"
        server.responses["/api/v1/beans/b1"] = bean("b1")
        assertKept(listOf("b1")) { beans().map { it.id.value } }
        val new =
            Bean(
                id = BeanId("b2"),
                roasterId = null,
                name = "a new one",
                originCountry = "Kenya",
                process = null,
                variety = null,
                roastLevel = null,
                flavorNotes = emptyList(),
                flavorTags = emptyList(),
                isBlend = false,
                barcode = "123",
                createdBy = UserId("u1"),
            )

        assertEquals(Unit.right(), beans.saveBean(new))

        assertEquals(listOf("b2", "b1"), beans().map { it.id.value })
        assertEquals(new, beans().first())
        assertIs<DomainError.Unavailable>(koin.one(BeanId("b9")).leftOrNull())
        assertIs<DomainError.Unavailable>(beans.deleteBean(new.id).leftOrNull())
    }

    @Test
    fun `given one bean or roaster when loaded with the server then its row is used`() = runTest {
        server.login()
        server.responses["/api/v1/beans/b1"] = bean("b1", "Fresh")
        server.responses["/api/v1/roasters/r1"] =
            """{"id":"r1","name":"Manhattan","created_by":"u1",$TIMES}"""

        assertEquals("Fresh", koin.one(BeanId("b1")).getOrNull()?.name)
        assertEquals(
            "Manhattan",
            koin.one(RoasterId("r1")).getOrNull()?.name,
        )
    }

    @Test
    fun `given a catalog that was never loaded when the server is down then that is returned`() =
        runTest {
            goOffline()

            assertIs<DomainError.Unavailable>(
                koin.load(DataPart.Roasters) { get<RoasterRepository>().roasters() }.leftOrNull()
            )
        }

    @Test
    fun `given a roaster with the server when saved and deleted then the server has it`() =
        runTest {
            server.login()
            val roasters = koin.get<RoasterRepository>()
            val roaster = Roaster(RoasterId("r1"), "Manhattan", "Netherlands", null)

            assertEquals(Unit.right(), roasters.saveRoaster(roaster))
            assertEquals(Unit.right(), roasters.deleteRoaster(roaster.id))

            assertEquals(
                listOf("PUT /api/v1/roasters/r1", "DELETE /api/v1/roasters/r1"),
                server.writes.map { it.toString() },
            )
        }

    @Test
    fun `given flavour tags and origins when the server is gone then they are kept`() = runTest {
        server.responses["/api/v1/flavor-tags"] = """[{"id":"fruity","name":"Fruity"}]"""
        server.responses["/api/v1/origins"] =
            """[{"country":"Kenya"},{"country":"Kenya","region":"Nyeri"}]"""

        assertKept(1 to listOf(null, "Nyeri")) {
            val tags = koin.read(DataPart.FlavorTags) { get<FlavorTagRepository>().flavorTags() }
            val origins = koin.read(DataPart.Origins) { get<OriginRepository>().origins() }
            tags.size to origins.map { it.region }
        }
    }
}
