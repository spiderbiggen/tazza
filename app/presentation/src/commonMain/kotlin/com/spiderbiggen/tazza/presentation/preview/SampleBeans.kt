package com.spiderbiggen.tazza.presentation.preview

import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.RoastLevel
import com.spiderbiggen.tazza.domain.usecases.BeanDetail
import com.spiderbiggen.tazza.domain.usecases.BeanWithRoaster

/** A bean with nothing but a name. */
internal val nameOnlyBean =
    Bean(
        id = BeanId("name-only"),
        roasterId = null,
        name = "Mystery Bag",
        originCountry = null,
        process = null,
        variety = null,
        roastLevel = null,
        flavorNotes = emptyList(),
        flavorTags = emptyList(),
        isBlend = false,
        barcode = null,
    )

/** A bean with every fact the screens show. */
internal val completeBean =
    nameOnlyBean.copy(
        id = BeanId("complete"),
        name = "Pink Bourbon",
        originCountry = "Colombia",
        process = "Washed",
        variety = "Bourbon",
        roastLevel = RoastLevel.MediumLight,
        flavorNotes = listOf("Red apple", "Caramel"),
    )

/** A blend that also has a country. */
internal val blendBean =
    nameOnlyBean.copy(
        id = BeanId("blend"),
        name = "House Espresso",
        originCountry = "Brazil",
        roastLevel = RoastLevel.Dark,
        isBlend = true,
    )

internal val sampleBeans =
    listOf(
        BeanWithRoaster(completeBean, "Kiln & Co"),
        BeanWithRoaster(blendBean, null),
        BeanWithRoaster(nameOnlyBean, null),
    )

internal val completeDetail = BeanDetail(completeBean, "Kiln & Co", listOf("Fruity", "Sweet"))
