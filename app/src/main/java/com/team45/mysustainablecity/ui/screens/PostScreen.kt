package com.team45.mysustainablecity.ui.screens

import android.R
import android.util.Log
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.team45.mysustainablecity.data.classes.CommentDetail
import com.team45.mysustainablecity.data.classes.CommentResponse
import com.team45.mysustainablecity.reps.UserRep
//import com.team45.mysustainablecity.ui.theme.Background
import com.team45.mysustainablecity.utils.Tag
import com.team45.mysustainablecity.viewmodel.DiscoverViewModel
import com.team45.mysustainablecity.viewmodel.ModViewModel
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import java.time.LocalDate
import java.util.UUID

@Composable
fun PostScreen(
    discoverViewModel: DiscoverViewModel,
    innerNavController: NavHostController,
    postID: String?,
    paddingValues: PaddingValues
) {
    val post by discoverViewModel.observePost(postID).collectAsState(null)
    var liked by remember { mutableStateOf(false) }
    var likesNum by remember(post) {
        mutableIntStateOf(post?.likes ?: 0)
    }
    val role = UserRep.currentUser.collectAsState().value?.role ?: "user"
    var comments by remember { mutableStateOf<CommentResponse?>(null) }
    var showMenu by remember { mutableStateOf(false) }

    // Comment input state
    var commentText by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val postStatus = post?.tags
        ?.firstOrNull { it == Tag.APPROVED || it == Tag.AWAITING_APPROVAL || it == Tag.TEMPORARY }
        ?.let {
            when (it) {
                Tag.APPROVED          -> "approved"
                Tag.AWAITING_APPROVAL -> "awaiting approval"
                Tag.TEMPORARY         -> "temporary"
                else                  -> "rejected"
            }
        } ?: "rejected"

    LaunchedEffect(postID) {
        if (postID != null) {
            comments = discoverViewModel.loadCommentsForPost(postID)
        }
    }

    // Comment bar height constant so the scroll content can pad itself
    val commentBarHeight = 72.dp

    Log.i("PostScreen", "Post Status is $postStatus")

    Box(modifier = Modifier.fillMaxSize()) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                //.background(Background)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // ── Top Bar ──────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 8.dp,
                        shape = RectangleShape,
                        ambientColor = Color.Black.copy(alpha = 0.9f),
                        spotColor = Color.Black.copy(alpha = 1f)
                    )
                    //.background(Color(0xFF2E7D32))
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(
                        top = paddingValues.calculateTopPadding(),
                        bottom = 10.dp,
                        start = 16.dp,
                        end = 16.dp
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { innerNavController.popBackStack() }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Back",
                        //tint = Color.White
                        tint = MaterialTheme.colorScheme.surface
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (role == "mod") {
                        Box {
                            IconButton(onClick = { showMenu = true }) {
                                Icon(
                                    imageVector = Icons.Default.MoreHoriz,
                                    contentDescription = "More",
                                    //tint = Color.White
                                    tint = MaterialTheme.colorScheme.surface
                                )
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false },
                                //modifier = Modifier.background(Color.White),
                                modifier = Modifier.background(MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(25)
                            ) {
                                when (postStatus) {
                                    "approved" -> {
                                        DropdownMenuItem(
                                            text = { Text("Unapprove Post") },
                                            onClick = {
                                                postID?.let { discoverViewModel.unapprovePost(it) }
                                                showMenu = false
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Reject Post") },
                                            onClick = {
                                                postID?.let { discoverViewModel.rejectPost(it) }
                                                showMenu = false
                                            }
                                        )
                                    }
                                    "awaiting approval" -> {
                                        DropdownMenuItem(
                                            text = { Text("Approve Post") },
                                            onClick = {
                                                postID?.let { discoverViewModel.approvePost(it) }
                                                showMenu = false
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Reject Post") },
                                            onClick = {
                                                postID?.let { discoverViewModel.rejectPost(it) }
                                                showMenu = false
                                            }
                                        )
                                    }
                                    else -> {
                                        DropdownMenuItem(
                                            text = { Text("No actions for this post") },
                                            onClick = { showMenu = false },
                                            enabled = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    IconButton(onClick = {}) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = "Profile",
                            //tint = Color.White
                            tint = MaterialTheme.colorScheme.surface
                        )
                    }
                }
            }

            // ── Scrollable content ───────────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 16.dp)
                    // Extra bottom padding so content isn't hidden behind the comment bar
                    .padding(bottom = commentBarHeight)
                    .verticalScroll(rememberScrollState()),
            ) {

                Spacer(modifier = Modifier.height(12.dp))

                // Title
                Text(
                    text = post?.title ?: "Such a beautiful park",
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 20.sp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Description
                Text(
                    text = post?.description
                        ?: "Park near estate. A beautiful place to take your kids. Had a great time here last night.",
                    style = MaterialTheme.typography.bodyMedium
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Post image
                if (post?.hasImage == true && post?.imageUrl != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(post?.imageUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = "Post image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        placeholder = painterResource(R.drawable.ic_menu_gallery),
                        error = painterResource(R.drawable.ic_menu_report_image)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Likes row
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        //.background(Color.White)
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(top = 3.dp, bottom = 3.dp, start = 5.dp, end = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    IconButton(
                        onClick = {
                            liked = !liked
                            likesNum += if (liked) 1 else -1
                        },
                        modifier = Modifier
                            .width(20.dp)
                            .height(20.dp)
                            .clip(RoundedCornerShape(50)),
                    ) {
                        Icon(
                            imageVector = if (liked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                            contentDescription = "Like",
                            //tint = Color.Black,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "$likesNum",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                //HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)
                HorizontalDivider(Modifier, DividerDefaults.Thickness, MaterialTheme.colorScheme.primary)

                Spacer(modifier = Modifier.height(12.dp))

                // Comments list
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (comments == null) {
                        repeat(3) { CommentSkeleton() }
                    } else {
                        comments?.comments?.forEach { comment ->
                            CommentItem(
                                username = comment.username ?: "Unknown",
                                time = comment.createdAt.substringBefore("T"),
                                comment = comment.content
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        // ── Sticky comment input bar ─────────────────────────────────────
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            shadowElevation = 12.dp,
            //color = Color.White
            color = MaterialTheme.colorScheme.surface
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Leading icon — profile avatar
                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = null,
                    //tint = Color(0xFF2E7D32),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                // Text input
                TextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    modifier = Modifier.weight(1f),
                    placeholder = {
                        Text(
                            text = "Add a comment…",
                            style = MaterialTheme.typography.bodyMedium,
                            //color = Color.Gray
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
//                        focusedContainerColor = Color(0xFFF5F5F5),
//                        unfocusedContainerColor = Color(0xFFF5F5F5),
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
//                        focusedTextColor = Color.Black,
//                        unfocusedTextColor = Color.Black,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    shape = RoundedCornerShape(24.dp),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (commentText.isNotBlank() && postID != null) {
                                val text = commentText.trim()
                                commentText = ""
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                val comment = CommentDetail(
                                    commentId = UUID.randomUUID().toString(),
                                    authorId = UserRep.currentUser.value?.userID ?: "",
                                    username = UserRep.currentUser.value?.username,
                                    content = text,
                                    createdAt = Clock.System.now().toString(),
                                    commentLikesCount = 0,
                                )

                                comments = comments?.copy(commentsCount = comments!!.commentsCount + 1,
                                    comments = comments!!.comments + comment
                                )


                                // Persist to backend
                                coroutineScope.launch {
                                    discoverViewModel.addComment(postID, text)
                                }
                            }
                        }
                    )
                )

                Spacer(modifier = Modifier.width(8.dp))

                // Send button
                IconButton(
                    onClick = {
                        if (commentText.isNotBlank() && postID != null) {
                            val text = commentText.trim()
                            commentText = ""
                            keyboardController?.hide()
                            focusManager.clearFocus()

                            val comment = CommentDetail(
                                commentId = UUID.randomUUID().toString(),
                                authorId = UserRep.currentUser.value?.userID ?: "",
                                username = UserRep.currentUser.value?.username,
                                content = text,
                                createdAt = Clock.System.now().toString(),
                                commentLikesCount = 0,
                            )

                            comments = comments?.copy(commentsCount = comments!!.commentsCount + 1,
                                comments = comments!!.comments + comment
                            )

                            coroutineScope.launch {
                                discoverViewModel.addComment(postID, text)
                            }
                        }
                    },
                    enabled = commentText.isNotBlank()
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Send comment",
                        //tint = if (commentText.isNotBlank()) Color(0xFF2E7D32) else Color.LightGray
                        tint = if (commentText.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}


@Composable
fun CommentItem(
    username: String,
    time: String,
    comment: String
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.AccountCircle,
                contentDescription = "Profile",
                //tint = Color(0xFF2F3946),
                tint = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = username,
                style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)),//color = Color(0xFF2F3946)),
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = time,
                style = MaterialTheme.typography.bodySmall,
                //color = Color.Gray
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = comment,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}


@Composable
fun CommentSkeleton() {
    val infiniteTransition = rememberInfiniteTransition(label = "shimmer")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmer_alpha"
    )

    val shimmerColor = MaterialTheme.colorScheme.onSurface.copy(alpha=alpha)//Color.LightGray.copy(alpha = alpha)

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(shimmerColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .width(80.dp)
                    .height(12.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(shimmerColor)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(shimmerColor)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.7f)
                .height(12.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(shimmerColor)
        )
    }
}