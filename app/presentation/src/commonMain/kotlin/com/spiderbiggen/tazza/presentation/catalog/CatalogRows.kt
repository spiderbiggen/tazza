package com.spiderbiggen.tazza.presentation.catalog

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.PillTone
import com.spiderbiggen.tazza.design.components.StatusPill
import com.spiderbiggen.tazza.design.components.TazzaEditButton
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.presentation.bags.BeanRoast
import com.spiderbiggen.tazza.presentation.beans.originText
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.components.RowTitle
import com.spiderbiggen.tazza.presentation.navigation.BeanDetailKey
import com.spiderbiggen.tazza.presentation.navigation.markShown
import com.spiderbiggen.tazza.presentation.photos.BeanPicture
import com.spiderbiggen.tazza.presentation.photos.RoasterLogo
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.add_bag
import com.spiderbiggen.tazza.presentation.resources.catalog_add
import com.spiderbiggen.tazza.presentation.resources.catalog_add_name
import com.spiderbiggen.tazza.presentation.resources.catalog_edit_name
import com.spiderbiggen.tazza.presentation.resources.catalog_in_bags
import org.jetbrains.compose.resources.stringResource

/** A bean, with the offer to add a bag of it unless the user has an open one. */
@Composable
internal fun CatalogBeanRow(row: CatalogBean, actions: CatalogActions) {
    val bean = row.item.bean
    CatalogRow(
        name = bean.name,
        modifier =
            Modifier.markShown(BeanDetailKey(bean.id.value)).clickable {
                actions.onBeanClick(bean.id)
            },
        facts = {
            val source = listOfNotNull(row.item.roasterName, bean.originText())
            if (source.isNotEmpty()) Muted(source.joinToString(" \u00B7 "))
            if (bean.flavorNotes.isNotEmpty()) Muted(bean.flavorNotes.joinToString(", "))
            BeanRoast(bean)
        },
        picture = { BeanPicture(bean) },
    ) {
        if (row.isInBags) StatusPill(stringResource(Res.string.catalog_in_bags), PillTone.Ok)
        else {
            actions.onAddBag?.let { onAddBag ->
                AddButton(stringResource(Res.string.add_bag), bean.name) { onAddBag(bean.id) }
            }
        }
    }
}

/** A roaster, which leads to its beans. [onEdit] is null when the user may not change it. */
@Composable
internal fun CatalogRoasterRow(roaster: Roaster, onClick: () -> Unit, onEdit: (() -> Unit)?) {
    CatalogRow(
        name = roaster.name,
        modifier = Modifier.clickable(onClick = onClick),
        facts = { roaster.country?.let { Muted(it) } },
        picture = { roaster.logo?.let { RoasterLogo(it) } },
    ) {
        if (onEdit != null) EditButton(roaster.name, onEdit)
    }
}

/**
 * A grinder or brewer with its [facts], and the offer to add it to the user's own. [onEdit] is null
 * when the user may not change it.
 */
@Composable
internal fun CatalogGearRow(
    name: String,
    facts: String,
    onAdd: (() -> Unit)?,
    onEdit: (() -> Unit)?,
) {
    CatalogRow(name = name, facts = { Muted(facts) }) {
        if (onEdit != null) EditButton(name, onEdit)
        if (onAdd != null) AddButton(stringResource(Res.string.catalog_add), name, onAdd)
    }
}

/** The [name] and [facts] of something, with a [picture] before and an [action] after them. */
@Composable
internal fun CatalogRow(
    name: String,
    facts: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    picture: @Composable () -> Unit = {},
    action: @Composable () -> Unit = {},
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = TazzaTheme.spacing.lg, vertical = TazzaTheme.spacing.md),
        horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        picture()
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.xs),
        ) {
            RowTitle(name)
            facts()
        }
        action()
    }
}

@Composable
private fun EditButton(name: String, onClick: () -> Unit) {
    TazzaEditButton(onClick, stringResource(Res.string.catalog_edit_name, name))
}

/** Every row has one, so screen readers also hear the [name] of what is added. */
@Composable
private fun AddButton(label: String, name: String, onClick: () -> Unit) {
    val description = stringResource(Res.string.catalog_add_name, label, name)
    FilledTonalButton(onClick, Modifier.semantics { contentDescription = description }) {
        Text(label)
    }
}
