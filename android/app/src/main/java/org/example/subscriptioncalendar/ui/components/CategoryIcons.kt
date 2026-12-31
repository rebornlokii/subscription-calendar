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
import androidx.compose.material.icons.filled.PlayRectangle
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tram
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.ui.graphics.vector.ImageVector
import org.example.subscriptioncalendar.core.RenewalKind
import org.example.subscriptioncalendar.core.SubscriptionCategory

/**
 * Port of the `symbol` mapping on `RenewalKind` in Renewal.swift: the build 8
 * category glyphs, drawn next to the month breakdown. The SF Symbol names
 * from the Swift source are kept in the comments for traceability.
 */
val RenewalKind.symbol: ImageVector
    get() = when (this) {
        // membership — SF "ticket"
        RenewalKind.MEMBERSHIP -> Icons.Filled.ConfirmationNumber
        // music — SF "music.note"
        RenewalKind.MUSIC -> Icons.Filled.MusicNote
        // film — SF "play.rectangle"
        RenewalKind.FILM -> Icons.Filled.PlayRectangle
        // books — SF "book.closed"
        RenewalKind.BOOKS -> Icons.AutoMirrored.Filled.MenuBook
        // fitness — SF "figure.run"
        RenewalKind.FITNESS -> Icons.Filled.DirectionsRun
        // cloud — SF "cloud"
        RenewalKind.CLOUD -> Icons.Filled.Cloud
        // tools — SF "wrench.and.screwdriver"
        RenewalKind.TOOLS -> Icons.Filled.Build
        // home — SF "house"
        RenewalKind.HOME -> Icons.Filled.Home
        // games — SF "gamecontroller"
        RenewalKind.GAMES -> Icons.Filled.SportsEsports
        // travel — SF "tram"
        RenewalKind.TRAVEL -> Icons.Filled.Tram
    }

/**
 * Port of the `symbol` mapping on `SubscriptionCategory` in
 * SubscriptionCategory.swift. Unknown stickers draw their merchant initial
 * instead (see [SubscriptionIcon]), hence the nullable result.
 */
val SubscriptionCategory.symbol: ImageVector?
    get() = when (this) {
        // music — SF "music.note"
        SubscriptionCategory.MUSIC -> Icons.Filled.MusicNote
        // video — SF "play.rectangle.fill"
        SubscriptionCategory.VIDEO -> Icons.Filled.PlayRectangle
        // gaming — SF "gamecontroller.fill"
        SubscriptionCategory.GAMING -> Icons.Filled.SportsEsports
        // reading — SF "book.fill"
        SubscriptionCategory.READING -> Icons.AutoMirrored.Filled.MenuBook
        // fitness — SF "dumbbell.fill"
        SubscriptionCategory.FITNESS -> Icons.Filled.FitnessCenter
        // cloudStorage — SF "cloud.fill"
        SubscriptionCategory.CLOUD_STORAGE -> Icons.Filled.Cloud
        // software — SF "app.badge.fill"
        SubscriptionCategory.SOFTWARE -> Icons.Filled.Apps
        // wellness — SF "leaf.fill"
        SubscriptionCategory.WELLNESS -> Icons.Filled.Eco
        // learning — SF "graduationcap.fill"
        SubscriptionCategory.LEARNING -> Icons.Filled.School
        // news — SF "newspaper.fill"
        SubscriptionCategory.NEWS -> Icons.Filled.Newspaper
        // delivery — SF "shippingbox.fill"
        SubscriptionCategory.DELIVERY -> Icons.Filled.LocalShipping
        // internet — SF "wifi"
        SubscriptionCategory.INTERNET -> Icons.Filled.Wifi
        // travel — SF "airplane"
        SubscriptionCategory.TRAVEL -> Icons.Filled.Flight
        // membership — SF "person.2.fill"
        SubscriptionCategory.MEMBERSHIP -> Icons.Filled.People
        // home — SF "house.fill"
        SubscriptionCategory.HOME -> Icons.Filled.Home
        // unknown — no SF Symbol
        SubscriptionCategory.UNKNOWN -> null
    }
