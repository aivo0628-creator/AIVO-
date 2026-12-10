package com.aivo.app.navigation

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.aivo.shared.navigation.AivoCoordinates
import com.aivo.shared.navigation.AivoLocationAccessPolicy
import com.aivo.shared.navigation.AivoLocationGrant
import com.aivo.shared.navigation.AivoLocationSource
import java.util.Locale

@Composable
fun AivoNavigationCard() {
    val context = LocalContext.current
    var locationEnabled by remember { mutableStateOf(false) }
    var locationStatus by remember { mutableStateOf("Location is off. Coordinates are not collected.") }
    var originLatitude by remember { mutableStateOf("") }
    var originLongitude by remember { mutableStateOf("") }
    var destinationLatitude by remember { mutableStateOf("") }
    var destinationLongitude by remember { mutableStateOf("") }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && locationEnabled) {
            val location = readForegroundLocation(context)
            if (location != null) {
                originLatitude = location.first.toString()
                originLongitude = location.second.toString()
                locationStatus = "Foreground location loaded for this session only."
            } else {
                locationStatus = "Permission granted; no last-known location is available. Enter an origin manually."
            }
        } else {
            locationEnabled = false
            locationStatus = "Location permission was not granted. Location remains off."
        }
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Navigation and location", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Allow location in this session")
                Switch(
                    checked = locationEnabled,
                    onCheckedChange = { enabled ->
                        locationEnabled = enabled
                        if (!enabled) {
                            originLatitude = ""
                            originLongitude = ""
                            locationStatus = "Location disabled. Session coordinates cleared."
                        } else {
                            locationStatus = "Choose device location or enter coordinates manually."
                        }
                    }
                )
            }
            Text(locationStatus, style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = {
                    if (!locationEnabled) {
                        locationStatus = "Enable location access first."
                    } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    ) {
                        val location = readForegroundLocation(context)
                        if (location != null) {
                            originLatitude = location.first.toString()
                            originLongitude = location.second.toString()
                            locationStatus = "Foreground location loaded for this session only."
                        } else {
                            locationStatus = "No last-known location. Enter an origin manually."
                        }
                    } else {
                        permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    }
                },
                enabled = locationEnabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Use current foreground location")
            }
            Text("Origin coordinates", style = MaterialTheme.typography.labelLarge)
            CoordinateFields(originLatitude, { originLatitude = it }, originLongitude, { originLongitude = it })
            Text("Destination coordinates", style = MaterialTheme.typography.labelLarge)
            CoordinateFields(destinationLatitude, { destinationLatitude = it }, destinationLongitude, { destinationLongitude = it })
            Button(
                onClick = {
                    val intent = directionsIntent(
                        originLatitude, originLongitude,
                        destinationLatitude, destinationLongitude
                    )
                    if (intent == null) {
                        locationStatus = "Enter valid latitude and longitude values for both points."
                    } else {
                        runCatching { context.startActivity(intent) }
                            .onFailure { locationStatus = "No compatible map application is available." }
                    }
                },
                enabled = locationEnabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Open directions in a map app")
            }
            Text(
                "AIVO does not store or upload coordinates. Device location is requested only after your tap and is read while the app is in the foreground. Directions open an installed map app.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun CoordinateFields(
    latitude: String,
    onLatitudeChange: (String) -> Unit,
    longitude: String,
    onLongitudeChange: (String) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = latitude,
            onValueChange = onLatitudeChange,
            label = { Text("Latitude") },
            modifier = Modifier.weight(1f),
            singleLine = true
        )
        OutlinedTextField(
            value = longitude,
            onValueChange = onLongitudeChange,
            label = { Text("Longitude") },
            modifier = Modifier.weight(1f),
            singleLine = true
        )
    }
}

private fun readForegroundLocation(context: Context): Pair<Double, Double>? {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    if (!fine && !coarse) return null
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    return runCatching {
        val providers = manager.getProviders(true)
        providers.asSequence()
            .mapNotNull { provider -> manager.getLastKnownLocation(provider) }
            .maxByOrNull { it.time }
            ?.let { it.latitude to it.longitude }
    }.getOrNull()
}

private fun directionsIntent(
    originLat: String,
    originLon: String,
    destinationLat: String,
    destinationLon: String
): Intent? {
    val origin = runCatching { AivoCoordinates(originLat.toDouble(), originLon.toDouble()) }.getOrNull() ?: return null
    val destination = runCatching { AivoCoordinates(destinationLat.toDouble(), destinationLon.toDouble()) }.getOrNull() ?: return null
    if (origin == destination) return null
    val query = String.format(Locale.US, "%f,%f", destination.latitude, destination.longitude)
    return Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$query")).apply {
        setPackage(null)
    }
}
