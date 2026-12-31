package org.example.subscriptioncalendar.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tram
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.ui.graphics.vector.ImageVector
import org.example.subscriptioncalendar.core.RenewalKind
import org.example.subscriptioncalendar.core.SubscriptionCategory

/**
 * Category glyphs drawn next to the month breakdown, mapped from
 * [RenewalKind] to Material icons.
 */
val RenewalKind.symbol: ImageVector
    get() = when (this) {
        RenewalKind.MEMBERSHIP -> Icons.Filled.ConfirmationNumber
        RenewalKind.MUSIC -> Icons.Filled.MusicNote
        RenewalKind.FILM -> Icons.Filled.SmartDisplay
        RenewalKind.BOOKS -> Icons.AutoMirrored.Filled.MenuBook
        RenewalKind.FITNESS -> Icons.Filled.DirectionsRun
        RenewalKind.CLOUD -> Icons.Filled.Cloud
        RenewalKind.TOOLS -> Icons.Filled.Build
        RenewalKind.HOME -> Icons.Filled.Home
        RenewalKind.GAMES -> Icons.Filled.SportsEsports
        RenewalKind.TRAVEL -> Icons.Filled.Tram
    }

/**
 * Material icon for a fine-grained [SubscriptionCategory]. Unknown categories
 * draw their merchant initial instead (see [SubscriptionIcon]), hence the
 * nullable result.
 */
val SubscriptionCategory.symbol: ImageVector?
    get() = when (this) {
        SubscriptionCategory.MUSIC -> Icons.Filled.MusicNote
        SubscriptionCategory.VIDEO -> Icons.Filled.SmartDisplay
        SubscriptionCategory.GAMING -> Icons.Filled.SportsEsports
        SubscriptionCategory.READING -> Icons.AutoMirrored.Filled.MenuBook
        SubscriptionCategory.FITNESS -> Icons.Filled.FitnessCenter
        SubscriptionCategory.CLOUD_STORAGE -> Icons.Filled.Cloud
        SubscriptionCategory.SOFTWARE -> Icons.Filled.Apps
        SubscriptionCategory.WELLNESS -> Icons.Filled.Eco
        SubscriptionCategory.LEARNING -> Icons.Filled.School
        SubscriptionCategory.NEWS -> Icons.Filled.Newspaper
        SubscriptionCategory.DELIVERY -> Icons.Filled.LocalShipping
        SubscriptionCategory.INTERNET -> Icons.Filled.Wifi
        SubscriptionCategory.TRAVEL -> Icons.Filled.Flight
        SubscriptionCategory.MEMBERSHIP -> Icons.Filled.People
        SubscriptionCategory.HOME -> Icons.Filled.Home
        SubscriptionCategory.UNKNOWN -> null
    }
