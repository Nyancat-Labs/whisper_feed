/*
 * This file is part of Whisper
 * Copyright (c) 2026   Whisper contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.saulhdev.feeder.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.saulhdev.feeder.R
import com.saulhdev.feeder.data.content.SyncAccount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.compose.getKoin

/** Something that has stopped working and only the reader can put right. A tap goes to where. */
@Composable
fun AttentionCard(title: String, body: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = MaterialTheme.shapes.large,
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Text(text = body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/**
 * "Sign in to your server again", while the sync server refuses the sign-in,
 * and nothing otherwise. In both feeds and on Settings: the account screen
 * said it to whoever happened to open it, so a sync that had stopped went
 * unnoticed for as long as nobody did (Szept 996).
 */
@Composable
fun NeedsSignInCard(modifier: Modifier = Modifier, onClick: () -> Unit) {
    val needed by rememberNeedsSignIn()
    if (needed) AttentionCard(
        title = stringResource(R.string.account_needs_sign_in_title),
        body = stringResource(R.string.account_needs_sign_in_body),
        modifier = modifier,
        onClick = onClick,
    )
}

/** Off the main thread: the account's first use opens what the Keystore has sealed. */
@Composable
private fun rememberNeedsSignIn(): State<Boolean> {
    val koin = getKoin()
    return produceState(false, koin) {
        withContext(Dispatchers.IO) { koin.get<SyncAccount>() }.needsSignIn.collect { value = it }
    }
}
