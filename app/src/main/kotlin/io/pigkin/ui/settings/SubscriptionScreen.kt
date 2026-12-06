package io.pigkin.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.pigkin.R
import io.pigkin.appGraph
import io.pigkin.data.AccountRepository
import io.pigkin.host.HostRejected
import io.pigkin.ui.auth.LoginSheet
import io.pigkin.ui.auth.ProviderLogo
import io.pigkin.ui.components.DialogConfirm
import io.pigkin.ui.components.PigkinDialog
import io.pigkin.ui.components.SimmeringPot
import io.pigkin.ui.components.SnackbarStackState
import io.pigkin.ui.components.StatusDot
import io.pigkin.ui.theme.PigkinTokens
import io.pigkin.ui.theme.pigkinColors
import java.io.IOException
import kotlinx.coroutines.launch

/**
 * One provider Pi ships: its sign-in state, which of its models show and their settings, and
 * sign-out (or, for an API key, removing the key). Model edits stay a draft until Save; [onBack]
 * asks first when there are unsaved edits.
 */
@Composable
internal fun SubscriptionScreen(form: SubscriptionForm, openModels: Boolean, onBack: () -> Unit) {
  val accounts = LocalContext.current.appGraph.accountRepository
  val status by accounts.status.collectAsStateWithLifecycle()
  val refreshError by accounts.refreshError.collectAsStateWithLifecycle()
  val snackbar = remember { SnackbarStackState() }
  val scope = rememberCoroutineScope()
  var busy by remember { mutableStateOf(false) }
  var signingIn by rememberSaveable { mutableStateOf(false) }
  var confirmDiscard by remember { mutableStateOf(false) }
  var pendingSignOut by remember { mutableStateOf(false) }
  var modelPageKey by rememberSaveable { mutableStateOf(if (openModels) "add" else null) }
  val failed = stringResource(R.string.provider_failed)
  val id = form.providerId
  val name = subscriptions.firstOrNull { it.id == id }?.let { stringResource(it.title) } ?: id
  val signedIn = status?.isSignedIn(id)
  // Reads Pi's files afresh, so changes made outside Pigkin (for example by the agent) show here.
  LaunchedEffect(form) { accounts.refresh() }
  LaunchedEffect(status) { status?.builtin?.firstOrNull { it.id == id }?.let(form::prefill) }
  BackHandler(enabled = form.dirty && modelPageKey == null) { confirmDiscard = true }
  val selection = rememberModelSelection()
  // Editing a model stays on this page: another destination would put it three levels below the main screen.
  val page = modelPageKey.toModelPage()
  if (page != null) {
    ModelPageScreen(page, form) { modelPageKey = null }
    return
  }
  val signOut = rememberSignOut(accounts, id, failed, snackbar, onBack) { busy = it }
  // Signing out also leaves, so it needs the same unsaved-edits question as Back, before the logout.
  val requestSignOut = { askBeforeSignOut(form.dirty, signOut, { pendingSignOut = it }, { confirmDiscard = it }) }
  SettingsPage(
    title = name,
    onBack = { if (form.dirty) confirmDiscard = true else onBack() },
    snackbar = snackbar,
    topBar = if (selection.active) ({ ModelSelectionBar(selection, form) }) else null,
  ) {
    SubscriptionHeader(id, loading = busy || (signedIn == null && refreshError == null), signedIn) { signingIn = true }
    if (signedIn == true) {
      SubscriptionModels(
        form = form,
        selection = selection,
        busy = busy,
        onSave = { scope.launch { if (form.save(accounts, failed)) onBack() } },
        onSignOut = requestSignOut,
        onAddModels = { modelPageKey = ModelPage.Add.toSavedKey() },
        onOpenModel = { modelPageKey = ModelPage.Edit(it).toSavedKey() },
      )
    }
    listOfNotNull(status?.settingsError?.localized(), status?.modelsError?.localized(), refreshError).forEach {
      SettingsCaption(text = it, color = pigkinColors.destructive)
    }
  }
  SubscriptionOverlays(
    signingIn,
    confirmDiscard,
    id,
    onDismissSignIn = { signingIn = false },
    onDiscard = { discardEdits(pendingSignOut, onBack, signOut, { confirmDiscard = it }, { pendingSignOut = it }) },
    onDismissDiscard = {
      confirmDiscard = false
      pendingSignOut = false
    },
  )
}

/** Asks before sign-out throws the draft away, then signs out. */
private fun askBeforeSignOut(
  dirty: Boolean,
  onSignOut: () -> Unit,
  setPendingSignOut: (Boolean) -> Unit,
  setConfirmDiscard: (Boolean) -> Unit,
) {
  if (dirty) {
    setPendingSignOut(true)
    setConfirmDiscard(true)
  } else {
    onSignOut()
  }
}

/** What the discard dialog does: sign out when a sign-out was pending, otherwise go back. */
private fun discardEdits(
  pendingSignOut: Boolean,
  onBack: () -> Unit,
  onSignOut: () -> Unit,
  setConfirmDiscard: (Boolean) -> Unit,
  setPendingSignOut: (Boolean) -> Unit,
) {
  setConfirmDiscard(false)
  if (pendingSignOut) {
    setPendingSignOut(false)
    onSignOut()
  } else {
    onBack()
  }
}

/** Signs out, showing the provider's own error on the page when it fails. */
@Composable
private fun rememberSignOut(
  accounts: io.pigkin.data.AccountRepository,
  id: String,
  failed: String,
  snackbar: SnackbarStackState,
  onBack: () -> Unit,
  onBusy: (Boolean) -> Unit,
): () -> Unit {
  val scope = rememberCoroutineScope()
  return {
    onBusy(true)
    scope.launch {
      val error = signOut(accounts, id, failed)
      onBusy(false)
      if (error == null) onBack() else snackbar.show(error)
    }
  }
}

