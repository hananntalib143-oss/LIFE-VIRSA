package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.CachedPlaceEntity
import com.example.data.local.MapVisualStyle
import com.example.data.model.PlayerProfile
import com.example.maps.PlaceCategory
import com.example.maps.WorldCatalog
import com.example.ui.GeoPoint
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PremiumGold
import com.example.ui.theme.SignatureTeal
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.google.android.gms.location.LocationServices
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorldMapScreen(
    profile: PlayerProfile,
    places: List<CachedPlaceEntity>,
    selectedCity: String,
    selectedCategory: PlaceCategory?,
    searchQuery: String,
    mapStyle: MapVisualStyle,
    liveSearchLoading: Boolean,
    userLocation: GeoPoint?,
    onSelectCity: (String) -> Unit,
    onSelectCategory: (PlaceCategory?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchOnline: () -> Unit,
    onCycleMapStyle: (MapVisualStyle) -> Unit,
    onUserLocationUpdated: (Double, Double) -> Unit,
    onInteractPlace: (CachedPlaceEntity) -> Unit,
    onToggleSavePlace: (String) -> Unit,
    onToggleFavoritePlace: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val cityConfig = remember(selectedCity) { WorldCatalog.findCityConfig(selectedCity) }
    var selectedNeighborhood by remember(selectedCity) { mutableStateOf<String?>(null) }
    var activePlace by remember { mutableStateOf<CachedPlaceEntity?>(null) }
    var showSavedOnly by remember { mutableStateOf(false) }

    var zoom by remember(selectedCity) { mutableFloatStateOf(1f) }
    var panOffset by remember(selectedCity) { mutableStateOf(Offset.Zero) }

    @SuppressLint("MissingPermission")
    fun fetchCoarseLocation() {
        val client = LocationServices.getFusedLocationProviderClient(context)
        client.lastLocation.addOnSuccessListener { loc ->
            if (loc != null) {
                onUserLocationUpdated(loc.latitude, loc.longitude)
                onShowMessage("Location updated (${String.format("%.3f", loc.latitude)}, ${String.format("%.3f", loc.longitude)}).")
            } else {
                onShowMessage("Device location unavailable right now — manual map search remains active.")
            }
        }.addOnFailureListener {
            onShowMessage("Could not read location — manual map search remains active.")
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) fetchCoarseLocation()
        else onShowMessage("Location permission denied. You can explore every city manually without GPS.")
    }

    val filteredPlaces = remember(places, selectedCity, selectedCategory, searchQuery, selectedNeighborhood, showSavedOnly, profile) {
        places.filter { place ->
            val matchesCity = if (searchQuery.isBlank()) place.city.equals(selectedCity, ignoreCase = true) else true
            val matchesCat = selectedCategory == null || place.category == selectedCategory.name
            val matchesNeighborhood = selectedNeighborhood == null || place.neighborhood.equals(selectedNeighborhood, ignoreCase = true)
            val matchesQuery = searchQuery.isBlank() ||
                place.name.contains(searchQuery, ignoreCase = true) ||
                place.city.contains(searchQuery, ignoreCase = true) ||
                place.neighborhood.contains(searchQuery, ignoreCase = true) ||
                place.subCategory.contains(searchQuery, ignoreCase = true)
            val matchesSaved = !showSavedOnly || place.placeId in profile.savedLocationIds || place.placeId in profile.favoriteLocationIds
            matchesCity && matchesCat && matchesNeighborhood && matchesQuery && matchesSaved
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // HIERARCHICAL WORLD HEADER & SEARCH
        item {
            Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Real World Atlas", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "${cityConfig.continent} › ${cityConfig.country} › ${cityConfig.provinceOrState} › ${cityConfig.district}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = cityConfig.city,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Search bar + live OSM search
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Search Attock, Islamabad, universities, clinics...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearchOnline() }),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("world_search_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Button(
                        onClick = onSearchOnline,
                        enabled = !liveSearchLoading,
                        modifier = Modifier.height(54.dp).testTag("world_live_search_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (liveSearchLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.TravelExplore, contentDescription = "Live Search")
                        }
                    }
                }

                // City selector (Attock, Islamabad, Lahore, London, Tokyo)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WorldCatalog.cities.forEach { cfg ->
                        FilterChip(
                            selected = selectedCity.equals(cfg.city, ignoreCase = true),
                            onClick = {
                                onSelectCity(cfg.city)
                                selectedNeighborhood = null
                            },
                            label = { Text("${cfg.city}, ${cfg.country}") },
                            modifier = Modifier.testTag("city_chip_${cfg.city.lowercase()}")
                        )
                    }
                }

                // Neighborhoods
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedNeighborhood == null && !showSavedOnly,
                        onClick = { selectedNeighborhood = null; showSavedOnly = false },
                        label = { Text("All Zones") }
                    )
                    FilterChip(
                        selected = showSavedOnly,
                        onClick = { showSavedOnly = !showSavedOnly },
                        label = { Text("Saved (${profile.savedLocationIds.size})") },
                        leadingIcon = { Icon(Icons.Default.Bookmark, contentDescription = null, modifier = Modifier.size(15.dp)) }
                    )
                    cityConfig.neighborhoods.forEach { hood ->
                        FilterChip(
                            selected = selectedNeighborhood == hood,
                            onClick = {
                                selectedNeighborhood = if (selectedNeighborhood == hood) null else hood
                            },
                            label = { Text(hood) }
                        )
                    }
                }

                // Category filters
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text("All Categories") }
                    )
                    PlaceCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { onSelectCategory(if (selectedCategory == cat) null else cat) },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }
        }

        // INTERACTIVE PAN/ZOOM VECTOR & SATELLITE MAP ENGINE
        item {
            Card(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .height(290.dp),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    InteractiveCityMapCanvas(
                        cityCenterLat = cityConfig.centerLat,
                        cityCenterLon = cityConfig.centerLon,
                        places = filteredPlaces,
                        selectedPlace = activePlace,
                        userLocation = userLocation,
                        mapStyle = mapStyle,
                        zoom = zoom,
                        panOffset = panOffset,
                        onTransform = { panDelta, zoomChange ->
                            zoom = (zoom * zoomChange).coerceIn(0.65f, 3.2f)
                            panOffset += panDelta
                        },
                        onSelectPlace = { activePlace = it }
                    )

                    // Map controls overlay (Zoom +, Zoom -, Style Toggle, Locate Me)
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MapControlIconButton(
                            icon = Icons.Default.Layers,
                            contentDescription = "Cycle map style",
                            onClick = {
                                val next = MapVisualStyle.entries[(mapStyle.ordinal + 1) % MapVisualStyle.entries.size]
                                onCycleMapStyle(next)
                            }
                        )
                        MapControlIconButton(
                            icon = Icons.Default.MyLocation,
                            contentDescription = "My current location",
                            onClick = {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) fetchCoarseLocation()
                                else locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            }
                        )
                        MapControlIconButton(
                            icon = Icons.Default.Add,
                            contentDescription = "Zoom in",
                            onClick = { zoom = (zoom * 1.25f).coerceAtMost(3.2f) }
                        )
                        MapControlIconButton(
                            icon = Icons.Default.Remove,
                            contentDescription = "Zoom out",
                            onClick = { zoom = (zoom / 1.25f).coerceAtLeast(0.65f) }
                        )
                    }

                    // Attribution & style badge
                    Surface(
                        color = MidnightNavy.copy(alpha = 0.82f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "${mapStyle.label} • ${cityConfig.attribution}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.86f),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // NEARBY / FILTERED PLACES LIST
        item {
            Row(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Mapped Locations (${filteredPlaces.size})", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = cityConfig.riverOrFeatureName,
                    style = MaterialTheme.typography.bodySmall,
                    color = SignatureTeal
                )
            }
        }

        if (filteredPlaces.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Public, contentDescription = null, tint = PremiumGold, modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No places matched these filters.", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Clear category filters or tap the live search icon to query OpenStreetMap.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredPlaces, key = { it.placeId }) { place ->
                PlaceListCard(
                    place = place,
                    isSaved = place.placeId in profile.savedLocationIds,
                    isFavorite = place.placeId in profile.favoriteLocationIds,
                    onClick = { activePlace = place }
                )
            }
        }
    }

    // PLACE INFORMATION PANEL
    activePlace?.let { place ->
        ModalBottomSheet(onDismissRequest = { activePlace = null }) {
            PlaceDetailSheet(
                place = place,
                cityCenterLat = cityConfig.centerLat,
                cityCenterLon = cityConfig.centerLon,
                isSaved = place.placeId in profile.savedLocationIds,
                isFavorite = place.placeId in profile.favoriteLocationIds,
                onInteract = {
                    onInteractPlace(place)
                    activePlace = null
                },
                onToggleSave = { onToggleSavePlace(place.placeId) },
                onToggleFavorite = { onToggleFavoritePlace(place.placeId) }
            )
        }
    }
}

