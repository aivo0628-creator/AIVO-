package com.aivo.app.weather

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import com.aivo.app.recovery.AivoSelfHealingRepository
import com.aivo.shared.recovery.AivoFailureCategory

@Composable
fun AivoWeatherCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var latitude by remember { mutableStateOf("") }
    var longitude by remember { mutableStateOf("") }
    var weather by remember { mutableStateOf<AivoWeatherSnapshot?>(null) }
    var loading by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Weather is not loaded. Choose coordinates or explicitly share your location.") }

    fun loadWeather(lat: Double, lon: Double) {
        loading = true
        status = "Loading current conditions and forecast…"
        scope.launch {
            try {
                weather = withContext(Dispatchers.IO) { AivoWeatherClient.fetch(lat, lon) }
                status = "Weather updated " + DateFormat.getTimeInstance(DateFormat.SHORT).format(Date()) + ". Location is not saved."
            } catch (error: Exception) {
                AivoSelfHealingRepository.recordAsync(context, AivoFailureCategory.NETWORK_UNAVAILABLE)
                status = error.message ?: "Weather is unavailable. Check your internet connection or try again."
            } finally {
                loading = false
            }
        }
    }

    fun loadDeviceLocation() {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val hasFine = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) {
            status = "Location permission is not granted. Use manual coordinates or tap Use my location."
            return
        }
        val location = try {
            manager.getProviders(true).asSequence().mapNotNull { provider ->
                @Suppress("MissingPermission")
                manager.getLastKnownLocation(provider)
            }.maxByOrNull { it.time }
        } catch (_: Exception) { null }
        if (location == null) {
            status = "No recent device location is available. Enter latitude and longitude manually."
        } else {
            latitude = String.format(Locale.ROOT, "%.5f", location.latitude)
            longitude = String.format(Locale.ROOT, "%.5f", location.longitude)
            loadWeather(location.latitude, location.longitude)
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) loadDeviceLocation()
        else status = "Location permission denied. Manual coordinates remain available."
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Weather & local information", style = MaterialTheme.typography.titleMedium)
            Text("Weather is provided by Open-Meteo. Location is requested only after you tap the location button and is not stored by AIVO.", style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(latitude, { latitude = it.take(16) }, modifier = Modifier.fillMaxWidth(), label = { Text("Latitude (-90 to 90)") }, singleLine = true)
            OutlinedTextField(longitude, { longitude = it.take(16) }, modifier = Modifier.fillMaxWidth(), label = { Text("Longitude (-180 to 180)") }, singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = !loading && latitude.toDoubleOrNull() != null && longitude.toDoubleOrNull() != null,
                    onClick = { loadWeather(latitude.toDouble(), longitude.toDouble()) }
                ) { Text("Get weather") }
                OutlinedButton(
                    enabled = !loading,
                    onClick = {
                        val granted = context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                            context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        if (granted) loadDeviceLocation()
                        else locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
                    }
                ) { Text("Use my location") }
            }
            weather?.let { snapshot ->
                Text("${snapshot.temperatureCelsius}°C · ${AivoWeatherClient.description(snapshot.weatherCode)}", style = MaterialTheme.typography.titleLarge)
                Text("Feels like ${snapshot.apparentTemperatureCelsius}°C · Humidity ${snapshot.humidityPercent}%", style = MaterialTheme.typography.bodyMedium)
                Text("3-day forecast", style = MaterialTheme.typography.titleSmall)
                snapshot.forecast.forEach { day ->
                    Text("${day.date}: ${day.minimumCelsius}°C – ${day.maximumCelsius}°C", style = MaterialTheme.typography.bodyMedium)
                }
            }
            Text("Local date and time: " + DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date()), style = MaterialTheme.typography.bodySmall)
            Text(status, style = MaterialTheme.typography.bodySmall)
        }
    }
}
