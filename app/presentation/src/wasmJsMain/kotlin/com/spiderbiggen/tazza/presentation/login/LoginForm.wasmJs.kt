package com.spiderbiggen.tazza.presentation.login

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.HtmlElementView
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.password
import com.spiderbiggen.tazza.presentation.resources.username
import kotlinx.browser.document
import kotlinx.browser.window
import org.jetbrains.compose.resources.stringResource
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLElement
import org.w3c.dom.HTMLFormElement
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.HTMLLabelElement

/** Two inputs of 56 px with 24 px between them, and 8 px above and below for the labels. */
private val FORM_HEIGHT = 152.dp

/**
 * Looks like a `TazzaTextField`, also when the browser marks a field that it filled in. In the form
 * itself, because Compose may put it in a shadow root. The page itself loads the font.
 */
private const val LOGIN_STYLE =
    """
    .login { box-sizing: border-box; margin: 0; padding: 8px 0; height: 100%; display: flex;
        flex-direction: column; justify-content: space-between;
        font: 16px Nunito, system-ui, sans-serif; }
    .login label { position: relative; display: block; }
    .login span { position: absolute; top: -8px; left: 12px; padding: 0 4px; font-size: 12px;
        line-height: 16px; color: var(--label); background: var(--background); }
    .login input { box-sizing: border-box; width: 100%; height: 56px; margin: 0; padding: 0 16px;
        font: inherit; color: var(--text); caret-color: var(--focus);
        background: var(--background); border: 1px solid var(--border); border-radius: 12px;
        outline: none; }
    .login input:focus { border: 2px solid var(--focus); padding: 0 15px; }
    .login label:focus-within span { color: var(--focus); }
    .login input:autofill { -webkit-text-fill-color: var(--text);
        box-shadow: inset 0 0 0 56px var(--background); }
    .login button { position: absolute; width: 1px; height: 1px; padding: 0; border: 0;
        opacity: 0; pointer-events: none; }
    """

@Composable
internal actual fun rememberLoginForm(
    username: TextFieldState,
    password: TextFieldState,
    onSubmit: () -> Unit,
): LoginForm {
    val currentOnSubmit by rememberUpdatedState(onSubmit)
    return remember(username, password) {
        HtmlLoginForm(username, password) { currentOnSubmit() }
    }
}

/** A real HTML form above the canvas: password managers do not see what Compose draws. */
private class HtmlLoginForm(
    username: TextFieldState,
    password: TextFieldState,
    onSubmit: () -> Unit,
) : LoginForm {
    private val username = LoginInput("username", "text", "username", username)
    private val password = LoginInput("password", "password", "current-password", password)

    /** Not seen, because Compose draws the button. Without it Enter does not submit the form. */
    private val button =
        (document.createElement("button") as HTMLButtonElement).apply {
            type = "submit"
            tabIndex = -1
            setAttribute("aria-hidden", "true")
        }

    private val element =
        (document.createElement("form") as HTMLFormElement).apply {
            className = "login"
            // Never sent, but the default would put the password in the address.
            method = "post"
            val style = document.createElement("style") as HTMLElement
            style.textContent = LOGIN_STYLE
            append(
                style,
                this@HtmlLoginForm.username.element,
                this@HtmlLoginForm.password.element,
                button,
            )
            addEventListener("submit") {
                it.preventDefault()
                onSubmit()
            }
        }

    override fun submit() = button.click()

    @Composable
    override fun Fields() {
        val usernameLabel = stringResource(Res.string.username)
        val passwordLabel = stringResource(Res.string.password)
        val colors = MaterialTheme.colorScheme
        val density = LocalDensity.current
        val pixelRatio = window.devicePixelRatio.toFloat()
        // As large as what Compose draws around it. The view itself is placed in pixels of the
        // page.
        val scale = density.density / pixelRatio
        CompositionLocalProvider(LocalDensity provides Density(pixelRatio, density.fontScale)) {
            HtmlElementView(
                factory = { element },
                modifier = Modifier.fillMaxWidth().height(FORM_HEIGHT * scale),
                update = {
                    username.setLabel(usernameLabel)
                    password.setLabel(passwordLabel)
                    it.style.setProperty("zoom", "$scale")
                    it.setColor("--text", colors.onSurface)
                    it.setColor("--label", colors.onSurfaceVariant)
                    it.setColor("--border", colors.outline)
                    it.setColor("--focus", colors.primary)
                    it.setColor("--background", colors.surface)
                },
            )
        }
        // The view model empties the password after a wrong one.
        LaunchedEffect(this) { username.follow() }
        LaunchedEffect(this) { password.follow() }
    }
}

/** An input with its label, which has the same text as [state]. */
private class LoginInput(
    name: String,
    type: String,
    autocomplete: String,
    private val state: TextFieldState,
) {
    private val label = document.createElement("span") as HTMLElement
    private val input =
        (document.createElement("input") as HTMLInputElement).also {
            it.id = "login-$name"
            it.name = name
            it.type = type
            it.setAttribute("autocomplete", autocomplete)
            it.setAttribute("autocapitalize", "none")
            it.setAttribute("spellcheck", "false")
            it.value = state.text.toString()
            // Some password managers only send the second one.
            for (event in listOf("input", "change")) {
                it.addEventListener(event) { _ -> state.setTextAndPlaceCursorAtEnd(it.value) }
            }
        }

    val element =
        (document.createElement("label") as HTMLLabelElement).apply { append(label, input) }

    fun setLabel(text: String) {
        label.textContent = text
    }

    suspend fun follow() {
        snapshotFlow { state.text.toString() }.collect { if (input.value != it) input.value = it }
    }
}

private fun HTMLElement.setColor(name: String, color: Color) {
    val rgb = color.toArgb() and 0xFFFFFF
    style.setProperty(name, "#" + rgb.toString(radix = 16).padStart(length = 6, padChar = '0'))
}
