package com.spiderbiggen.tazza.data.mapping

import com.spiderbiggen.tazza.data.api.model.ImportBean
import com.spiderbiggen.tazza.data.api.model.ImportPreview
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.ShopImport
import com.spiderbiggen.tazza.domain.models.ShopImportId
import com.spiderbiggen.tazza.domain.models.ShopProduct

internal fun ImportPreview.toDomain() =
    ShopImport(
        id = ShopImportId(id),
        roasterName = roasterName,
        hasRoaster = roasterId != null,
        products = beans.map { it.toDomain() },
        isComplete = isComplete,
    )

private fun ImportBean.toDomain() =
    ShopProduct(
        bean =
            Bean(
                id = BeanId(id),
                roasterId = null,
                name = name,
                originCountry = originCountry,
                process = process,
                variety = variety,
                roastLevel = roastLevel?.let(::parseRoastLevel),
                flavorNotes = flavorNotes.orEmpty(),
                flavorTags = emptyList(),
                isBlend = isBlend,
                barcode = null,
            ),
        isCoffee = isCoffee,
        isInCatalog = existingId != null,
    )
