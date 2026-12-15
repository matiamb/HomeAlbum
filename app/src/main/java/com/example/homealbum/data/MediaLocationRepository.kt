package com.example.homealbum.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import com.example.homealbum.model.GeoCoordinates
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale
import kotlin.coroutines.resume

sealed interface LocationLookupResult {
    data class Resolved(val label: String) : LocationLookupResult
    data object NoGps : LocationLookupResult
    data object Unavailable : LocationLookupResult
}
interface MediaLocationRepository {
    suspend fun resolveLocation(uri: Uri, isVideo: Boolean): LocationLookupResult
}

class DefaultMediaLocationRepository (
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : MediaLocationRepository {
    override suspend fun resolveLocation(
        uri: Uri,
        isVideo: Boolean
    ): LocationLookupResult = withContext(ioDispatcher) {
        if (!hasMediaLocationPermission(context)) return@withContext LocationLookupResult.Unavailable

        val originalUri = resolveOriginalUri(uri)
        val extraction = if (isVideo) {
            extractVideoCoordinates(originalUri)
        } else {
            extractPhotoCoordinates(originalUri)
        }

        val coordinates = when (extraction) {
            is CoordinateExtraction.Found -> extraction.coordinates
            CoordinateExtraction.NoGps -> return@withContext LocationLookupResult.NoGps
            CoordinateExtraction.ReadError -> return@withContext LocationLookupResult.Unavailable
        }

        // Respect cancellation before doing a network Geocoder call (e.g. user swiped away).
        ensureActive()

        val label = reverseGeocodeCityCountry(coordinates)
            ?: return@withContext LocationLookupResult.Unavailable

        LocationLookupResult.Resolved(label)
    }
    private fun resolveOriginalUri(uri: Uri): Uri {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                MediaStore.setRequireOriginal(uri)
            } catch (_: UnsupportedOperationException) {
                uri
            } catch (_: SecurityException) {
                uri
            }
        } else {
            uri
        }
    }

    private fun extractPhotoCoordinates(uri: Uri): CoordinateExtraction {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return CoordinateExtraction.ReadError
            inputStream.use { stream ->
                val latLong = ExifInterface(stream).latLong
                    ?: return CoordinateExtraction.NoGps
                val coords = GeoCoordinates(latLong[0], latLong[1])
                if (coords.isValid()) {
                    CoordinateExtraction.Found(coords)
                } else {
                    CoordinateExtraction.NoGps
                }
            }
        } catch (_: IOException) {
            CoordinateExtraction.ReadError
        } catch (_: SecurityException) {
            CoordinateExtraction.ReadError
        } catch (_: UnsupportedOperationException) {
            CoordinateExtraction.ReadError
        }
    }

    private fun extractVideoCoordinates(uri: Uri): CoordinateExtraction {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val rawLocation = retriever.extractMetadata(
                MediaMetadataRetriever.METADATA_KEY_LOCATION
            )
            val coords = parseIso6709Location(rawLocation)
            if (coords != null) {
                CoordinateExtraction.Found(coords)
            } else {
                CoordinateExtraction.NoGps
            }
        } catch (_: RuntimeException) {
            CoordinateExtraction.ReadError
        } finally {
            // MediaMetadataRetriever only implements AutoCloseable on API 29+,
            // and this app has minSdk = 28, so we release it explicitly.
            retriever.release()
        }
    }

    private suspend fun reverseGeocodeCityCountry(coordinates: GeoCoordinates): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.getDefault())
        val address = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { continuation ->
                    geocoder.getFromLocation(
                        coordinates.latitude,
                        coordinates.longitude,
                        1,
                        object : Geocoder.GeocodeListener {
                            override fun onGeocode(addresses: MutableList<Address>) {
                                if (continuation.isActive) {
                                    continuation.resume(addresses.firstOrNull())
                                }
                            }

                            override fun onError(errorMessage: String?) {
                                if (continuation.isActive) {
                                    continuation.resume(null)
                                }
                            }
                        }
                    )
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(
                    coordinates.latitude,
                    coordinates.longitude,
                    1
                )?.firstOrNull()
            }
        } catch (_: IOException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }

        return address?.let {
            formatCityCountry(
                locality = it.locality,
                subAdminArea = it.subAdminArea,
                adminArea = it.adminArea,
                countryName = it.countryName
            )
        }
    }

}
fun hasMediaLocationPermission(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_MEDIA_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
}
private sealed interface CoordinateExtraction {
    data class Found(val coordinates: GeoCoordinates) : CoordinateExtraction
    data object NoGps : CoordinateExtraction
    data object ReadError : CoordinateExtraction
}
internal fun parseIso6709Location(raw: String?): GeoCoordinates? {
    val cleaned = raw?.trim()?.removeSuffix("/") ?: return null
    if (cleaned.isEmpty() || (cleaned[0] != '+' && cleaned[0] != '-')) return null

    // Latitude starts at index 0; longitude starts at the next '+' or '-'.
    val lngStart = cleaned.indexOfAny(charArrayOf('+', '-'), startIndex = 1)
    if (lngStart == -1) return null

    // Optional altitude starts at a third '+' or '-'; otherwise longitude runs to the end.
    val altStart = cleaned.indexOfAny(charArrayOf('+', '-'), startIndex = lngStart + 1)
    val lngEnd = if (altStart == -1) cleaned.length else altStart

    val lat = cleaned.substring(0, lngStart).toDoubleOrNull() ?: return null
    val lng = cleaned.substring(lngStart, lngEnd).toDoubleOrNull() ?: return null

    return GeoCoordinates(lat, lng).takeIf { it.isValid() }
}
/**
 * Builds a concise "City, Country" label. Falls back to subAdminArea or adminArea
 * when Android's Geocoder returns a null locality (common outside major cities).
 */
internal fun formatCityCountry(
    locality: String?,
    subAdminArea: String?,
    adminArea: String?,
    countryName: String?
): String? {
    val city = locality?.takeIf { it.isNotBlank() }
        ?: subAdminArea?.takeIf { it.isNotBlank() }
        ?: adminArea?.takeIf { it.isNotBlank() }
    val country = countryName?.takeIf { it.isNotBlank() }
    return listOfNotNull(city, country)
        .distinct() // Avoids "Singapore, Singapore"
        .joinToString(", ")
        .takeIf { it.isNotEmpty() }
}