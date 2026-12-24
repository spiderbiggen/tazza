package com.spiderbiggen.tazza.presentation.preview

import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.ShopImport
import com.spiderbiggen.tazza.domain.models.ShopImportId
import com.spiderbiggen.tazza.domain.models.ShopProduct

/** Three coffees, of which the last is in the catalog, and something else. */
internal val sampleShop =
    ShopImport(
        ShopImportId("import"),
        roasterName = kiln.name,
        hasRoaster = true,
        products =
            listOf(
                ShopProduct(completeBean, isCoffee = true, isInCatalog = false),
                ShopProduct(nameOnlyBean, isCoffee = false, isInCatalog = false),
                ShopProduct(
                    blendBean.copy(id = BeanId("shop-blend"), name = "Morning Blend"),
                    isCoffee = true,
                    isInCatalog = false,
                ),
                ShopProduct(blendBean, isCoffee = true, isInCatalog = true),
            ),
        isComplete = false,
    )
