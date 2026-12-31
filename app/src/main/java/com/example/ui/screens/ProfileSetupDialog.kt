package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CLASSIC_MAPS
import com.example.data.CLASSIC_WEAPONS
import com.example.data.ERA_YEARS
import com.example.data.MediaUtils
import com.example.data.RANK_OPTIONS
import com.example.data.SERVER_REGIONS
import com.example.data.UserProfile
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.SelectablePill
import com.example.ui.components.esportsFieldColors
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.PulseRed
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.launch

@Composable
fun ProfileSetupDialog(
    existing: UserProfile?,
    defaultName: String,
    isBusy: Boolean,
    dismissible: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        ign: String,
        ffUid: String,
        bio: String,
        eraYear: String,
        server: String,
        favoriteMap: String,
        favoriteWeapon: String,
        rankPeak: String,
        photoData: String
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var ign by remember { mutableStateOf(existing?.ign ?: defaultName.take(20)) }
    var ffUid by remember { mutableStateOf(existing?.ffUid ?: "") }
    var bio by remember { mutableStateOf(existing?.bio ?: "") }
    var eraYear by remember { mutableStateOf(existing?.eraYear ?: "2018") }
    var server by remember { mutableStateOf(existing?.server ?: "IND") }
    var favMap by remember { mutableStateOf(existing?.favoriteMap ?: "Bermuda") }
    var favWeapon by remember { mutableStateOf(existing?.favoriteWeapon ?: "MP40") }
    var rankPeak by remember { mutableStateOf(existing?.rankPeak ?: "Heroic S1") }
    var photoData by remember { mutableStateOf(existing?.photoData ?: "") }
    var localError by remember { mutableStateOf<String?>(null) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                MediaUtils.encodeImageUriToDataUri(context, uri, isAvatar = true)
                    .onSuccess { photoData = it }
                    .onFailure { localError = "Could not load avatar image." }
            }
        }
    }

    Dialog(
        onDismissRequest = { if (dismissible) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            color = CarbonSurface,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (existing == null) "CREATE VETERAN PROFILE" else "EDIT PLAYER CARD",
                            style = MaterialTheme.typography.headlineMedium,
                            color = PureWhite
                        )
                        Text(
                            text = "Set your classic 2018–2022 identity for chat & leaderboards",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSteel
                        )
                    }
                    if (dismissible) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = "Close", tint = PureWhite)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Avatar picker row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable {
                        avatarPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                ) {
                    PlayerAvatar(
                        name = ign.ifBlank { "FF" },
                        photoData = photoData,
                        modifier = Modifier.size(64.dp),
                        borderColor = CrimsonRed
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AddAPhoto, contentDescription = "Pick avatar", tint = PulseRed, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("CHOOSE AVATAR PHOTO", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                        }
                        Text(
                            text = if (photoData.isNotBlank()) "Photo attached" else "Optional — uses Android Photo Picker",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSteel
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = ign,
                    onValueChange = { ign = it.take(24); localError = null },
                    label = { Text("In-Game Name (IGN) *") },
                    singleLine = true,
                    colors = esportsFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("profile_ign_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = ffUid,
                    onValueChange = { ffUid = it.filter { ch -> ch.isDigit() || ch.isLetter() }.take(15); localError = null },
                    label = { Text("Free Fire UID (5–15 chars) *") },
                    singleLine = true,
                    colors = esportsFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("profile_uid_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it.take(240) },
                    label = { Text("Veteran Bio / Squad Quote") },
                    colors = esportsFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )

                Spacer(modifier = Modifier.height(14.dp))
                Text("ERA YEAR JOINED", style = MaterialTheme.typography.labelMedium, color = MutedSteel)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ERA_YEARS.forEach { year ->
                        SelectablePill(year, selected = eraYear == year, onClick = { eraYear = year })
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("SERVER REGION", style = MaterialTheme.typography.labelMedium, color = MutedSteel)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SERVER_REGIONS.forEach { srv ->
                        SelectablePill(srv, selected = server == srv, onClick = { server = srv })
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("FAVORITE CLASSIC MAP", style = MaterialTheme.typography.labelMedium, color = MutedSteel)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CLASSIC_MAPS.forEach { map ->
                        SelectablePill(map, selected = favMap == map, onClick = { favMap = map })
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("SIGNATURE WEAPON", style = MaterialTheme.typography.labelMedium, color = MutedSteel)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CLASSIC_WEAPONS.forEach { gun ->
                        SelectablePill(gun, selected = favWeapon == gun, onClick = { favWeapon = gun })
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("PEAK RANK", style = MaterialTheme.typography.labelMedium, color = MutedSteel)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RANK_OPTIONS.forEach { rank ->
                        SelectablePill(rank, selected = rankPeak == rank, onClick = { rankPeak = rank })
                    }
                }

                if (!localError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(localError.orEmpty(), color = PulseRed, style = MaterialTheme.typography.bodySmall)
                }

                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = {
                        when {
                            ign.trim().length < 2 -> localError = "IGN must be at least 2 characters."
                            ffUid.trim().length < 5 -> localError = "Free Fire UID must be at least 5 characters."
                            else -> onSave(ign, ffUid, bio, eraYear, server, favMap, favWeapon, rankPeak, photoData)
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = PureWhite),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_profile_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = PureWhite, strokeWidth = 2.dp)
                    } else {
                        Text(
                            text = if (existing == null) "ENTER THE OLD ERA" else "SAVE PROFILE",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }
}
