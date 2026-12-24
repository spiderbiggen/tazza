package com.spiderbiggen.tazza.presentation.bags

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaCard
import com.spiderbiggen.tazza.domain.usecases.Recommendation
import com.spiderbiggen.tazza.presentation.brews.formatNumber
import com.spiderbiggen.tazza.presentation.brews.label
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.components.RowTitle
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.bag_recipe_amounts
import com.spiderbiggen.tazza.presentation.resources.bag_recipes
import com.spiderbiggen.tazza.presentation.resources.brew_grind
import com.spiderbiggen.tazza.presentation.resources.home_degrees
import com.spiderbiggen.tazza.presentation.resources.home_start
import org.jetbrains.compose.resources.stringResource

/** The [recipes] for the bean, one for each method. Choosing one starts it. */
@Composable
internal fun BagRecipesCard(recipes: List<Recommendation>, onStart: (Recommendation) -> Unit) {
    TazzaCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = TazzaTheme.spacing.sm)) {
            Text(
                stringResource(Res.string.bag_recipes),
                Modifier.padding(horizontal = TazzaTheme.spacing.lg)
                    .padding(top = TazzaTheme.spacing.sm)
                    .semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
            )
            val start = stringResource(Res.string.home_start)
            recipes.forEachIndexed { index, item ->
                if (index > 0)
                    HorizontalDivider(Modifier.padding(horizontal = TazzaTheme.spacing.lg))
                Column(
                    Modifier.fillMaxWidth()
                        .clickable(onClickLabel = start, role = Role.Button) { onStart(item) }
                        .padding(
                            horizontal = TazzaTheme.spacing.lg,
                            vertical = TazzaTheme.spacing.md,
                        )
                ) {
                    RowTitle(item.method.name)
                    Muted(item.amounts())
                }
            }
        }
    }
}

/** For example "15 g to 250 g \u00B7 94\u00B0 \u00B7 Grind 24". */
@Composable
private fun Recommendation.amounts(): String =
    listOfNotNull(
            recipe?.let {
                stringResource(
                    Res.string.bag_recipe_amounts,
                    formatNumber(it.doseG),
                    formatNumber(it.targetG),
                )
            },
            waterTempC?.let { stringResource(Res.string.home_degrees, formatNumber(it)) },
            grind?.let { stringResource(Res.string.brew_grind, it.setting.label()) },
        )
        .joinToString(" \u00B7 ")
