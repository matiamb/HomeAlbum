package com.example.homealbum.utils

import android.net.Uri
import com.example.homealbum.data.LocationLookupResult
import com.example.homealbum.data.MediaLocationRepository

class FakeMediaLocationRepository : MediaLocationRepository {
    val resultsByUri = mutableMapOf<Uri, LocationLookupResult>()

    override suspend fun resolveLocation(uri: Uri, isVideo: Boolean): LocationLookupResult {
        return resultsByUri[uri] ?: LocationLookupResult.NoGps
    }
}
