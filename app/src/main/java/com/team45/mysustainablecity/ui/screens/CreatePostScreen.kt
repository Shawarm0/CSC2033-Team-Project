package com.team45.mysustainablecity.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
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
import com.team45.mysustainablecity.viewmodel.AppTheme
import com.team45.mysustainablecity.viewmodel.DiscoverViewModel
import java.io.File

private val GreenPrimary = Color(0xFF388E3C) // replaced usages with MaterialTheme.colorScheme.primary
private val BackgroundColor = Color(0xFFEAF2EA) // replaced with MaterialTheme.colorScheme.surface
private val DividerColor = Color(0xFFCCDDCC) // replaced with MaterialTheme.colorScheme.secondary
private val HintColor = Color(0xFF9E9E9E) // replaced with MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)

@Composable
fun CreatePostScreen(
    discoverViewModel: DiscoverViewModel,
    navController: NavController,
    padding: PaddingValues
) {
    val context = LocalContext.current

    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    // The URI saved separately — use this when uploading to your backend
    var savedImageUri by remember { mutableStateOf<Uri?>(null) }
    // The URI displayed in the body preview
    var previewGalleryUri by remember { mutableStateOf<Uri?>(null) }
    // Incremented each time a new photo is taken — forces Coil to bypass its cache
    var photoVersion by remember { mutableIntStateOf(0) }

    var showImageSourceDialog by remember { mutableStateOf(false) }

    // ── Camera: generate a fresh URI every time we're about to launch ────
    // Using a mutable state means the launcher always captures the latest value.
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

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
            photoVersion++          // bump version → Coil cache-bust key changes → fresh decode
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
                                // Create a brand-new file URI before every camera launch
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
                            imageUri = savedImageUri,   // Uri? — not toString()
                            position = null,            // TODO: wire up location picker
                            context = context,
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

                // ── Inline image preview ──────────────────────────────────
                if (previewGalleryUri != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Box {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(previewGalleryUri)
                                // photoVersion as part of the cache key so Coil re-decodes
                                // the file even if the URI path happens to be the same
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

                        // Remove image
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
                    tint = if (savedImageUri != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary, //Color(0xFF555555),
                    modifier = Modifier
                        .size(24.dp)
                        .clickable { showImageSourceDialog = true }
                )

                Icon(
                    imageVector = Icons.Default.AddLocation,
                    contentDescription = "Add location",
                    //tint = Color(0xFF555555),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(24.dp)
                        .clickable { /* TODO: location picker */ }
                )
            }
        }
    }
}
