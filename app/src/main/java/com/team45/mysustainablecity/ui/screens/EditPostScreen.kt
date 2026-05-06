package com.team45.mysustainablecity.ui.screens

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
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.ComposeMapColorScheme
import com.team45.mysustainablecity.Screen
import com.team45.mysustainablecity.data.classes.Post
import com.team45.mysustainablecity.utils.Tag as AppTag
import com.team45.mysustainablecity.viewmodel.DiscoverViewModel
import java.io.File

private val editTagSetSaver: Saver<Set<AppTag>, String> = Saver(
    save = { tags -> tags.joinToString(",") { it.name } },
    restore = { str ->
        if (str.isEmpty()) emptySet()
        else str.split(",").mapNotNull { name -> AppTag.entries.find { it.name == name } }.toSet()
    }
)

private val editSelectableTags = listOf(
    AppTag.GREEN_SPACE,
    AppTag.ELECTRIC_CHARGER,
    AppTag.BIKE_RACK,
    AppTag.ISSUE,
    AppTag.TEMPORARY,
)

/** Screen for editing an existing post's title, body, image, location, and tags. */
@Composable
fun EditPostScreen(
    post: Post,
    discoverViewModel: DiscoverViewModel,
    navController: NavController,
    padding: PaddingValues,
    mapColorScheme: ComposeMapColorScheme = ComposeMapColorScheme.LIGHT
) {
    val context = LocalContext.current

    var title by rememberSaveable { mutableStateOf(post.title) }
    var body by rememberSaveable { mutableStateOf(post.body) }
    var selectedTags by rememberSaveable(stateSaver = editTagSetSaver) {
        mutableStateOf(post.tags.filter { !it.isStatusTag }.toSet())
    }
    var selectedLocation by rememberSaveable { mutableStateOf(post.position) }
    var showTagMenu by remember { mutableStateOf(false) }

    var newImageUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var removedExistingImage by rememberSaveable { mutableStateOf(false) }
    var photoVersion by rememberSaveable { mutableIntStateOf(0) }
    var pendingCameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var showImageSourceDialog by remember { mutableStateOf(false) }

    val displayImage: Any? = when {
        newImageUri != null -> newImageUri
        !removedExistingImage && post.imageUrl != null -> post.imageUrl
        else -> null
    }
    val hasAnyImage = displayImage != null

    val savedStateHandle = navController.currentBackStackEntry?.savedStateHandle
    LaunchedEffect(savedStateHandle) {
        savedStateHandle?.getStateFlow<LatLng?>("picked_location", null)
            ?.collect { latlng ->
                if (latlng != null) {
                    selectedLocation = latlng
                    savedStateHandle.remove<LatLng?>("picked_location")
                }
            }
    }

    fun createFreshCameraUri(): Uri {
        val file = File(context.cacheDir, "edit_photo_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            val uri = pendingCameraUri ?: return@rememberLauncherForActivityResult
            newImageUri = uri
            removedExistingImage = false
            photoVersion++
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            newImageUri = uri
            removedExistingImage = false
            photoVersion++
        }
    }

    if (showImageSourceDialog) {
        AlertDialog(
            onDismissRequest = { showImageSourceDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Add a photo",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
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
                        Text(text = "Take a photo", fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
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
                        Text(text = "Choose from gallery", fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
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

    Box(
        modifier = Modifier
            .fillMaxSize()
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
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Button(
                    onClick = {
                        val shouldRemoveImage = removedExistingImage && newImageUri == null
                        discoverViewModel.updatePost(
                            postId = post.id,
                            title = title,
                            body = body,
                            position = selectedLocation,
                            tags = selectedTags,
                            newImageUri = newImageUri,
                            removeImage = shouldRemoveImage,
                            context = context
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
                    Text(text = "Save", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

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
                        editSelectableTags.forEach { tag ->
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

                if (displayImage != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Box {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(displayImage)
                                .memoryCacheKey("edit_${post.id}_$photoVersion")
                                .diskCacheKey("edit_${post.id}_$photoVersion")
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
                                    if (newImageUri != null) {
                                        newImageUri = null
                                    } else {
                                        removedExistingImage = true
                                    }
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
                    tint = if (hasAnyImage) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    modifier = Modifier
                        .size(24.dp)
                        .clickable { showImageSourceDialog = true }
                )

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
                                editSelectableTags.forEach { tag ->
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
