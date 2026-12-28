package moe.melody.music.ui.basic

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import io.github.suqi8.coui.kmp.basic.TextField
import io.github.suqi8.coui.kmp.basic.TextFieldMode

/** Focus and IME bridge for COUI [TextField]-based inputs. */
class NativeTextFieldHandle {
    internal var focusedFlag by mutableStateOf(false)
    internal var focusHook: (() -> Unit)? = null
    internal var blurHook: (() -> Unit)? = null
    internal var imeShowHook: (() -> Unit)? = null
    internal var imeHideHook: (() -> Unit)? = null

    val isFocused: Boolean get() = focusedFlag

    fun requestFocus() {
        focusHook?.invoke()
    }

    fun clearFocus() {
        blurHook?.invoke()
    }

    fun requestFocusAndShowIme() {
        focusHook?.invoke()
        imeShowHook?.invoke()
    }

    fun hideIme() {
        imeHideHook?.invoke()
        blurHook?.invoke()
    }
}

object SearchImeBridge {
    @Volatile
    var hide: (() -> Unit)? = null
}

@Composable
fun rememberNativeTextFieldHandle(): NativeTextFieldHandle = remember { NativeTextFieldHandle() }

@Composable
fun AutoFocusImeEffect(handle: NativeTextFieldHandle, active: Boolean) {
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        repeat(8) { attempt ->
            handle.requestFocusAndShowIme()
            kotlinx.coroutines.delay(if (attempt < 3) 80 else 160)
            if (attempt >= 3 && handle.isFocused) return@LaunchedEffect
        }
    }
}

@Composable
private fun rememberFieldHooks(handle: NativeTextFieldHandle?): Triple<Modifier, MutableInteractionSource, Boolean> {
    val focusRequester = remember { FocusRequester() }
    val interactionSource = remember { MutableInteractionSource() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val focused by interactionSource.collectIsFocusedAsState()

    DisposableEffect(handle, focusRequester, keyboard, focusManager) {
        if (handle != null) {
            handle.focusHook = { runCatching { focusRequester.requestFocus() } }
            handle.blurHook = { focusManager.clearFocus() }
            handle.imeShowHook = { keyboard?.show() }
            handle.imeHideHook = { keyboard?.hide() }
        }
        onDispose {
            if (handle != null) {
                handle.focusHook = null
                handle.blurHook = null
                handle.imeShowHook = null
                handle.imeHideHook = null
            }
        }
    }
    return Triple(Modifier.focusRequester(focusRequester), interactionSource, focused)
}

@Composable
fun NativeTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    hint: String = "",
    textStyle: TextStyle = TextStyle.Default,
    singleLine: Boolean = true,
    maxLines: Int = 1,
    maxLength: Int = Int.MAX_VALUE,
    textAlign: TextAlign = TextAlign.Start,
    enabled: Boolean = true,
    autoFocus: Boolean = false,
    handle: NativeTextFieldHandle? = null,
    onDone: (() -> Unit)? = null,
    password: Boolean = false,
    onFocusChanged: ((Boolean) -> Unit)? = null,
    bare: Boolean = false,
) {
    val (hookModifier, interactionSource, focused) = rememberFieldHooks(handle)
    val currentOnFocus by rememberUpdatedState(onFocusChanged)
    LaunchedEffect(focused) {
        handle?.focusedFlag = focused
        currentOnFocus?.invoke(focused)
    }
    LaunchedEffect(autoFocus, enabled) {
        if (autoFocus && enabled) {
            handle?.requestFocusAndShowIme()
        }
    }

    TextField(
        value = value,
        onValueChange = { newValue -> onValueChange(if (maxLength > 0) newValue.take(maxLength) else newValue) },
        modifier = modifier.then(hookModifier),
        interactionSource = interactionSource,
        textStyle = textStyle.copy(fontWeight = textStyle.fontWeight ?: FontWeight.Normal),
        label = if (bare) "" else hint,
        useLabelAsPlaceholder = true,
        enabled = enabled,
        singleLine = singleLine,
        maxLines = maxLines,
        backgroundMode = if (bare) TextFieldMode.None else TextFieldMode.Rectangle,
        showClearButton = false,
        showPasswordToggle = false,
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        minHeight = if (bare) 0.dp else 56.dp,
    )
}

@Composable
fun DialogTextField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = TextStyle.Default,
    handle: NativeTextFieldHandle? = null,
    singleLine: Boolean = true,
    maxLines: Int = 1,
    password: Boolean = false,
    onDone: (() -> Unit)? = null,
) {
    val (hookModifier, interactionSource, focused) = rememberFieldHooks(handle)
    LaunchedEffect(focused) {
        handle?.focusedFlag = focused
    }

    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.then(hookModifier),
        interactionSource = interactionSource,
        textStyle = textStyle.copy(fontWeight = FontWeight.Normal),
        label = hint,
        useLabelAsPlaceholder = true,
        singleLine = singleLine,
        maxLines = maxLines,
        backgroundMode = TextFieldMode.Line,
        showClearButton = true,
        showPasswordToggle = password,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
    )
}
