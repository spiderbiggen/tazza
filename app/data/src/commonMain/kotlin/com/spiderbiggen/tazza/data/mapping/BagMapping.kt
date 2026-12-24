package com.spiderbiggen.tazza.data.mapping

import com.spiderbiggen.tazza.data.api.model.Bag as ApiBag
import com.spiderbiggen.tazza.data.api.model.BagFields
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId

internal fun ApiBag.toDomain() =
    Bag(
        id = BagId(id),
        beanId = BeanId(beanId),
        roastedOn = roastedOn,
        purchasedOn = purchasedOn,
        weightG = weightG,
        priceCents = priceCents,
        openedOn = openedOn,
        finishedOn = finishedOn,
        notes = notes,
    )

internal fun Bag.toApiFields() =
    BagFields(
        beanId = beanId.value,
        finishedOn = finishedOn,
        notes = notes,
        openedOn = openedOn,
        priceCents = priceCents,
        purchasedOn = purchasedOn,
        roastedOn = roastedOn,
        weightG = weightG,
    )
