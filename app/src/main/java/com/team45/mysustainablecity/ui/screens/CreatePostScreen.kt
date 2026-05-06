package com.team45.mysustainablecity.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocation
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import com.team45.mysustainablecity.Screen
import com.team45.mysustainablecity.utils.Tag
import com.team45.mysustainablecity.viewmodel.DiscoverViewModel
import java.io.File

private val tagSetSaver: Saver<Set<Tag>, String> = Saver(
    save = { tags -> tags.joinToString(",") { it.name } },
    restore = { str ->
        if (str.isEmpty()) emptySet()
        else str.split(",").mapNotNull { name -> Tag.entries.find { it.name == name } }.toSet()
    }
)

private val selectableTags = listOf(
    Tag.GREEN_SPACE,
    Tag.ELECTRIC_CHARGER,
    Tag.BIKE_RACK,
    Tag.ISSUE,
    Tag.TEMPORARY,
)

/** Screen for creating a new post with title, body, optional image, location picker, and tags. */
@Composable
fun CreatePostScreen(
    discoverViewModel: DiscoverViewModel,
    navController: NavController,
    padding: PaddingValues,
    mapColorScheme: ComposeMapColorScheme = ComposeMapColorScheme.LIGHT
) {
    val context = LocalContext.current

    var title by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }

    var savedImageUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var previewGalleryUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var photoVersion by rememberSaveable { mutableIntStateOf(0) }

    var showImageSourceDialog by remember { mutableStateOf(false) }
    var showTagMenu by remember { mutableStateOf(false) }
    var selectedTags by rememberSaveable(stateSaver = tagSetSaver) { mutableStateOf(emptySet()) }

    var selectedLocation by rememberSaveable { mutableStateOf<LatLng?>(null) }

    var pendingCameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    // Retrieve the location result that was stored by LocationPickerScreen via
    // the SavedStateHandle on navController's previous back-stack entry.
    // This is the recommended pattern when navigating back with a result.
    val savedStateHandle = navController.currentBackStackEntry?.savedStateHandle
    LaunchedEffect(savedStateHandle) {
        savedStateHandle?.getStateFlow<LatLng?>("picked_location", null)
            ?.collect { latlng ->
                if (latlng != null) {
                    selectedLocation = latlng
                    // Clear so re-entry doesn't re-trigger
                    savedStateHandle.remove<LatLng?>("picked_location")
                }
            }
    }

    fun createFreshCameraUri(): Uri {
        val file = File(context.cacheDir, "post_photo_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            val uri = pendingCameraUri ?: return@rememberLauncherForActivityResult
            savedImageUri = uri
            previewGalleryUri = uri
            photoVersion++
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            savedImageUri = uri
            previewGalleryUri = uri
            photoVersion++
        }
    }

    // ── Image source chooser dialog ──────────────────────────────────────
    if (showImageSourceDialog) {
        AlertDialog(
            onDismissRequest = { showImageSourceDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Add a photo",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    //color = Color(0xFF141414)
                    color = MaterialTheme.colorScheme.onSurface

                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                showImageSourceDialog = false
                                val freshUri = createFreshCameraUri()
                                pendingCameraUri = freshUri
                                cameraLauncher.launch(freshUri)
                            }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(text = "Take a photo", fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface) //color = Color(0xFF141414)) OLD
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.secondary)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                showImageSourceDialog = false
                                galleryLauncher.launch("image/*")
                            }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AttachFile,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(text = "Choose from gallery", fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface) // Color(0xFF141414))
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showImageSourceDialog = false }) {
                    Text(text = "Cancel", color = Color.Gray)
                }
            }
        )
    }

    // ── Screen ────────────────────────────────────────────────────────────
    Box(
        modifier = Modifier
            .fillMaxSize()
            //.background(Color(0xFF1A1A1A).copy(alpha = 0.4f)),
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp)
                .imePadding()
        ) {
            // ── Top bar ──────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = padding.calculateTopPadding()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable { navController.popBackStack() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        //tint = Color(0xFF141414),
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Button(
                    onClick = {
                        discoverViewModel.createPost(
                            title = title,
                            body = body,
                            imageUri = savedImageUri,
                            position = selectedLocation,
                            context = context,
                            tags = selectedTags
                        )
                        navController.popBackStack()
                    },
                    enabled = title.isNotEmpty() && body.isNotEmpty(),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                        disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                        disabledContentColor = Color.White.copy(alpha = 0.7f)
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) {
                    Text(text = "Post", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ── Scrollable content ────────────────────────────────────────
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                BasicTextField(
                    value = title,
                    onValueChange = { title = it },
                    textStyle = TextStyle(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        //color = Color(0xFF141414)
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { innerTextField ->
                        Box {
                            if (title.isEmpty()) {
                                Text(
                                    text = "Title",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                )
                            }
                            innerTextField()
                        }
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.secondary, thickness = 1.dp)
                Spacer(modifier = Modifier.height(12.dp))

                BasicTextField(
                    value = body,
                    onValueChange = { body = it },
                    textStyle = TextStyle(
                        fontSize = 15.sp,
                        //color = Color(0xFF333333),
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 22.sp
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 120.dp),
                    decorationBox = { innerTextField ->
                        Box {
                            if (body.isEmpty()) {
                                Text(
                                    text = "What's happening in your city?",
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                )
                            }
                            innerTextField()
                        }
                    }
                )

                // ── Selected tag chips ────────────────────────────────────
                AnimatedVisibility(
                    visible = selectedTags.isNotEmpty(),
                    enter = fadeIn(tween(200)) + expandVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    ),
                    exit = fadeOut(tween(150)) + shrinkVertically(tween(150))
                ) {
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        selectableTags.forEach { tag ->
                            AnimatedVisibility(
                                visible = tag in selectedTags,
                                enter = fadeIn(tween(180)) + scaleIn(
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    ),
                                    initialScale = 0.6f
                                ),
                                exit = fadeOut(tween(120)) + scaleOut(
                                    animationSpec = tween(120),
                                    targetScale = 0.6f
                                ) + shrinkHorizontally(tween(120))
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = tag.color.copy(alpha = 0.15f)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = tag.icon,
                                            contentDescription = null,
                                            tint = tag.color,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = tag.displayName,
                                            fontSize = 12.sp,
                                            color = tag.color,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove ${tag.displayName}",
                                            tint = tag.color,
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clickable { selectedTags = selectedTags - tag }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ── Inline image preview ──────────────────────────────────
                if (previewGalleryUri != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Box {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(previewGalleryUri)
                                .memoryCacheKey("${previewGalleryUri}_$photoVersion")
                                .diskCacheKey("${previewGalleryUri}_$photoVersion")
                                .crossfade(true)
                                .build(),
                            contentDescription = "Post image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )

                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .clickable {
                                    previewGalleryUri = null
                                    savedImageUri = null
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove image",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                // ── NEW: Location map preview card ────────────────────────
                AnimatedVisibility(
                    visible = selectedLocation != null,
                    enter = fadeIn(tween(200)) + expandVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    ),
                    exit = fadeOut(tween(150)) + shrinkVertically(tween(150))
                ) {
                    selectedLocation?.let { latlng ->
                        Spacer(modifier = Modifier.height(12.dp))
                        LocationPreviewCard(
                            latlng = latlng,
                            onRemove = { selectedLocation = null },
                            mapColorScheme = mapColorScheme
                        )
                    }
                }
            }

            // ── Bottom toolbar ─────────────────────────────────────────────
            HorizontalDivider(color = MaterialTheme.colorScheme.secondary, thickness = 1.dp)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = padding.calculateBottomPadding())
            ) {
                Icon(
                    imageVector = Icons.Default.Image,
                    contentDescription = "Add image",
                    tint = if (savedImageUri != null) MaterialTheme.colorScheme.primary
                           else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    modifier = Modifier
                        .size(24.dp)
                        .clickable { showImageSourceDialog = true }
                )

                // ── Tag picker ───────────────────────────────────────────
                Icon(
                    imageVector = Icons.Default.Tag,
                    contentDescription = "Add tags",
                    tint = if (selectedTags.isNotEmpty()) MaterialTheme.colorScheme.primary
                           else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    modifier = Modifier
                        .size(24.dp)
                        .clickable { showTagMenu = true }
                )

                if (showTagMenu) {
                    AlertDialog(
                        onDismissRequest = { showTagMenu = false },
                        containerColor = MaterialTheme.colorScheme.surface,
                        title = {
                            Text(
                                text = "Add tags",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                selectableTags.forEach { tag ->
                                    val isChecked = tag in selectedTags
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                selectedTags = if (isChecked) selectedTags - tag else selectedTags + tag
                                            }
                                            .padding(vertical = 6.dp, horizontal = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Checkbox(
                                            checked = isChecked,
                                            onCheckedChange = {
                                                selectedTags = if (isChecked) selectedTags - tag else selectedTags + tag
                                            },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = tag.color,
                                                uncheckedColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                                checkmarkColor = MaterialTheme.colorScheme.surface
                                            )
                                        )
                                        Icon(
                                            imageVector = tag.icon,
                                            contentDescription = null,
                                            tint = if (isChecked) tag.color
                                                   else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = tag.displayName,
                                            fontSize = 14.sp,
                                            color = if (isChecked) tag.color else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = if (isChecked) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { showTagMenu = false }) {
                                Text(
                                    text = "Done",
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    )
                }

                // ── Location icon — now navigates to LocationPickerScreen ─
                Icon(
                    imageVector = Icons.Default.AddLocation,
                    contentDescription = "Add location",
                    tint = if (selectedLocation != null) MaterialTheme.colorScheme.primary
                           else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    modifier = Modifier
                        .size(24.dp)
                        .clickable {
                            navController.navigate(Screen.LocationPicker.route)
                        }
                )
            }
        }
    }
}

/**
 * A small static map thumbnail with the selected pin overlaid.
 * Tapping it allows the user to re-pick. The × button removes the location.
 */
@SuppressLint("UnrememberedMutableState")
@Composable
fun LocationPreviewCard(
    latlng: LatLng,
    onRemove: () -> Unit,
    mapColorScheme: ComposeMapColorScheme = ComposeMapColorScheme.LIGHT
) {
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(latlng, 15f)
    }

    // Keep the camera centred whenever latlng changes (e.g. user re-picks)
    LaunchedEffect(latlng) {
        cameraPositionState.animate(
            CameraUpdateFactory.newLatLngZoom(latlng, 15f)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .clip(RoundedCornerShape(12.dp))
    ) {
        // Non-interactive static map
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            uiSettings = MapUiSettings(
                scrollGesturesEnabled = false,
                zoomGesturesEnabled = false,
                zoomControlsEnabled = false,
                tiltGesturesEnabled = false,
                rotationGesturesEnabled = false,
                myLocationButtonEnabled = false,
                compassEnabled = false,
                mapToolbarEnabled = false
            ),
            mapColorScheme = mapColorScheme
        ) {
            Marker(
                state = MarkerState(position = latlng),
                title = "Post location"
            )
        }

        // Frosted label bar at bottom showing coordinates
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "%.4f, %.4f".format(latlng.latitude, latlng.longitude),
                    fontSize = 12.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Remove button top-right
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .size(26.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Remove location",
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}