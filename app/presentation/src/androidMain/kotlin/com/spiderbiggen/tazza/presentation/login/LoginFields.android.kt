package com.spiderbiggen.tazza.presentation.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaPasswordField
import com.spiderbiggen.tazza.design.components.TazzaTextField
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.password
import com.spiderbiggen.tazza.presentation.resources.username
import org.jetbrains.compose.resources.stringResource

@Composable
internal actual fun LoginFields(
    username: TextFieldState,
    password: TextFieldState,
    onSubmit: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.lg)) {
        TazzaTextField(
            state = username,
            label = stringResource(Res.string.username),
            modifier = Modifier.fillMaxWidth().semantics { contentType = ContentType.Username },
            keyboardOptions =
                KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Next),
        )
        TazzaPasswordField(
            state = password,
            label = stringResource(Res.string.password),
            onDone = onSubmit,
        )
    }
}
