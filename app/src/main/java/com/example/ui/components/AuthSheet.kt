package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.prefs.Session
import com.example.ui.theme.AccentCrimson
import com.example.ui.theme.AccentMint
import com.example.ui.theme.AccentPrimary
import com.example.ui.theme.CardStrokeSubtle
import com.example.ui.theme.GlassWhite5
import com.example.ui.theme.ScrimBlack
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceVariantDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.viewmodel.AuthUiState

/**
 * Sign in / sign up / account sheet.
 *
 * An account is optional throughout the app — it only adds cloud sync — so this
 * is a dismissible sheet rather than a gate in front of the content.
 */
@Composable
fun AuthSheet(
    state: AuthUiState,
    session: Session?,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String, String) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ScrimBlack)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(SurfaceDark)
                    // Swallow taps so they don't reach the dismiss handler behind.
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 24.dp, vertical = 24.dp)
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(TextTertiary.copy(alpha = 0.4f))
                )
                Spacer(Modifier.height(22.dp))

                if (session != null) {
                    SignedInContent(session = session, onSignOut = onSignOut, onDismiss = onDismiss)
                } else {
                    SignedOutContent(state = state, onSignIn = onSignIn, onSignUp = onSignUp)
                }
            }
        }
    }
}

@Composable
private fun SignedInContent(session: Session, onSignOut: () -> Unit, onDismiss: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(AccentPrimary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = session.displayName.take(1).uppercase().ifEmpty { "H" },
                style = MaterialTheme.typography.headlineMedium,
                color = AccentPrimary
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = session.displayName.ifEmpty { "Signed in" },
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
            Text(
                text = session.email,
                style = MaterialTheme.typography.bodySmall,
                color = TextTertiary
            )
        }
    }

    Spacer(Modifier.height(20.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(AccentMint.copy(alpha = 0.10f))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.CloudDone,
            contentDescription = null,
            tint = AccentMint,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = "Your vault syncs to the cloud. Ratings and progress follow you to any device.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }

    Spacer(Modifier.height(20.dp))

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SecondaryActionButton(
            label = "Sign out",
            icon = Icons.Rounded.Logout,
            onClick = { onSignOut(); onDismiss() },
            modifier = Modifier.weight(1f)
        )
        PrimaryActionButton(
            label = "Done",
            onClick = onDismiss,
            accent = AccentPrimary,
            modifier = Modifier.weight(1f)
        )
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun SignedOutContent(
    state: AuthUiState,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String, String) -> Unit
) {
    var isRegistering by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val submitting = state is AuthUiState.Submitting
    val canSubmit = email.isNotBlank() && password.length >= 8 && !submitting

    Text(
        text = if (isRegistering) "Create your vault" else "Welcome back",
        style = MaterialTheme.typography.displaySmall,
        color = TextPrimary
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = "Sync your watchlist, ratings and progress across devices. " +
            "Everything keeps working offline without an account.",
        style = MaterialTheme.typography.bodyMedium,
        color = TextTertiary
    )

    Spacer(Modifier.height(22.dp))

    if (isRegistering) {
        SheetField(
            value = displayName,
            onValueChange = { displayName = it },
            label = "Display name",
            keyboardType = KeyboardType.Text
        )
        Spacer(Modifier.height(12.dp))
    }

    SheetField(
        value = email,
        onValueChange = { email = it },
        label = "Email",
        keyboardType = KeyboardType.Email
    )
    Spacer(Modifier.height(12.dp))
    SheetField(
        value = password,
        onValueChange = { password = it },
        label = "Password (min 8 characters)",
        keyboardType = KeyboardType.Password,
        visualTransformation = if (passwordVisible) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        trailing = {
            Icon(
                imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff
                else Icons.Rounded.Visibility,
                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                tint = TextTertiary,
                modifier = Modifier
                    .size(20.dp)
                    .clickable { passwordVisible = !passwordVisible }
            )
        }
    )

    if (state is AuthUiState.Error) {
        Spacer(Modifier.height(12.dp))
        Text(
            text = state.message,
            style = MaterialTheme.typography.bodySmall,
            color = AccentCrimson
        )
    }

    Spacer(Modifier.height(20.dp))

    if (submitting) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = AccentPrimary, modifier = Modifier.size(26.dp))
        }
    } else {
        PrimaryActionButton(
            label = if (isRegistering) "Create account" else "Sign in",
            onClick = {
                if (isRegistering) onSignUp(email.trim(), password, displayName.trim())
                else onSignIn(email.trim(), password)
            },
            enabled = canSubmit,
            accent = AccentPrimary,
            modifier = Modifier.fillMaxWidth()
        )
    }

    Spacer(Modifier.height(14.dp))

    Text(
        text = if (isRegistering) {
            "Already have an account? Sign in"
        } else {
            "New here? Create an account"
        },
        style = MaterialTheme.typography.labelMedium,
        color = AccentPrimary,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { isRegistering = !isRegistering }
            .padding(vertical = 6.dp)
    )
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun SheetField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: @Composable (() -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.bodySmall) },
        singleLine = true,
        visualTransformation = visualTransformation,
        trailingIcon = trailing,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = ImeAction.Next
        ),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = SurfaceVariantDark,
            unfocusedContainerColor = GlassWhite5,
            focusedBorderColor = AccentPrimary,
            unfocusedBorderColor = CardStrokeSubtle,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            cursorColor = AccentPrimary,
            focusedLabelColor = AccentPrimary,
            unfocusedLabelColor = TextTertiary
        ),
        modifier = Modifier.fillMaxWidth()
    )
}
