package com.spiderbiggen.tazza.presentation.recipes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaCard
import com.spiderbiggen.tazza.domain.models.StepType
import com.spiderbiggen.tazza.presentation.brews.formatNumber
import com.spiderbiggen.tazza.presentation.brews.parseNumber
import com.spiderbiggen.tazza.presentation.components.Halves
import com.spiderbiggen.tazza.presentation.components.Labelled
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.components.NumberField
import com.spiderbiggen.tazza.presentation.components.Options
import com.spiderbiggen.tazza.presentation.components.WordsField
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.dial_max
import com.spiderbiggen.tazza.presentation.resources.dial_min
import com.spiderbiggen.tazza.presentation.resources.recipe_grind
import com.spiderbiggen.tazza.presentation.resources.recipe_grind_hint
import com.spiderbiggen.tazza.presentation.resources.recipe_step
import com.spiderbiggen.tazza.presentation.resources.recipe_step_add
import com.spiderbiggen.tazza.presentation.resources.recipe_step_at
import com.spiderbiggen.tazza.presentation.resources.recipe_step_note
import com.spiderbiggen.tazza.presentation.resources.recipe_step_remove
import com.spiderbiggen.tazza.presentation.resources.recipe_step_remove_n
import com.spiderbiggen.tazza.presentation.resources.recipe_step_to
import com.spiderbiggen.tazza.presentation.resources.recipe_steps
import com.spiderbiggen.tazza.presentation.resources.unit_gram
import com.spiderbiggen.tazza.presentation.resources.unit_second
import com.spiderbiggen.tazza.presentation.timer.label
import org.jetbrains.compose.resources.stringResource

/** The steps of the recipe, which can be changed, added and removed. */
@Composable
internal fun StepList(form: RecipeForm, enabled: Boolean) {
    Labelled(stringResource(Res.string.recipe_steps)) {
        Column(verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm)) {
            form.steps.forEachIndexed { index, step ->
                StepCard(step, index + 1, enabled) { form.steps -= step }
            }
            TextButton({ form.addStep() }, enabled = enabled) {
                Text(stringResource(Res.string.recipe_step_add))
            }
        }
    }
}

@Composable
private fun StepCard(step: StepFields, number: Int, enabled: Boolean, onRemove: () -> Unit) {
    TazzaCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(TazzaTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.recipe_step, "$number"),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                )
                val spoken = stringResource(Res.string.recipe_step_remove_n, "$number")
                TextButton(
                    onRemove,
                    Modifier.semantics { contentDescription = spoken },
                    enabled = enabled,
                ) {
                    Text(stringResource(Res.string.recipe_step_remove))
                }
            }
            Options(StepType.entries, step.type, { it.label() }, enabled) { step.type = it }
            Halves { half ->
                val at = step.at.text
                NumberField(
                    step.at,
                    Res.string.recipe_step_at,
                    stringResource(Res.string.unit_second),
                    enabled,
                    half,
                    isValid = at.isEmpty() || parseNumber(at.toString()) != null,
                )
                val gram = stringResource(Res.string.unit_gram)
                NumberField(step.to, Res.string.recipe_step_to, gram, enabled, half)
            }
            WordsField(step.note, Res.string.recipe_step_note, enabled)
        }
    }
}

/** The settings to start in for each of the user's grinders. */
@Composable
internal fun RangeList(form: RecipeForm, enabled: Boolean) {
    form.book.grinders.forEach { model ->
        val range = form.range(model.id.value)
        val isValid = range.input.isValidFor(model)
        Labelled(stringResource(Res.string.recipe_grind, model.fullName)) {
            Halves { half ->
                NumberField(range.min, Res.string.dial_min, null, enabled, half, isValid)
                NumberField(range.max, Res.string.dial_max, null, enabled, half, isValid)
            }
            val (min, max) = formatNumber(model.main.min) to formatNumber(model.main.max)
            Muted(stringResource(Res.string.recipe_grind_hint, min, max))
        }
    }
}
