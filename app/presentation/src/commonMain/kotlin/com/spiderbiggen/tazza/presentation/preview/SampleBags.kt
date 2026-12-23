package com.spiderbiggen.tazza.presentation.preview

import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.usecases.BagDetail
import com.spiderbiggen.tazza.domain.usecases.BagOverview
import com.spiderbiggen.tazza.domain.usecases.Bags
import com.spiderbiggen.tazza.domain.usecases.BeanBrews
import com.spiderbiggen.tazza.domain.usecases.FinishedBean
import kotlinx.datetime.LocalDate

/** The day the samples are seen on. */
internal val sampleToday = LocalDate(2026, 12, 24)

/** A bag in its peak window. */
internal val openBag =
    Bag(
        id = BagId("open"),
        beanId = completeBean.id,
        roastedOn = LocalDate(2026, 12, 10),
        weightG = 250.0,
    )

/** A bag of which only the bean is known. */
internal val bareBag = Bag(BagId("bare"), nameOnlyBean.id)

/** A bag that was finished, with fields the app does not show. */
internal val finishedBag =
    openBag.copy(
        id = BagId("finished"),
        roastedOn = LocalDate(2026, 10, 20),
        priceCents = 1450,
        finishedOn = LocalDate(2026, 11, 20),
        notes = "Gift",
    )

private val restingBag =
    Bag(BagId("resting"), blendBean.id, roastedOn = LocalDate(2026, 12, 21), weightG = 1000.0)

private val completeRow = sampleBeans.first()

internal val sampleBags =
    Bags(
        open =
            listOf(
                BagOverview(openBag, completeRow, 214.0, 2, listOf(4)),
                BagOverview(restingBag, sampleBeans[1], 1000.0, 0, emptyList()),
                BagOverview(bareBag, sampleBeans[2], null, 0, emptyList()),
            ),
        finished =
            listOf(
                FinishedBean(
                    completeRow,
                    listOf(BagOverview(finishedBag, completeRow, 0.0, 13, listOf(5, 4))),
                )
            ),
    )

/** [openBag] with two brews, one of them from this bag. */
internal val openDetail =
    BagDetail(
        openBag,
        completeDetail,
        BeanBrews(listOf(fullBrew.copy(bagId = openBag.id), minimalBrew), twoDialNudge),
    )

internal val finishedDetail =
    BagDetail(finishedBag, completeDetail, BeanBrews(emptyList(), nudge = null))
