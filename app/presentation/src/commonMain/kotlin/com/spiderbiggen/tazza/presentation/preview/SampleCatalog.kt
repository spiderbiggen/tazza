package com.spiderbiggen.tazza.presentation.preview

import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.presentation.catalog.CatalogBean
import com.spiderbiggen.tazza.presentation.catalog.CatalogContent
import com.spiderbiggen.tazza.presentation.catalog.CatalogMatches

internal val kiln = Roaster(RoasterId("kiln"), "Kiln & Co", "Netherlands", null)

/** Something of every kind, with one bean in the user's bags. */
internal val sampleCatalog =
    CatalogContent.Loaded(
        matches =
            CatalogMatches(
                beans = sampleBeans.map { CatalogBean(it, isInBags = it.bean == blendBean) },
                roasters = listOf(kiln),
                grinders = listOf(aliasedModel),
                brewers = listOf(bambinoPlus),
            ),
        hasBags = true,
    )
