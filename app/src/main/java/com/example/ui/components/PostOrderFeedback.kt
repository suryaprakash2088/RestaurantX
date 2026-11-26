package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.Order
import com.example.domain.model.Review
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarmAmberGold

private val quickFeedbackHighlights = listOf(
    "Fresh & Hot",
    "Great Packaging",
    "Authentic Taste",
    "Generous Portions",
    "Fast Delivery"
)

private fun ratingHeadline(rating: Int): String = when (rating) {
    1 -> "Needs Work"
    2 -> "Fair"
    3 -> "Good"
    4 -> "Great!"
    else -> "Outstanding!"
}

private fun composeReviewComment(writtenText: String, selectedHighlights: Set<String>): String {
    val cleanWritten = writtenText.trim()
    val highlightsText = selectedHighlights.joinToString(", ")
    val combined = when {
        cleanWritten.isNotEmpty() && highlightsText.isNotEmpty() -> "$cleanWritten ($highlightsText)"
        cleanWritten.isNotEmpty() -> cleanWritten
        else -> highlightsText
    }
    return combined.take(500)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostOrderFeedbackCard(
    order: Order,
    existingReview: Review? = null,
    isSubmitting: Boolean = false,
    onSubmitFeedback: (Order, Int, String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (order.reviewed || existingReview != null) {
        Card(
            modifier = modifier
                .fillMaxWidth()
                .testTag("post_order_feedback_submitted_card"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = SuccessContainer.copy(alpha = 0.55f)),
            border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Feedback Submitted",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = SuccessGreen
                        )
                    }
                    if (existingReview != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            (1..5).forEach { star ->
                                Icon(
                                    imageVector = if (star <= existingReview.rating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = null,
                                    tint = if (star <= existingReview.rating) WarmAmberGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
                Text(
                    text = existingReview?.comment
                        ?: "Thank you for rating ${order.restaurantName} (${order.orderNumber}). Your review helps other diners.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        return
    }

    var rating by remember(order.id) { mutableIntStateOf(5) }
    var comment by remember(order.id) { mutableStateOf("") }
    var selectedHighlights by remember(order.id) { mutableStateOf(emptySet<String>()) }
    var validationError by remember(order.id) { mutableStateOf<String?>(null) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("post_order_feedback_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RateReview,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "How was your order?",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${order.restaurantName} • ${order.orderNumber}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = ratingHeadline(rating),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                (1..5).forEach { star ->
                    IconButton(
                        onClick = { rating = star },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("feedback_star_$star")
                    ) {
                        Icon(
                            imageVector = if (star <= rating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = "Rate $star stars",
                            tint = if (star <= rating) WarmAmberGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickFeedbackHighlights.forEach { tag ->
                    val isSelected = tag in selectedHighlights
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedHighlights = if (isSelected) selectedHighlights - tag else selectedHighlights + tag
                            validationError = null
                        },
                        label = { Text(tag) }
                    )
                }
            }

            OutlinedTextField(
                value = comment,
                onValueChange = {
                    if (it.length <= 500) {
                        comment = it
                        validationError = null
                    }
                },
                label = { Text("Write your review") },
                placeholder = { Text("Share how the food, flavor, and delivery felt...") },
                minLines = 2,
                maxLines = 4,
                isError = validationError != null,
                supportingText = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(validationError ?: "Visible to diners on restaurant reviews")
                        Text("${comment.length}/500")
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("feedback_comment_input")
            )

            Button(
                onClick = {
                    val finalComment = composeReviewComment(comment, selectedHighlights)
                    if (finalComment.isBlank()) {
                        validationError = "Please write a brief review or select a highlight above."
                    } else {
                        onSubmitFeedback(order, rating, finalComment)
                    }
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("submit_post_order_feedback_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = if (isSubmitting) "Submitting Feedback..." else "Submit Rating & Review",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostOrderFeedbackDialog(
    order: Order,
    onDismiss: () -> Unit,
    onSubmitFeedback: (Order, Int, String) -> Unit
) {
    var rating by remember(order.id) { mutableIntStateOf(5) }
    var comment by remember(order.id) { mutableStateOf("") }
    var selectedHighlights by remember(order.id) { mutableStateOf(emptySet<String>()) }
    var validationError by remember(order.id) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Rate ${order.restaurantName}", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "${order.orderNumber} • ${ratingHeadline(rating)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    (1..5).forEach { star ->
                        IconButton(
                            onClick = { rating = star },
                            modifier = Modifier.testTag("dialog_feedback_star_$star")
                        ) {
                            Icon(
                                imageVector = if (star <= rating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = "$star stars",
                                tint = if (star <= rating) WarmAmberGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickFeedbackHighlights.forEach { tag ->
                        val isSelected = tag in selectedHighlights
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedHighlights = if (isSelected) selectedHighlights - tag else selectedHighlights + tag
                                validationError = null
                            },
                            label = { Text(tag) }
                        )
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = {
                        if (it.length <= 500) {
                            comment = it
                            validationError = null
                        }
                    },
                    label = { Text("Share your dining feedback") },
                    placeholder = { Text("What did you love about this order?") },
                    minLines = 2,
                    maxLines = 4,
                    isError = validationError != null,
                    supportingText = {
                        Text(validationError ?: "${comment.length}/500 characters")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_feedback_comment_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalComment = composeReviewComment(comment, selectedHighlights)
                    if (finalComment.isBlank()) {
                        validationError = "Please enter a review or pick a highlight."
                    } else {
                        onSubmitFeedback(order, rating, finalComment)
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("dialog_submit_feedback_button")
            ) {
                Text("Submit Review")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
