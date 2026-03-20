package com.team45.mysustainablecity.ui.screens

import android.R.attr.left
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.scrollable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.Divider
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.team45.mysustainablecity.data.classes.CommentResponse
import com.team45.mysustainablecity.ui.theme.Background
import com.team45.mysustainablecity.viewmodel.DiscoverViewModel
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.team45.mysustainablecity.reps.UserRep
import com.team45.mysustainablecity.utils.Tag
import okhttp3.internal.userAgent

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
    val postStatus = post?.tags
        ?.firstOrNull { it == Tag.APPROVED || it == Tag.AWAITING_APPROVAL || it == Tag.TEMPORARY }
        ?.let {
            when (it) {
                Tag.APPROVED -> "approved"
                Tag.AWAITING_APPROVAL -> "awaiting approval"
                else -> "rejected"
            }
        } ?: "rejected"

    LaunchedEffect(postID) {
        if (postID != null) {
            comments = discoverViewModel.loadCommentsForPost(postID)
        }
    }


    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
    ) {

        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 8.dp,
                    shape = RectangleShape,
                    ambientColor = Color.Black.copy(alpha = 0.9f),
                    spotColor = Color.Black.copy(alpha = 1f)
                )
                .background(Color(0xFF2E7D32))
                .padding(top = paddingValues.calculateTopPadding(), bottom = 10.dp, start = 16.dp, end = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    innerNavController.popBackStack()
                }
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // Replace the more IconButton with:
                if (role == "mod") {
                    Box(
                        modifier = Modifier
                    ) {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreHoriz,
                                contentDescription = "More",
                                tint = Color.White
                            )
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            modifier = Modifier.background(Color.White),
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

                IconButton(
                    onClick = {

                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }

            }
        }
        // Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp)
                .verticalScroll(rememberScrollState()),
        ) {

            // Title
            Text(
                text = post?.title ?: "Such a beautiful park",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 20.sp,
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Description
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
                        .clip(RoundedCornerShape(16.dp)),
                    placeholder = painterResource(android.R.drawable.ic_menu_gallery), // optional
                    error = painterResource(android.R.drawable.ic_menu_report_image)   // optional
                )
            }


            Spacer(modifier = Modifier.height(12.dp))

            // Likes row
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White)
                    .padding(top = 3.dp, bottom = 3.dp, start = 5.dp, end = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center

            ) {
                IconButton(
                    onClick = {
                        liked = !liked
                        if (liked) {
                            likesNum++
                        } else {
                            likesNum--
                        }
                    },
                    modifier = Modifier.width(20.dp).height(20.dp).clip(RoundedCornerShape(50)),
                ) {
                    if (liked) {
                        Icon(
                            imageVector = Icons.Filled.ThumbUp,
                            contentDescription = "Like",
                            tint = Color.Black,
                            modifier = Modifier.size(14.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.ThumbUp,
                            contentDescription = "Like",
                            tint = Color.Black,
                            modifier = Modifier.size(14.dp)
                        )
                    }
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

            HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

            Spacer(modifier = Modifier.height(12.dp))


            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (comments == null) {
                    // Show skeleton placeholders
                    repeat(3) {
                        CommentSkeleton()
                    }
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
                tint = Color(0xFF2F3946),
            )
            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = username,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = Color(0xFF2F3946)
                ),
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = time,
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = comment,
            style = MaterialTheme.typography.bodyMedium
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

    val shimmerColor = Color.LightGray.copy(alpha = alpha)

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