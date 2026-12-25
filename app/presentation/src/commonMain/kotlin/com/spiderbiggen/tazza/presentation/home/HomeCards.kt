package com.spiderbiggen.tazza.presentation.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.RatingStars
import com.spiderbiggen.tazza.design.components.StatValue
import com.spiderbiggen.tazza.design.components.TazzaCard
import com.spiderbiggen.tazza.design.components.TazzaFilterChip
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.usecases.BagOverview
import com.spiderbiggen.tazza.domain.usecases.Home
import com.spiderbiggen.tazza.domain.usecases.OwnGrinder
import com.spiderbiggen.tazza.domain.usecases.RecentBrew
import com.spiderbiggen.tazza.domain.usecases.Recommendation
import com.spiderbiggen.tazza.domain.usecases.brewersFor
import com.spiderbiggen.tazza.presentation.bags.RestStatusPill
import com.spiderbiggen.tazza.presentation.bags.roastText
import com.spiderbiggen.tazza.presentation.brews.formatDuration
import com.spiderbiggen.tazza.presentation.brews.formatNumber
import com.spiderbiggen.tazza.presentation.brews.label
import com.spiderbiggen.tazza.presentation.brews.toDateText
import com.spiderbiggen.tazza.presentation.components.ChipRow
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.components.RowTitle
import com.spiderbiggen.tazza.presentation.photos.BeanPicture
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.adapt_recipe
import com.spiderbiggen.tazza.presentation.resources.add_grinder
import com.spiderbiggen.tazza.presentation.resources.add_recipe
import com.spiderbiggen.tazza.presentation.resources.bag_size
import com.spiderbiggen.tazza.presentation.resources.edit_brew_title
import com.spiderbiggen.tazza.presentation.resources.edit_recipe
import com.spiderbiggen.tazza.presentation.resources.home_degrees
import com.spiderbiggen.tazza.presentation.resources.home_dose
import com.spiderbiggen.tazza.presentation.resources.home_grind_on
import com.spiderbiggen.tazza.presentation.resources.home_grind_unknown
import com.spiderbiggen.tazza.presentation.resources.home_less_coffee
import com.spiderbiggen.tazza.presentation.resources.home_more_coffee
import com.spiderbiggen.tazza.presentation.resources.home_no_grinder
import com.spiderbiggen.tazza.presentation.resources.home_no_recipe
import com.spiderbiggen.tazza.presentation.resources.home_recommended
import com.spiderbiggen.tazza.presentation.resources.home_start
import com.spiderbiggen.tazza.presentation.resources.home_temp
import com.spiderbiggen.tazza.presentation.resources.home_time
import com.spiderbiggen.tazza.presentation.resources.home_water
import com.spiderbiggen.tazza.presentation.resources.home_yield
import com.spiderbiggen.tazza.presentation.resources.label_bag
import com.spiderbiggen.tazza.presentation.resources.log_brew
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** The chosen bag, and the open [bags] to choose from. */
@Composable
internal fun BagCard(
    recommendation: Recommendation,
    bags: List<BagOverview>,
    today: LocalDate,
    onChoose: (BagOverview) -> Unit,
) {
    val chosen = recommendation.bag
    val bean = chosen.bean.bean
    TazzaCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(TazzaTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm),
        ) {
            Muted(stringResource(Res.string.label_bag))
            Row(horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.md)) {
                BeanPicture(bean)
                Column(verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.xs)) {
                    RowTitle(bean.name)
                    Muted(
                        listOfNotNull(chosen.bean.roasterName, chosen.bag.roastText())
                            .joinToString(" \u00B7 ")
                    )
                    recommendation.freshness(today)?.let { RestStatusPill(it) }
                }
            }
            if (bags.size > 1) {
                ChipRow {
                    bags.forEach { bag ->
                        TazzaFilterChip(
                            selected = bag.bag.id == chosen.bag.id,
                            onClick = { onChoose(bag) },
                            label = bags.chipLabel(bag),
                        )
                    }
                }
            }
        }
    }
}

/** The name of the bean, with the roast date when there is another bag of it. */
@Composable
private fun List<BagOverview>.chipLabel(item: BagOverview): String {
    val name = item.bean.bean.name
    val isOnly = count { it.bean.bean.name == name } == 1
    return if (isOnly) name else "$name \u00B7 ${item.bag.roastText()}"
}

/** The [items] to choose one from, in the accent of the method. */
@Composable
internal fun <T> AccentChips(
    items: List<T>,
    chosen: T?,
    label: (T) -> String,
    onChoose: (T) -> Unit,
) {
    ChipRow {
        items.forEach {
            TazzaFilterChip(
                selected = it == chosen,
                onClick = { onChoose(it) },
                label = label(it),
                accent = MaterialTheme.colorScheme.tertiary,
                onAccent = MaterialTheme.colorScheme.onTertiary,
            )
        }
    }
}

