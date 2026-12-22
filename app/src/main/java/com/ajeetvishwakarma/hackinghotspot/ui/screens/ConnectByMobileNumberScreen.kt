package com.ajeetvishwakarma.hackinghotspot.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.telephony.PhoneNumberUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun ConnectByMobileNumberScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var phoneNumber by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var showConsentInfo by remember { mutableStateOf(false) }
    val normalizedNumber = phoneNumber.filter { it.isDigit() || it == '+' }
    val digitCount = normalizedNumber.count { it.isDigit() }
    val validNumber = digitCount in 7..15 &&
        normalizedNumber.count { it == '+' } <= 1 &&
        (!normalizedNumber.contains('+') || normalizedNumber.startsWith('+')) &&
        PhoneNumberUtils.isGlobalPhoneNumber(normalizedNumber)

    if (showConsentInfo) {
        AlertDialog(
            onDismissRequest = { showConsentInfo = false },
            title = { Text("Consent is required") },
            text = {
                Text(
                    "This opens your SMS app with an invitation draft. Sending the message does not verify ownership or link a device. The recipient must install the companion app when it is released and explicitly approve pairing. No device information is exposed by entering a number.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConsentInfo = false
                        val invitation =
                            "I'd like to invite you to pair with me on Hacking Hotspot. " +
                            "Please install Hacking Hotspot Companion when it becomes " +
                            "available and approve pairing there. No information is shared unless " +
                                "you explicitly consent. This invitation does not grant remote access."
                        try {
                            val intent = Intent(
                                Intent.ACTION_SENDTO,
                                Uri.fromParts("smsto", normalizedNumber, null),
                            ).putExtra("sms_body", invitation)
                            context.startActivity(intent)
                            statusMessage =
                                "SMS draft opened. No device is linked or verified; companion approval and a secure pairing service are still required."
                        } catch (_: ActivityNotFoundException) {
                            statusMessage = "No SMS app is available to prepare the invitation."
                        }
                    },
                ) { Text("Open SMS draft") }
            },
            dismissButton = {
                TextButton(onClick = { showConsentInfo = false }) { Text("Cancel") }
            },
        )
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "Back to devices")
            }
            Text(
                text = "Connect by mobile number",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { input ->
                        phoneNumber = input.filter {
                            it.isDigit() || it == '+' || it == ' ' || it == '-' ||
                                it == '(' || it == ')'
                        }.take(24)
                        statusMessage = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Mobile number") },
                    placeholder = { Text("+1 555 010 1234") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    supportingText = {
                        Text("Use the country code. The number is not saved by this app.")
                    },
                )
                Button(
                    onClick = { showConsentInfo = true },
                    enabled = validNumber,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Outlined.Sms, contentDescription = null)
                    Text("Prepare invitation", modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            ),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                    Text("Pairing is not configured yet", fontWeight = FontWeight.SemiBold)
                }
                Text(
                    text = "This project has no companion app or authenticated pairing backend. The SMS invitation is only a user-reviewed draft. It cannot verify a number, authorize a device, or enable remote access.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        statusMessage?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(2.dp))
    }
}
