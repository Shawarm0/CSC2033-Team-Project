package com.team45.mysustainablecity.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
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
import com.team45.mysustainablecity.Screen
import com.team45.mysustainablecity.utils.Tag
import com.team45.mysustainablecity.viewmodel.DiscoverViewModel
import com.team45.mysustainablecity.viewmodel.MapViewModel
import kotlinx.datetime.Clock
import java.util.UUID

/** Detail screen for a single post showing content, images, comments, likes, and moderation actions. */
@Composable
fun PostScreen(
    discoverViewModel: DiscoverViewModel,
    mapViewModel: MapViewModel,
    innerNavController: NavHostController,
    postID: String?,
    paddingValues: PaddingValues
) {
    val post by discoverViewModel.observePost(postID).collectAsState(null)
    val likedPosts by discoverViewModel.likedPosts.collectAsState()
    val liked = post?.id?.let { likedPosts[it] == true } ?: false
    val likesNum = post?.let { discoverViewModel.getLikeCount(it) } ?: 0
    val role = UserRep.currentUser.collectAsState().value?.role ?: "user"
    var comments by remember { mutableStateOf<CommentResponse?>(null) }
    var showMenu by remember { mutableStateOf(false) }

    var commentText by remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val commentFocusRequester = remember { FocusRequester() }

    var editingCommentId by remember { mutableStateOf<String?>(null) }

    val isMod by discoverViewModel.isModerator.collectAsState()
    val postStatus = post?.tags
        ?.firstOrNull {
            it == Tag.TEMPORARY ||
            (isMod && (it == Tag.APPROVED || it == Tag.AWAITING_APPROVAL))
        }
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

    val commentBarHeight = 72.dp
    val currentUserId = UserRep.currentUser.value?.userID

    fun cancelEdit() {
        editingCommentId = null
        commentText = ""
        keyboardController?.hide()
        focusManager.clearFocus()
    }

    fun submitComment() {
        if (commentText.isNotBlank() && postID != null) {
            val text = commentText.trim()
            val editId = editingCommentId

            if (editId != null) {
                comments = comments?.copy(
                    comments = comments?.comments?.map {
                        if (it.commentId == editId) it.copy(content = text) else it
                    } ?: emptyList()
                )
                discoverViewModel.updateComment(editId, text)
                editingCommentId = null
            } else {
                val comment = CommentDetail(
                    commentId = UUID.randomUUID().toString(),
                    authorId = currentUserId ?: "",
                    username = UserRep.currentUser.value?.username,
                    content = text,
                    createdAt = Clock.System.now().toString(),
                    commentLikesCount = 0,
                )
                comments = comments?.copy(
                    commentsCount = (comments?.commentsCount ?: 0) + 1,
                    comments = (comments?.comments ?: emptyList()) + comment
                )
                discoverViewModel.addComment(postID, text)
            }

            commentText = ""
            keyboardController?.hide()
            focusManager.clearFocus()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {

        Column(
            modifier = Modifier
                .fillMaxSize()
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
                        tint = MaterialTheme.colorScheme.surface
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (post?.position != null) {
                        IconButton(onClick = {
                            post?.position?.let { position ->
                                mapViewModel.navigateToLocation(position)
                                innerNavController.popBackStack(Screen.Home.route, inclusive = false)
                            }
                        }) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = "Show on map",
                                tint = MaterialTheme.colorScheme.surface
                            )
                        }
                    }

                    val isOwner = post?.authorId == UserRep.currentUser.value?.userID
                    if (role == "mod" || isOwner) {
                        Box {
                            IconButton(onClick = { showMenu = true }) {
                                Icon(
                                    imageVector = Icons.Default.MoreHoriz,
                                    contentDescription = "More",
                                    tint = MaterialTheme.colorScheme.surface
                                )
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false },
                                modifier = Modifier.background(MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(25)
                            ) {
                                if (isOwner) {
                                    DropdownMenuItem(
                                        text = { Text("Edit Post") },
                                        onClick = {
                                            showMenu = false
                                            postID?.let {
                                                innerNavController.navigate(Screen.EditPost.createRoute(it))
                                            }
                                        }
                                    )
                                }
                                if (role == "mod") {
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
                    }

                    IconButton(onClick = {}) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = "Profile",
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
                    .padding(bottom = commentBarHeight)
                    .verticalScroll(rememberScrollState()),
            ) {

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = post?.title ?: "Such a beautiful park",
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 20.sp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {

                    post?.tags?.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = tag.color.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = tag.displayName,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = tag.color,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = post?.description
                        ?: "Park near estate. A beautiful place to take your kids. Had a great time here last night.",
                    style = MaterialTheme.typography.bodyMedium
                )

                Spacer(modifier = Modifier.height(16.dp))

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
                            .clip(RoundedCornerShape(16.dp))
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(top = 3.dp, bottom = 3.dp, start = 5.dp, end = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    IconButton(
                        onClick = { post?.id?.let { discoverViewModel.toggleLike(it) } },
                        modifier = Modifier
                            .width(20.dp)
                            .height(20.dp)
                            .clip(RoundedCornerShape(50)),
                    ) {
                        Icon(
                            imageVector = if (liked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                            contentDescription = "Like",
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

                HorizontalDivider(Modifier, DividerDefaults.Thickness, MaterialTheme.colorScheme.primary)

                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (comments == null) {
                        repeat(3) { CommentSkeleton() }
                    } else {
                        comments?.comments?.forEach { comment ->
                            val isOwnComment = comment.authorId == currentUserId
                            CommentItem(
                                username = comment.username ?: "Unknown",
                                time = comment.createdAt.substringBefore("T"),
                                comment = comment.content,
                                isOwn = isOwnComment,
                                isEditing = editingCommentId == comment.commentId,
                                onEditClick = {
                                    editingCommentId = comment.commentId
                                    commentText = comment.content
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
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
            color = MaterialTheme.colorScheme.surface
        ) {
            Column {
                if (editingCommentId != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Editing comment",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cancel edit",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { cancelEdit() }
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(top = 10.dp, bottom = paddingValues.calculateBottomPadding() + 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    TextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(commentFocusRequester),
                        placeholder = {
                            Text(
                                text = if (editingCommentId != null) "Edit your comment…" else "Add a comment…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        shape = RoundedCornerShape(24.dp),
                        textStyle = MaterialTheme.typography.bodyMedium,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { submitComment() })
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = { submitComment() },
                        enabled = commentText.isNotBlank()
                    ) {
                        Icon(
                            imageVector = if (editingCommentId != null) Icons.Default.Edit else Icons.Default.Send,
                            contentDescription = if (editingCommentId != null) "Save edit" else "Send comment",
                            tint = if (commentText.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }
    }

    LaunchedEffect(editingCommentId) {
        if (editingCommentId != null) {
            commentFocusRequester.requestFocus()
            keyboardController?.show()
        }
    }
}


/** Renders a single comment with author name, timestamp, and optional edit/save controls. */
@Composable
fun CommentItem(
    username: String,
    time: String,
    comment: String,
    isOwn: Boolean = false,
    isEditing: Boolean = false,
    onEditClick: () -> Unit = {}
) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.AccountCircle,
                contentDescription = "Profile",
                tint = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = username,
                style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)),
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = time,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
            if (isOwn) {
                Spacer(modifier = Modifier.weight(1f))
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit comment",
                    tint = if (isEditing) MaterialTheme.colorScheme.primary
                           else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { onEditClick() }
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = comment,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}


/** Shimmer placeholder displayed while comments are loading. */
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

    val shimmerColor = MaterialTheme.colorScheme.onSurface.copy(alpha=alpha)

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
