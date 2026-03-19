package com.team45.mysustainablecity.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.team45.mysustainablecity.ui.theme.Background
import com.team45.mysustainablecity.viewmodel.DiscoverViewModel

@Composable
fun PostScreen(
    discoverViewModel: DiscoverViewModel,
    innerNavController: NavHostController,
    postID: String?,
    paddingValues: PaddingValues
) {
    val post by discoverViewModel.observePost(postID).collectAsState(null)


    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
    ) {

        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF2E7D32))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {

                }
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconButton(
                    onClick = {

                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreHoriz,
                        contentDescription = "Back",
                        tint = Color.White
                    )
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
                .padding(paddingValues)
        ) {

            // Title
            Text(
                text = post?.title ?: "Such a beautiful park",
                style = MaterialTheme.typography.titleLarge
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Description
            Text(
                text = post?.description
                    ?: "Park near estate. A beautiful place to take your kids. Had a great time here last night.",
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Image placeholder
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.LightGray),
                contentAlignment = Alignment.Center
            ) {
                Text("Image")
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Likes row
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("👍")
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${post?.likes ?: 103}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Divider()

            Spacer(modifier = Modifier.height(12.dp))

            // Comments (fake list for now)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

                CommentItem(
                    username = "BigManCurry11",
                    time = "1 hr ago",
                    comment = "Yeah been there with my friends, really cute place to be!"
                )

                CommentItem(
                    username = "Rob",
                    time = "45 min ago",
                    comment = "Love that place!!! Great for a run and there’s a cheap coffee shop nearby."
                )

                CommentItem(
                    username = "Mathew",
                    time = "2 hr ago",
                    comment = "Yeah been there with my friends, really cute place to be!"
                )

                CommentItem(
                    username = "MonkeyBusiness",
                    time = "1 hr ago",
                    comment = "Yeah been there with my friends, really cute place to be!"
                )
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
            Text("👤")
            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = username,
                style = MaterialTheme.typography.bodyMedium,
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