/** The sign-in sheet and the unsaved-edits question over the subscription page. */
@Composable
private fun SubscriptionOverlays(
  signingIn: Boolean,
  confirmDiscard: Boolean,
  id: String,
  onDismissSignIn: () -> Unit,
  onDiscard: () -> Unit,
  onDismissDiscard: () -> Unit,
) {
  if (signingIn) LoginSheet(providerId = id, onDismiss = onDismissSignIn)
  if (confirmDiscard) DiscardDialog(onDiscard = onDiscard, onDismiss = onDismissDiscard)
}

/** The provider's logo and name, with its sign-in state. */
@Composable
private fun SubscriptionHeader(id: String, loading: Boolean, signedIn: Boolean?, onSignIn: () -> Unit) {
  val subscription = subscriptions.firstOrNull { it.id == id }
  SettingsSection(title = null) {
    SettingsRow(
      title = subscription?.let { stringResource(it.title) } ?: id,
      subtitle = subscription?.let { stringResource(it.subtitle) },
      leading = { ProviderLogo(id) },
    ) {
      SubscriptionStatus(loading, signedIn, usesApiKey = subscription?.usesApiKey == true, onSignIn)
    }
  }
}

/** A signed-in provider's models, Save, and sign-out, which [onSignOut] runs once confirmed. */
@Composable
private fun SubscriptionModels(
  form: SubscriptionForm,
  selection: ModelSelection,
  busy: Boolean,
  onSave: () -> Unit,
  onSignOut: () -> Unit,
  onAddModels: () -> Unit,
  onOpenModel: (modelId: String) -> Unit,
) {
  val subscription = subscriptions.firstOrNull { it.id == form.providerId }
  val name = subscription?.let { stringResource(it.title) } ?: form.providerId
  val usesApiKey = subscription?.usesApiKey == true
  var confirmSignOut by remember { mutableStateOf(false) }
  ModelsSection(
    draft = form,
    selection = selection,
    emptyText = stringResource(R.string.subscription_models_empty),
    onAddModels = onAddModels,
    onOpenModel = onOpenModel,
  )
  form.formError?.let { SettingsCaption(text = it, color = pigkinColors.destructive) }
  SettingsSaveButton(
    label = stringResource(R.string.provider_save),
    saving = form.saving,
    enabled = form.canSave,
    onClick = onSave,
  )
  SettingsSection(title = null) {
    SettingsRow(
      title = stringResource(if (usesApiKey) R.string.settings_remove_key else R.string.settings_sign_out),
      titleColor = pigkinColors.destructive,
      enabled = !busy,
      onClick = { confirmSignOut = true },
    )
  }
  if (confirmSignOut) {
    SignOutDialog(
      name = name,
      usesApiKey = usesApiKey,
      onConfirm = {
        confirmSignOut = false
        onSignOut()
      },
      onDismiss = { confirmSignOut = false },
    )
  }
}

/** Asks before signing out of [name], or for an API-key provider, before removing its key. */
@Composable
private fun SignOutDialog(name: String, usesApiKey: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
  val title = if (usesApiKey) R.string.settings_remove_key_title else R.string.settings_sign_out_title
  val text = if (usesApiKey) R.string.settings_remove_key_text else R.string.settings_sign_out_text
  val action = if (usesApiKey) R.string.settings_remove_key else R.string.settings_sign_out
  PigkinDialog(
    title = stringResource(title, name),
    text = stringResource(text),
    icon = if (usesApiKey) R.drawable.ic_lucide_trash_2 else R.drawable.ic_lucide_log_out,
    confirm = DialogConfirm(stringResource(action), onConfirm, destructive = true),
    dismissLabel = stringResource(R.string.provider_cancel),
    onDismiss = onDismiss,
  )
}

/** Null once signed out, else why it failed. */
private suspend fun signOut(accounts: AccountRepository, id: String, fallbackError: String): String? = try {
  accounts.logout(id)
  null
} catch (failure: IOException) {
  failure.message ?: fallbackError
} catch (rejected: HostRejected) {
  rejected.error
}

/**
 * The loading pot while [loading], the signed-in badge, or a sign-in button; nothing when status is
 * unknown. An API-key provider shows its key as saved and offers to add one instead.
 */
@Composable
private fun SubscriptionStatus(loading: Boolean, signedIn: Boolean?, usesApiKey: Boolean, onSignIn: () -> Unit) {
  val signedInLabel = stringResource(if (usesApiKey) R.string.settings_key_saved else R.string.settings_signed_in)
  val signInLabel = stringResource(if (usesApiKey) R.string.settings_add_key else R.string.settings_sign_in)
  when {
    loading -> SimmeringPot()
    signedIn == true -> SignedInBadge(signedInLabel)
    signedIn == false -> SmallButton(label = signInLabel, onClick = onSignIn)
  }
}

@Composable
private fun SignedInBadge(label: String) {
  val colors = pigkinColors
  Row(
    modifier = Modifier
      .clip(CircleShape)
      .background(colors.surface2)
      .border(PigkinTokens.hairline, colors.border, CircleShape)
      .padding(horizontal = PigkinTokens.Spacing.s8, vertical = PigkinTokens.Spacing.s4),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(PigkinTokens.Spacing.s6),
  ) {
    StatusDot(color = colors.dotSuccess)
    Text(
      text = label,
      color = colors.foreground,
      fontSize = PigkinTokens.FontSize.sm,
      fontWeight = FontWeight.SemiBold,
    )
  }
}
