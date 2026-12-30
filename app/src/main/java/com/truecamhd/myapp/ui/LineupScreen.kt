package com.truecamhd.myapp.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.truecamhd.myapp.data.ApiClient
import com.truecamhd.myapp.data.ChannelItem
import com.truecamhd.myapp.data.UnauthorizedException
import kotlinx.coroutines.launch

@Composable
fun LineupScreen(
    token: String,
    onUnauthorized: () -> Unit
) {
    val scope = rememberCoroutineScope()

    var channels by remember { mutableStateOf<List<ChannelItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }

    fun loadChannels() {
        isLoading = true
        errorMessage = null
        scope.launch {
            try {
                val res = ApiClient.getChannels(token)
                channels = res.resolvedChannels
            } catch (_: UnauthorizedException) {
                onUnauthorized()
            } catch (e: Exception) {
                errorMessage = e.message ?: "Unable to fetch channel lineup."
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(token) {
        loadChannels()
    }

    val categories = remember(channels) {
        val dynamic = channels.map { it.resolvedCategory.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
        buildList {
            add("All")
            if (channels.any { it.isHdChannel }) add("HD")
            addAll(dynamic)
        }
    }

    val filteredChannels = remember(channels, searchQuery, selectedFilter) {
        val q = searchQuery.trim().lowercase()
        channels.filter { item ->
            val matchesFilter = when (selectedFilter) {
                "All" -> true
                "HD" -> item.isHdChannel
                else -> item.resolvedCategory.equals(selectedFilter, ignoreCase = true)
            }
            val matchesQuery = q.isBlank() ||
                item.resolvedName.lowercase().contains(q) ||
                item.resolvedNumber.lowercase().contains(q) ||
                item.resolvedCategory.lowercase().contains(q) ||
                item.language.orEmpty().lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    val hdCount = remember(channels) { channels.count { it.isHdChannel } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBg)
    ) {
        // Header strip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(listOf(BrandNavy, BrandBlue))
                )
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Channel Lineup",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isLoading) {
                            "Loading available channels..."
                        } else {
                            "${channels.size} channels • $hdCount HD"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    )
                }

                IconButton(
                    onClick = { loadChannels() },
                    enabled = !isLoading
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh channels",
                        tint = Color.White
                    )
                }
            }
        }

        // Search input
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardWhite)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search channel name, number, language...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = BrandBlue
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = TextSecondary
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BrandBlue,
                    unfocusedBorderColor = BorderSoft,
                    focusedContainerColor = SurfaceBg,
                    unfocusedContainerColor = SurfaceBg
                )
            )

            if (categories.size > 1) {
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categories) { category ->
                        val selected = selectedFilter == category
                        FilterChip(
                            selected = selected,
                            onClick = { selectedFilter = category },
                            label = {
                                Text(
                                    text = category,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color.White else TextPrimary
                                    )
                                )
                            },
                            leadingIcon = if (category == "HD") {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Hd,
                                        contentDescription = null,
                                        tint = if (selected) Color.White else BrandBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            shape = RoundedCornerShape(100.dp),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = BorderSoft,
                                selectedBorderColor = BrandBlue
                            ),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = CardWhite,
                                selectedContainerColor = BrandBlue
                            )
                        )
                    }
                }
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp),
            color = BorderSoft
        ) {}

        when {
            isLoading -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(8) {
                        PremiumCard(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ShimmerBlock(modifier = Modifier.size(46.dp), cornerRadius = 12.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    ShimmerBlock(
                                        modifier = Modifier
                                            .fillMaxWidth(0.55f)
                                            .height(16.dp),
                                        cornerRadius = 6.dp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    ShimmerBlock(
                                        modifier = Modifier
                                            .fillMaxWidth(0.35f)
                                            .height(12.dp),
                                        cornerRadius = 6.dp
                                    )
                                }
                                ShimmerBlock(
                                    modifier = Modifier
                                        .width(38.dp)
                                        .height(22.dp),
                                    cornerRadius = 100.dp
                                )
                            }
                        }
                    }
                }
            }

            errorMessage != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    ErrorStateCard(
                        title = "Channel lineup unavailable",
                        message = errorMessage.orEmpty(),
                        onRetry = { loadChannels() }
                    )
                }
            }

            filteredChannels.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    EmptyStateCard(
                        icon = Icons.Rounded.LiveTv,
                        title = if (channels.isEmpty()) "No channels listed yet" else "No matching channels",
                        message = if (channels.isEmpty()) {
                            "Check back shortly or tap refresh to reload your package lineup."
                        } else {
                            "Try clearing your search or choosing a different category filter."
                        },
                        actionLabel = if (channels.isNotEmpty()) "Clear Filters" else "Refresh",
                        onActionClick = {
                            if (channels.isNotEmpty()) {
                                searchQuery = ""
                                selectedFilter = "All"
                            } else {
                                loadChannels()
                            }
                        }
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredChannels, key = { "${it.resolvedNumber}-${it.resolvedName}" }) { channel ->
                        ChannelRowCard(channel = channel)
                    }
                    item { Spacer(modifier = Modifier.height(12.dp)) }
                }
            }
        }
    }
}

@Composable
private fun ChannelRowCard(channel: ChannelItem) {
    PremiumCard(
        cornerRadius = 16.dp,
        elevation = 0.5.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Channel number badge
            Surface(
                modifier = Modifier
                    .width(50.dp)
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                color = BrandBlueSoft,
                border = BorderStroke(1.dp, BrandBlueTint)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = channel.resolvedNumber,
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = BrandNavy,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.resolvedName,
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                val meta = buildList {
                    add(channel.resolvedCategory)
                    channel.language?.takeIf { it.isNotBlank() }?.let { add(it) }
                    channel.packageName?.takeIf { it.isNotBlank() }?.let { add(it) }
                }.joinToString(" • ")
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (channel.isHdChannel) {
                StatusPill(
                    text = channel.quality?.takeIf { it.isNotBlank() }?.uppercase() ?: "HD",
                    containerColor = BrandNavy,
                    contentColor = Color.White
                )
            }
        }
    }
}