@Composable
private fun InteractiveCityMapCanvas(
    cityCenterLat: Double,
    cityCenterLon: Double,
    places: List<CachedPlaceEntity>,
    selectedPlace: CachedPlaceEntity?,
    userLocation: GeoPoint?,
    mapStyle: MapVisualStyle,
    zoom: Float,
    panOffset: Offset,
    onTransform: (Offset, Float) -> Unit,
    onSelectPlace: (CachedPlaceEntity) -> Unit
) {
    val bgColor = when (mapStyle) {
        MapVisualStyle.VECTOR_ATLAS -> DeepNavy
        MapVisualStyle.SATELLITE_GRID -> Color(0xFF13221F)
        MapVisualStyle.NIGHT_TRANSIT -> Color(0xFF070C16)
    }
    val gridColor = when (mapStyle) {
        MapVisualStyle.VECTOR_ATLAS -> Color(0xFF24334A)
        MapVisualStyle.SATELLITE_GRID -> Color(0xFF28473F)
        MapVisualStyle.NIGHT_TRANSIT -> Color(0xFF1A2538)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoomChange, _ ->
                    onTransform(pan, zoomChange)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val scaleFactor = 1800f * zoom

            fun project(lat: Double, lon: Double): Offset {
                val dx = ((lon - cityCenterLon) * scaleFactor).toFloat()
                val dy = (-(lat - cityCenterLat) * scaleFactor * 1.15f).toFloat()
                return Offset(w / 2f + panOffset.x + dx, h / 2f + panOffset.y + dy)
            }

            // Grid lines
            val step = 48f * zoom.coerceIn(0.8f, 1.8f)
            var x = (panOffset.x % step)
            while (x < w) {
                drawLine(gridColor.copy(alpha = 0.45f), Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                x += step
            }
            var y = (panOffset.y % step)
            while (y < h) {
                drawLine(gridColor.copy(alpha = 0.45f), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                y += step
            }

            // Topographic river / arterial highway contour
            val riverPath = Path().apply {
                val p1 = project(cityCenterLat + 0.028, cityCenterLon - 0.14)
                val p2 = project(cityCenterLat + 0.012, cityCenterLon - 0.02)
                val p3 = project(cityCenterLat - 0.018, cityCenterLon + 0.12)
                moveTo(p1.x, p1.y)
                quadraticTo(p2.x, p2.y, p3.x, p3.y)
            }
            drawPath(
                path = riverPath,
                color = SignatureTeal.copy(alpha = 0.25f),
                style = Stroke(width = 16f * zoom.coerceAtMost(1.8f), cap = StrokeCap.Round)
            )

            // Connect nearby hubs with subtle transit lines
            if (places.size >= 2) {
                for (i in 0 until places.size - 1) {
                    val a = project(places[i].latitude, places[i].longitude)
                    val b = project(places[i + 1].latitude, places[i + 1].longitude)
                    drawLine(
                        color = PremiumGold.copy(alpha = 0.22f),
                        start = a,
                        end = b,
                        strokeWidth = 2f
                    )
                }
            }

            // Place markers
            places.forEach { place ->
                val pt = project(place.latitude, place.longitude)
                val color = categoryColor(place.category)
                val isSelected = selectedPlace?.placeId == place.placeId
                drawCircle(
                    color = color.copy(alpha = 0.25f),
                    radius = if (isSelected) 24f else 15f,
                    center = pt
                )
                drawCircle(
                    color = color,
                    radius = if (isSelected) 11f else 8f,
                    center = pt
                )
                drawCircle(
                    color = Color.White,
                    radius = 3f,
                    center = pt
                )
            }

            // User GPS Location indicator if permitted
            userLocation?.let { geo ->
                val pt = project(geo.latitude, geo.longitude)
                drawCircle(SignatureTeal.copy(alpha = 0.28f), radius = 22f, center = pt)
                drawCircle(SignatureTeal, radius = 9f, center = pt)
            }
        }

        // Interactive invisible touch pins overlaid cleanly for top markers so screen readers & taps work
        androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val wPx = constraints.maxWidth.toFloat()
            val hPx = constraints.maxHeight.toFloat()
            val scaleFactor = 1800f * zoom
            places.take(12).forEach { place ->
                val dx = ((place.longitude - cityCenterLon) * scaleFactor).toFloat()
                val dy = (-(place.latitude - cityCenterLat) * scaleFactor * 1.15f).toFloat()
                val px = wPx / 2f + panOffset.x + dx
                val py = hPx / 2f + panOffset.y + dy
                if (px in 20f..(wPx - 20f) && py in 20f..(hPx - 20f)) {
                    val density = LocalContext.current.resources.displayMetrics.density
                    Box(
                        modifier = Modifier
                            .padding(
                                start = ((px / density) - 24f).coerceAtLeast(0f).dp,
                                top = ((py / density) - 24f).coerceAtLeast(0f).dp
                            )
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onSelectPlace(place) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MapControlIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = MidnightNavy.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        modifier = Modifier.size(40.dp)
    ) {
        IconButton(onClick = onClick) {
            Icon(icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun PlaceListCard(
    place: CachedPlaceEntity,
    isSaved: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit
) {
    val accent = categoryColor(place.category)
    Card(
        modifier = Modifier
            .widthIn(max = 760.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("place_card_${place.placeId}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.16f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(categoryIcon(place.category), contentDescription = null, tint = accent)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(place.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "${place.subCategory} • ${place.neighborhood}, ${place.city}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = place.attribution,
                    style = MaterialTheme.typography.labelSmall,
                    color = SignatureTeal
                )
            }
            if (isSaved) {
                Icon(Icons.Default.Bookmark, contentDescription = "Saved", tint = PremiumGold, modifier = Modifier.size(18.dp))
            }
            if (isFavorite) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(Icons.Default.Favorite, contentDescription = "Favorite", tint = Color(0xFFD96C6C), modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun PlaceDetailSheet(
    place: CachedPlaceEntity,
    cityCenterLat: Double,
    cityCenterLon: Double,
    isSaved: Boolean,
    isFavorite: Boolean,
    onInteract: () -> Unit,
    onToggleSave: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val distanceKm = remember(place, cityCenterLat, cityCenterLon) {
        haversineKm(cityCenterLat, cityCenterLon, place.latitude, place.longitude)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = categoryColor(place.category).copy(alpha = 0.18f)
            ) {
                Text(
                    text = "${place.category} • ${place.subCategory}",
                    style = MaterialTheme.typography.labelMedium,
                    color = categoryColor(place.category),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            Row {
                IconButton(onClick = onToggleSave) {
                    Icon(
                        if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Save location",
                        tint = PremiumGold
                    )
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite location",
                        tint = Color(0xFFD96C6C)
                    )
                }
            }
        }

        Text(place.name, style = MaterialTheme.typography.headlineMedium)
        Text(place.address, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Coordinates: ${String.format("%.4f", place.latitude)}, ${String.format("%.4f", place.longitude)} (${String.format("%.1f", distanceKm)} km from center)", style = MaterialTheme.typography.bodySmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(14.dp), tint = SignatureTeal)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Phone: ${place.phone}", style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(14.dp), tint = SignatureTeal)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Hours: ${place.operatingHours}", style = MaterialTheme.typography.bodySmall)
                }
                Text("Source: ${place.attribution}", style = MaterialTheme.typography.labelSmall, color = PremiumGold)
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = if (place.hasSimulatedInterior) "SIMULATED ENVIRONMENT AVAILABLE" else "VERIFIED GEOGRAPHICAL PIN",
                    style = MaterialTheme.typography.labelSmall,
                    color = SignatureTeal,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${place.simulatedSummary} (Simulated interiors do not claim exact physical building architecture.)",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onInteract,
                modifier = Modifier.weight(1f).height(50.dp).testTag("place_interact_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    when (place.category) {
                        PlaceCategory.EDUCATION.name -> "Attend Simulated Class"
                        PlaceCategory.HEALTHCARE.name -> "Clinical Checkup ($150)"
                        PlaceCategory.TRANSPORTATION.name -> "Travel to ${place.city}"
                        PlaceCategory.RECREATION.name -> "Visit & Unwind"
                        else -> "Enter District Hub"
                    }
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
    }
}

private fun categoryColor(category: String): Color = when (category) {
    PlaceCategory.EDUCATION.name -> SignatureTeal
    PlaceCategory.HEALTHCARE.name -> Color(0xFFD96C6C)
    PlaceCategory.BUSINESS.name -> PremiumGold
    PlaceCategory.TRANSPORTATION.name -> Color(0xFF7FA7FF)
    PlaceCategory.CIVIC.name -> WarningAmber
    PlaceCategory.RECREATION.name -> SuccessGreen
    else -> SignatureTeal
}

private fun categoryIcon(category: String) = when (category) {
    PlaceCategory.EDUCATION.name -> Icons.Default.School
    PlaceCategory.HEALTHCARE.name -> Icons.Default.LocalHospital
    PlaceCategory.BUSINESS.name -> Icons.Default.Business
    PlaceCategory.TRANSPORTATION.name -> Icons.Default.Train
    PlaceCategory.CIVIC.name -> Icons.Default.AccountBalance
    PlaceCategory.RECREATION.name -> Icons.Default.Park
    else -> Icons.Default.Public
}

private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLon / 2) * sin(dLon / 2)
    return 2 * r * atan2(sqrt(a), sqrt(1 - a))
}
