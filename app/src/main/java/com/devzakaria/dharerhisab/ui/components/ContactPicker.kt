package com.devzakaria.dharerhisab.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.devzakaria.dharerhisab.R

/** Name and number of one contact the user picked themselves. */
data class PickedContact(val name: String, val phone: String?)

/**
 * Opens the phone's own contact picker for contacts that have a phone number.
 *
 * No READ_CONTACTS permission is needed: the picker grants access to the one row the user chose,
 * and only its display name and number are read. Nothing else in the address book is visible.
 */
@Composable
fun rememberContactPicker(onPicked: (PickedContact) -> Unit): () -> Unit {
    val context = LocalContext.current
    val latest by rememberUpdatedState(onPicked)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data ?: return@rememberLauncherForActivityResult
        readPickedContact(context, uri)?.let(latest)
    }
    return remember(launcher, context) {
        {
            val intent = Intent(Intent.ACTION_PICK).setType(Phone.CONTENT_TYPE)
            try {
                launcher.launch(intent)
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, R.string.contact_picker_unavailable, Toast.LENGTH_SHORT).show()
            }
        }
    }
}

private fun readPickedContact(context: Context, uri: Uri): PickedContact? = runCatching {
    context.contentResolver.query(uri, arrayOf(Phone.DISPLAY_NAME, Phone.NUMBER), null, null, null)?.use { c ->
        if (!c.moveToFirst()) return@use null
        val name = c.getString(0)?.trim().orEmpty()
        val number = c.getString(1)?.trim()?.takeIf { it.isNotEmpty() }
        when {
            name.isNotEmpty() -> PickedContact(name, number)
            number != null -> PickedContact(number, number)
            else -> null
        }
    }
}.getOrNull()

@Composable
fun PickContactButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick = onClick, modifier = modifier.testTag("pick-contact")) {
        Icon(Icons.Filled.Contacts, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.action_pick_contact))
    }
}
