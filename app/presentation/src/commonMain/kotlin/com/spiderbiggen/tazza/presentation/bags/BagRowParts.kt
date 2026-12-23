package com.spiderbiggen.tazza.presentation.bags

import androidx.compose.runtime.Composable
import com.spiderbiggen.tazza.design.components.RoastMeter
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.presentation.beans.label
import com.spiderbiggen.tazza.presentation.mapping.toRoastShade
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.roast_description
import org.jetbrains.compose.resources.stringResource

/** The roast meter of [bean], if its roast is known. */
@Composable
internal fun BeanRoast(bean: Bean) {
    bean.roastLevel?.let { roast ->
        RoastMeter(
            roast = roast.toRoastShade(),
            contentDescription = stringResource(Res.string.roast_description, roast.label()),
        )
    }
}
