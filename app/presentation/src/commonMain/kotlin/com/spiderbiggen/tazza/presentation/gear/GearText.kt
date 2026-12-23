package com.spiderbiggen.tazza.presentation.gear

import androidx.compose.runtime.Composable
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.TempControl
import com.spiderbiggen.tazza.domain.usecases.OwnBrewer
import com.spiderbiggen.tazza.domain.usecases.OwnGrinder
import com.spiderbiggen.tazza.presentation.brews.formatNumber
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.category_espresso
import com.spiderbiggen.tazza.presentation.resources.category_filter
import com.spiderbiggen.tazza.presentation.resources.category_immersion
import com.spiderbiggen.tazza.presentation.resources.category_other
import com.spiderbiggen.tazza.presentation.resources.gear_coarse
import com.spiderbiggen.tazza.presentation.resources.gear_dial
import com.spiderbiggen.tazza.presentation.resources.gear_fine
import com.spiderbiggen.tazza.presentation.resources.temp_adjustable
import com.spiderbiggen.tazza.presentation.resources.temp_fixed
import com.spiderbiggen.tazza.presentation.resources.temp_none
import org.jetbrains.compose.resources.stringResource

/** What to show below the name of a grinder: its model unless that is the name, and its dials. */
@Composable
internal fun OwnGrinder.facts(): List<String> {
    val fine = model.fine
    val dials =
        if (fine == null) {
            stringResource(Res.string.gear_dial, model.main.min(), model.main.max())
        } else {
            listOf(
                    stringResource(Res.string.gear_coarse, model.main.min(), model.main.max()),
                    stringResource(Res.string.gear_fine, fine.min(), fine.max()),
                )
                .joinToString(SEPARATOR)
        }
    return listOfNotNull(model.fullName.takeIf { it != name }, dials)
}

/** What to show below the name of a brewer: its model unless that is the name, and its kind. */
@Composable
internal fun OwnBrewer.facts(): List<String> =
    listOfNotNull(
        model.fullName.takeIf { it != name },
        listOf(model.category.label(), model.tempControl.label()).joinToString(SEPARATOR),
    )

@Composable
private fun MethodCategory.label(): String =
    stringResource(
        when (this) {
            MethodCategory.Espresso -> Res.string.category_espresso
            MethodCategory.Filter -> Res.string.category_filter
            MethodCategory.Immersion -> Res.string.category_immersion
            MethodCategory.Other -> Res.string.category_other
        }
    )

@Composable
private fun TempControl.label(): String =
    stringResource(
        when (this) {
            TempControl.None -> Res.string.temp_none
            TempControl.Fixed -> Res.string.temp_fixed
            TempControl.Adjustable -> Res.string.temp_adjustable
        }
    )

private fun DialRange.min() = formatNumber(min)

private fun DialRange.max() = formatNumber(max)

private const val SEPARATOR = " \u00B7 "
