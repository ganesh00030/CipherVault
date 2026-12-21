package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.NoteEnvelopeCodec
import com.example.data.model.NoteImageAttachment
import com.example.services.ImageAttachmentService
import com.example.ui.theme.CyberSlateElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VaultCrimson

@Composable
fun ImageAttachmentsSection(
    images: List<NoteImageAttachment>,
    isLoadingImage: Boolean,
    accentColor: Color,
    onAddImageClick: () -> Unit,
    onRemoveImage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var previewImage by remember { mutableStateOf<NoteImageAttachment?>(null) }
    val canAddMore = images.size < NoteEnvelopeCodec.MAX_ATTACHMENTS_PER_NOTE

    Column(
        modifier = modifier
            .fillMaxWidth()
            .frostedGlassCard(accentColor = accentColor, cornerRadius = 16)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Image,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Encrypted Images (${images.size}/${NoteEnvelopeCodec.MAX_ATTACHMENTS_PER_NOTE})",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                )
            }
            Surface(
                onClick = { if (canAddMore && !isLoadingImage) onAddImageClick() },
                enabled = canAddMore && !isLoadingImage,
                shape = RoundedCornerShape(10.dp),
                color = if (canAddMore) accentColor.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.06f),
                border = BorderStroke(
                    1.dp,
                    if (canAddMore) accentColor.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.12f),
                ),
                modifier = Modifier.testTag("editor_add_image_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (isLoadingImage) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = accentColor,
                            modifier = Modifier.size(14.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            tint = if (canAddMore) accentColor else TextMuted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Text(
                        text = if (isLoadingImage) "Encrypting…" else "Attach",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (canAddMore) accentColor else TextMuted,
                    )
                }
            }
        }

        if (images.isEmpty()) {
            Text(
                text = "Attach photos via Android Photo Picker. Images are compressed and AES-256-GCM encrypted inside this note.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
            )
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                items(images, key = { it.id }) { img ->
                    val bitmap = remember(img.id, img.base64Data) {
                        ImageAttachmentService.decodeBitmap(img)?.asImageBitmap()
                    }
                    Box(
                        modifier = Modifier
                            .width(104.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.45f))
                            .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .clickable { previewImage = img },
                    ) {
                        Column {
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap,
                                    contentDescription = img.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(82.dp),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(82.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Image, contentDescription = null, tint = TextMuted)
                                }
                            }
                            Text(
                                text = ImageAttachmentService.formatByteSize(img.sizeBytes),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(ObsidianVoid.copy(alpha = 0.78f))
                                .clickable { onRemoveImage(img.id) }
                                .testTag("remove_image_${img.id}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove image",
                                tint = VaultCrimson,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    previewImage?.let { img ->
        val fullBitmap = remember(img.id, img.base64Data) {
            ImageAttachmentService.decodeBitmap(img)?.asImageBitmap()
        }
        Dialog(
            onDismissRequest = { previewImage = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                color = CyberSlateElevated.copy(alpha = 0.96f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = img.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${ImageAttachmentService.formatByteSize(img.sizeBytes)} · AES-256-GCM",
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor,
                            )
                        }
                        IconButton(onClick = { previewImage = null }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close preview",
                                tint = TextSecondary,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (fullBitmap != null) {
                        Image(
                            bitmap = fullBitmap,
                            contentDescription = img.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 460.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.Black),
                        )
                    }
                }
            }
        }
    }
}
