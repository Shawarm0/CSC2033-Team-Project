package com.team45.mysustainablecity.ui.screens

import android.content.Intent
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.team45.mysustainablecity.Screen
import com.team45.mysustainablecity.data.classes.Post
import com.team45.mysustainablecity.ui.components.FilterPill
import com.team45.mysustainablecity.utils.Tag
import com.team45.mysustainablecity.viewmodel.DiscoverViewModel

@Composable
fun DiscoverScreen(
    padding: PaddingValues,
    navController: NavController,
    discoverViewModel: DiscoverViewModel
) {
    val activeFilters by discoverViewModel.activeFilters.collectAsState()
    val likedPosts by discoverViewModel.likedPosts.collectAsState()
    val visiblePosts by discoverViewModel.visiblePosts.collectAsState()
    val isMod by discoverViewModel.isModerator.collectAsState()

    val filterableTags = remember(isMod) {
        if (isMod) Tag.entries else Tag.entries.filter { !it.isStatusTag }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues = padding)
                .padding(16.dp)
        ) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
            ) {
                items(filterableTags) { tag ->
                    val isSelected = tag in activeFilters
                    FilterPill(
                        text = tag.displayName,
                        isSelected = isSelected,
                        onClick = { discoverViewModel.toggleFilter(tag) },
                        shadow = false,
                        icon = {
                            Icon(
                                imageVector = tag.icon,
                                contentDescription = null,
                                tint = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,//Color(0xFF141414),
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        selectedColor = tag.color
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (visiblePosts.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No posts match the selected filters.",
                        //color = Color.Gray,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.padding(top = 4.dp)) {
                    itemsIndexed(visiblePosts) { index: Int, post: Post ->
                        PostCard(
                            post = post,
                            isLiked = likedPosts[post.id] == true,
                            likeCount = discoverViewModel.getLikeCount(post),
                            onLike = { discoverViewModel.toggleLike(post.id) },
                            onClick = {
                                navController.navigate(Screen.DiscoverPost.createRoute(post.id))
                            },
                            isMod = isMod
                        )

                        if (index < visiblePosts.lastIndex) {
                            HorizontalDivider(
                                //color = Color(0xFFCCDDCC),
                                color = MaterialTheme.colorScheme.primary,
                                thickness = 1.dp,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Floating Action Button — positioned above the bottom nav bar
        FloatingActionButton(
            onClick = { navController.navigate(Screen.CreatePost.route) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = 20.dp,
                    bottom = padding.calculateBottomPadding() + 20.dp
                ),
            shape = CircleShape,
            //containerColor = Color.White,
            containerColor = MaterialTheme.colorScheme.secondary,
            //contentColor = Color(0xFF388E3C),
            contentColor = MaterialTheme.colorScheme.primary,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 6.dp,
                pressedElevation = 10.dp
            )
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Create post",
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostCard(
    post: Post,
    isLiked: Boolean,
    likeCount: Int,
    onLike: () -> Unit,
    onClick: () -> Unit,
    isMod: Boolean = false
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        FlowRow(
            verticalArrangement = Arrangement.Center,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = "Avatar",
                    modifier = Modifier.size(28.dp),
                    //tint = Color.Black
                    tint = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = post.username,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "• ${post.createdDate}",
                    fontSize = 12.sp,
                    //color = Color.Gray
                    color = MaterialTheme.colorScheme.primary
                )
            }
            val filteredTags = post.tags.filter { !it.isStatusTag || isMod }
            val maxVisibleTags = 2
            val displayTags = filteredTags.take(maxVisibleTags)
            val remainingCount = filteredTags.size - maxVisibleTags

            displayTags.forEach { tag ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = tag.color.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = tag.displayName,
                        fontSize = 10.sp,
                        color = tag.color,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            // Make the tag substitute
            if (remainingCount > 0) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "+$remainingCount",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace     // The other font looks really dumb here.

                    )
                }
            }
        }


        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = post.title,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            //color = Color.Black
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = post.body,
            fontSize = 13.sp,
            //color = Color.DarkGray
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )

        if (post.hasImage) {
            Spacer(modifier = Modifier.height(8.dp))
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(post.imageUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = "Post image",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 160.dp, height = 110.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Like
            Row(
                modifier = Modifier.clickable(onClick = onLike),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Default.ThumbUp else Icons.Outlined.ThumbUp,
                    contentDescription = "Like",
                    modifier = Modifier.size(16.dp),
                    //tint = if (isLiked) Color(0xFF388E3C) else Color.Gray
                    tint = if (isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = likeCount.toString(),
                    fontSize = 12.sp,
                    //color = if (isLiked) Color(0xFF388E3C) else Color.Gray
                    color = if (isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }

            // Comments
            Row(
                modifier = Modifier.clickable(onClick = onClick),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = "Comments",
                    modifier = Modifier.size(16.dp),
                    //tint = Color.Gray
                    tint = MaterialTheme.colorScheme.onSurface
                )
                Text(text = "${post.comments}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface) //color = Color.Gray)
            }

            // Share
            Row(
                modifier = Modifier.clickable {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, post.title)
                        putExtra(
                            Intent.EXTRA_TEXT,
                            "${post.title}\n\n${post.body}\n\n— Shared via My Sustainable City"
                        )
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share post via…"))
                },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "Share",
                    modifier = Modifier.size(16.dp),
                    //tint = Color.Gray
                    tint = MaterialTheme.colorScheme.onSurface
                )
                Text(text = "Share", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface) //color = Color.Gray)
            }
        }
    }
}