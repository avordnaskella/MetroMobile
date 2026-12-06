package com.example.metroosmotr.presentation.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable

@Composable
fun metroTextFieldColors() =
    OutlinedTextFieldDefaults.colors(
        focusedContainerColor =
            MaterialTheme.colorScheme.surface,

        unfocusedContainerColor =
            MaterialTheme.colorScheme.surface,

        disabledContainerColor =
            MaterialTheme.colorScheme.surfaceVariant,

        focusedTextColor =
            MaterialTheme.colorScheme.onSurface,

        unfocusedTextColor =
            MaterialTheme.colorScheme.onSurface,

        disabledTextColor =
            MaterialTheme.colorScheme.onSurfaceVariant,

        focusedLabelColor =
            MaterialTheme.colorScheme.primary,

        unfocusedLabelColor =
            MaterialTheme.colorScheme.onSurfaceVariant,

        disabledLabelColor =
            MaterialTheme.colorScheme.onSurfaceVariant,

        focusedBorderColor =
            MaterialTheme.colorScheme.primary,

        unfocusedBorderColor =
            MaterialTheme.colorScheme.outline,

        disabledBorderColor =
            MaterialTheme.colorScheme.outline,

        focusedTrailingIconColor =
            MaterialTheme.colorScheme.primary,

        unfocusedTrailingIconColor =
            MaterialTheme.colorScheme.onSurfaceVariant,

        disabledTrailingIconColor =
            MaterialTheme.colorScheme.onSurfaceVariant,

        cursorColor =
            MaterialTheme.colorScheme.primary,

        errorBorderColor =
            MaterialTheme.colorScheme.error,

        errorLabelColor =
            MaterialTheme.colorScheme.error
    )