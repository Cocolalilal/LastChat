package me.rerere.rikkahub.ui.components.a2ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Maps semantic A2UI icon identifiers strictly to Material Rounded (`Icons.Rounded.*`)
 * to match LastChat's iconography system.
 */
internal fun resolveA2uiIcon(name: String?): ImageVector {
    val key = name?.trim()?.lowercase()?.replace('-', '_')?.replace(' ', '_') ?: return Icons.Rounded.AutoAwesome
    return when (key) {
        "sparkles", "sparkle", "ai", "magic", "auto_awesome" -> Icons.Rounded.AutoAwesome
        "dashboard", "widget", "ui", "layout" -> Icons.Rounded.DashboardCustomize
        "check", "done" -> Icons.Rounded.Check
        "check_circle", "complete", "completed", "success" -> Icons.Rounded.CheckCircle
        "task", "todo", "checklist" -> Icons.Rounded.TaskAlt
        "close", "cancel" -> Icons.Rounded.Close
        "add", "plus" -> Icons.Rounded.Add
        "remove", "minus" -> Icons.Rounded.Remove
        "edit", "pencil" -> Icons.Rounded.Edit
        "delete", "trash" -> Icons.Rounded.Delete
        "copy", "content_copy" -> Icons.Rounded.ContentCopy
        "share" -> Icons.Rounded.Share
        "download" -> Icons.Rounded.Download
        "refresh", "reload", "sync" -> Icons.Rounded.Refresh
        "send", "submit" -> Icons.AutoMirrored.Rounded.Send
        "arrow_forward", "next", "right" -> Icons.AutoMirrored.Rounded.ArrowForward
        "arrow_back", "back", "left" -> Icons.AutoMirrored.Rounded.ArrowBack
        "chevron_right" -> Icons.Rounded.ChevronRight
        "open_in_new", "external" -> Icons.AutoMirrored.Rounded.OpenInNew
        "fullscreen", "expand" -> Icons.Rounded.Fullscreen
        "search" -> Icons.Rounded.Search
        "filter" -> Icons.Rounded.FilterList
        "tune", "sliders" -> Icons.Rounded.Tune
        "settings", "gear" -> Icons.Rounded.Settings
        "swap", "compare" -> Icons.Rounded.SwapHoriz
        "trending_up", "up", "growth", "profit" -> Icons.AutoMirrored.Rounded.TrendingUp
        "trending_down", "down", "loss" -> Icons.AutoMirrored.Rounded.TrendingDown
        "chart", "line_chart", "show_chart" -> Icons.AutoMirrored.Rounded.ShowChart
        "bar_chart", "bars" -> Icons.Rounded.BarChart
        "pie_chart", "donut" -> Icons.Rounded.PieChart
        "analytics", "stats" -> Icons.Rounded.Analytics
        "insights" -> Icons.Rounded.Insights
        "table" -> Icons.Rounded.TableChart
        "speed", "gauge", "performance" -> Icons.Rounded.Speed
        "wallet", "budget" -> Icons.Rounded.AccountBalanceWallet
        "bank", "finance", "money" -> Icons.Rounded.AccountBalance
        "savings", "piggy" -> Icons.Rounded.Savings
        "credit_card", "card", "payment" -> Icons.Rounded.CreditCard
        "shopping_cart", "cart" -> Icons.Rounded.ShoppingCart
        "shopping_bag", "bag", "shop" -> Icons.Rounded.ShoppingBag
        "calculate", "calculator", "math" -> Icons.Rounded.Calculate
        "calendar", "date" -> Icons.Rounded.CalendarMonth
        "event" -> Icons.Rounded.Event
        "clock", "time", "access_time" -> Icons.Rounded.AccessTime
        "schedule" -> Icons.Rounded.Schedule
        "timer", "stopwatch" -> Icons.Rounded.Timer
        "alarm" -> Icons.Rounded.Alarm
        "flight", "plane", "travel" -> Icons.Rounded.Flight
        "hotel", "bed", "stay" -> Icons.Rounded.Hotel
        "car", "drive", "transport" -> Icons.Rounded.DirectionsCar
        "map" -> Icons.Rounded.Map
        "location", "pin", "place" -> Icons.Rounded.LocationOn
        "explore", "compass" -> Icons.Rounded.Explore
        "globe", "web", "public", "world" -> Icons.Rounded.Public
        "language", "translate" -> Icons.Rounded.Language
        "food", "restaurant", "dining", "meal" -> Icons.Rounded.Restaurant
        "fitness", "workout", "gym" -> Icons.Rounded.FitnessCenter
        "run", "running", "activity" -> Icons.AutoMirrored.Rounded.DirectionsRun
        "fire", "flame", "calories", "streak" -> Icons.Rounded.LocalFireDepartment
        "water", "hydration", "drop" -> Icons.Rounded.WaterDrop
        "heart", "favorite", "health" -> Icons.Rounded.Favorite
        "health_safety", "medical" -> Icons.Rounded.HealthAndSafety
        "sun", "sunny", "weather" -> Icons.Rounded.WbSunny
        "cloud" -> Icons.Rounded.Cloud
        "thermostat", "temp", "temperature" -> Icons.Rounded.Thermostat
        "bolt", "energy", "power", "fast" -> Icons.Rounded.Bolt
        "star", "rating" -> Icons.Rounded.Star
        "thumb_up", "like" -> Icons.Rounded.ThumbUp
        "verified", "badge" -> Icons.Rounded.Verified
        "flag", "goal", "milestone" -> Icons.Rounded.Flag
        "bookmark" -> Icons.Rounded.Bookmark
        "tag", "label" -> Icons.Rounded.Tag
        "category", "grid" -> Icons.Rounded.Category
        "layers", "stack" -> Icons.Rounded.Layers
        "info" -> Icons.Rounded.Info
        "tip", "lightbulb", "idea" -> Icons.Rounded.Lightbulb
        "tips", "tips_and_updates" -> Icons.Rounded.TipsAndUpdates
        "warning", "alert" -> Icons.Rounded.WarningAmber
        "error" -> Icons.Rounded.ErrorOutline
        "help", "question" -> Icons.AutoMirrored.Rounded.HelpOutline
        "code" -> Icons.Rounded.Code
        "terminal", "console", "shell" -> Icons.Rounded.Terminal
        "memory", "cpu", "chip" -> Icons.Rounded.Memory
        "build", "tool", "wrench" -> Icons.Rounded.Build
        "plugin", "extension", "mcp" -> Icons.Rounded.Extension
        "science", "lab" -> Icons.Rounded.Science
        "school", "learn", "study", "education" -> Icons.Rounded.School
        "book", "read" -> Icons.Rounded.Book
        "doc", "document", "description", "note" -> Icons.Rounded.Description
        "folder" -> Icons.Rounded.Folder
        "link" -> Icons.Rounded.Link
        "lock", "security" -> Icons.Rounded.Lock
        "key" -> Icons.Rounded.Key
        "email", "mail" -> Icons.Rounded.Email
        "notifications", "bell" -> Icons.Rounded.Notifications
        "person", "user", "profile" -> Icons.Rounded.Person
        "group", "team", "people" -> Icons.Rounded.Group
        "home" -> Icons.Rounded.Home
        "work", "briefcase", "job" -> Icons.Rounded.Work
        "palette", "design", "color" -> Icons.Rounded.Palette
        "image", "photo" -> Icons.Rounded.Image
        "music", "audio" -> Icons.Rounded.MusicNote
        "movie", "video" -> Icons.Rounded.Movie
        "play" -> Icons.Rounded.PlayArrow
        "pause" -> Icons.Rounded.Pause
        else -> Icons.Rounded.AutoAwesome
    }
}