/** The recipe and grind setting for the choice, in the accent of its method. */
@Composable
internal fun RecipeCard(
    recommendation: Recommendation,
    home: Home,
    actions: HomeActions,
) {
    val isEspresso = recommendation.method.category == MethodCategory.Espresso
    TazzaCard(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.tertiaryContainer) {
        Column(
            Modifier.padding(TazzaTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.md),
        ) {
            Column {
                Text(
                    stringResource(Res.string.home_recommended),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    recommendation.recipe?.name ?: recommendation.method.name,
                    Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            val brewers = home.brewersFor(recommendation.method)
            if (brewers.size > 1) {
                AccentChips(brewers, recommendation.brewer, { it.name }) {
                    actions.onChooseBrewer(it.brewer.id)
                }
            }
            RecipeStats(recommendation, isEspresso)
            recommendation.recipe?.let { recipe ->
                listOfNotNull(recipe.tempNote, recipe.notes).forEach {
                    Text(it, style = MaterialTheme.typography.bodyMedium)
                }
            }
            FlowRow {
                recommendation.recipe?.let { DoseButtons(it.doseG, actions.onChooseDose) }
                EditRecipeButton(recommendation) { actions.onEditRecipe(recommendation) }
            }
            GrindCard(recommendation, home.gear.grinders, actions)
            Button(
                { actions.onStartBrew(recommendation) },
                Modifier.fillMaxWidth(),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary,
                    ),
            ) {
                Text(stringResource(Res.string.home_start))
            }
            TextButton({ actions.onLogBrew(recommendation) }, Modifier.fillMaxWidth()) {
                Text(
                    stringResource(Res.string.log_brew),
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
        }
    }
}

/** Opens the recipe, as a copy when it is built in, or a new one when there is none. */
@Composable
private fun EditRecipeButton(recommendation: Recommendation, onClick: () -> Unit) {
    val label =
        when (recommendation.recipe?.isBuiltIn) {
            null -> Res.string.add_recipe
            true -> Res.string.adapt_recipe
            false -> Res.string.edit_recipe
        }
    TextButton(onClick) {
        Text(stringResource(label), color = MaterialTheme.colorScheme.onTertiaryContainer)
    }
}

/** Makes the recipe with a gram less or more than [doseG] of coffee. */
@Composable
private fun DoseButtons(doseG: Double, onChoose: (Double) -> Unit) {
    val color = MaterialTheme.colorScheme.onTertiaryContainer
    TextButton({ onChoose(doseG - 1) }, enabled = doseG > 1) {
        Text(stringResource(Res.string.home_less_coffee), color = color)
    }
    TextButton({ onChoose(doseG + 1) }) {
        Text(stringResource(Res.string.home_more_coffee), color = color)
    }
}

@Composable
private fun RecipeStats(recommendation: Recommendation, isEspresso: Boolean) {
    val recipe = recommendation.recipe
    if (recipe == null) {
        Text(
            stringResource(Res.string.home_no_recipe),
            style = MaterialTheme.typography.bodyMedium,
        )
        return
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.xl),
        verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm),
    ) {
        Stat(
            stringResource(Res.string.bag_size, formatNumber(recipe.doseG)),
            stringResource(Res.string.home_dose),
        )
        Stat(
            stringResource(Res.string.bag_size, formatNumber(recipe.targetG)),
            stringResource(if (isEspresso) Res.string.home_yield else Res.string.home_water),
        )
        recommendation.waterTempC?.let {
            Stat(
                stringResource(Res.string.home_degrees, formatNumber(it)),
                stringResource(Res.string.home_temp),
            )
        }
        recipe.timeS?.let { Stat(formatDuration(it), stringResource(Res.string.home_time)) }
    }
}

@Composable
private fun Stat(value: String, label: String) {
    StatValue(value, label, Modifier.semantics(mergeDescendants = true) {})
}

/** The setting for the chosen grinder, and the [grinders] to choose from. */
@Composable
private fun GrindCard(
    recommendation: Recommendation,
    grinders: List<OwnGrinder>,
    actions: HomeActions,
) {
    TazzaCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(TazzaTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.xs),
        ) {
            val grinder = recommendation.grinder
            if (grinder == null) {
                Muted(stringResource(Res.string.home_no_grinder))
                TextButton(actions.onAddGrinder) { Text(stringResource(Res.string.add_grinder)) }
                return@Column
            }
            Column(Modifier.semantics(mergeDescendants = true) {}) {
                Muted(stringResource(Res.string.home_grind_on, grinder.name))
                val grind = recommendation.grind
                if (grind == null) {
                    Text(stringResource(Res.string.home_grind_unknown))
                } else {
                    StatValue(grind.setting.label(), grind.reason())
                }
            }
            if (grinders.size > 1) {
                AccentChips(grinders, grinder, { it.name }) {
                    actions.onChooseGrinder(it.grinder.id)
                }
            }
        }
    }
}

/** One of the latest brews, which opens when it is tapped. */
@Composable
internal fun RecentBrewRow(item: RecentBrew, onClick: () -> Unit) {
    val edit = stringResource(Res.string.edit_brew_title)
    FlowRow(
        Modifier.fillMaxWidth()
            .clickable(onClickLabel = edit, role = Role.Button, onClick = onClick)
            .padding(vertical = TazzaTheme.spacing.md),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            RowTitle(item.beanName)
            Muted(
                listOfNotNull(item.brew.brewedAt.toDateText(), item.methodName)
                    .joinToString(" \u00B7 ")
            )
        }
        item.brew.score?.let { RatingStars(it) }
    }
}
