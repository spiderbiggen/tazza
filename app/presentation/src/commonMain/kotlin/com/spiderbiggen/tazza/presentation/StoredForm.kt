package com.spiderbiggen.tazza.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

/** The text fields of a form. They hold what is being typed. */
internal interface FormTexts<F> {
    /** The [form] with the texts that are in the fields now. */
    fun copyInto(form: F): F

    /** Puts the texts of [form] in the fields. A field that has its text keeps its cursor. */
    fun show(form: F)
}

/**
 * What the user entered in a form, and what the form started from. Both survive the system ending
 * the app.
 */
internal class EnteredValues<F : Any>(
    private val savedState: SavedStateHandle,
    private val serializer: KSerializer<F>,
) {
    /** What was kept last, or null when nothing was. */
    var kept: F? = load(FORM)
        private set

    private var start: F? = load(START)

    fun keep(entered: F) {
        kept = entered
        store(FORM, entered)
    }

    /** Remembers that the form was filled in with these [values], and not by the user. */
    fun startFrom(values: F) {
        keep(values)
        start = values
        store(START, values)
    }

    /** Whether a form with these [values] can take over newer ones, because it was not changed. */
    fun isUntouched(values: F?): Boolean = if (start == null) kept == null else values == start

    private fun load(key: String): F? =
        savedState.get<String>(key)?.let { Json.decodeFromString(serializer, it) }

    private fun store(key: String, value: F) =
        savedState.set(key, Json.encodeToString(serializer, value))

    private companion object {
        const val FORM = "form"
        const val START = "start"
    }
}

/** A form that is [initial] at first and whose typing is in the [texts]. */
internal class StoredForm<F : Any>(
    private val entered: EnteredValues<F>,
    private val texts: FormTexts<F>,
    initial: F,
) {
    private val mutableForm = MutableStateFlow(entered.kept ?: initial)
    val form: StateFlow<F> = mutableForm.asStateFlow()

    init {
        texts.show(form.value)
    }

    /** The form with what is typed now. */
    fun current(): F = texts.copyInto(form.value)

    /** Shows and keeps the [changed] form. */
    fun keep(changed: F) {
        texts.show(changed)
        entered.keep(changed)
        mutableForm.value = changed
    }

    /** Takes over the [stored] values, unless the user changed something in the form. */
    fun follow(stored: F) {
        if (!entered.isUntouched(current())) return
        texts.show(stored)
        // As the fields give it, or it would look like a change.
        val shown = texts.copyInto(stored)
        entered.startFrom(shown)
        mutableForm.value = shown
    }
}

/**
 * Gives each value of [stored] to [show], but not once something is sent: what is stored then is
 * what the user sees.
 */
internal fun <T> ViewModel.follow(
    stored: Flow<T>,
    status: Flow<SendStatus>,
    show: (T) -> Unit,
) {
    viewModelScope.launch {
        combine(stored, status, ::Pair).collect { (value, sent) ->
            if (sent.allowsEdit()) show(value)
        }
    }
}
