package com.spiderbiggen.tazza.presentation.preview

import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.MethodId

internal val espressoMethod = Method(MethodId("espresso"), "Espresso", MethodCategory.Espresso)

internal val pourOverMethod = Method(MethodId("pour"), "Pour-over", MethodCategory.Filter)
