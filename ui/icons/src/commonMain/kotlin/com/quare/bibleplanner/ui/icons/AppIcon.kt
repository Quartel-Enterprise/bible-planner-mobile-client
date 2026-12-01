package com.quare.bibleplanner.ui.icons

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Update
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppIcon(
    internal val material: () -> ImageVector,
    val sfSymbol: String,
) {
    AccountCircle(
        material = Icons.Default::AccountCircle,
        sfSymbol = "person.crop.circle.fill",
    ),
    ArrowForward(
        material = Icons.AutoMirrored.Filled::ArrowForward,
        sfSymbol = "arrow.forward",
    ),
    AutoAwesome(
        material = Icons.Default::AutoAwesome,
        sfSymbol = "sparkles",
    ),
    Bolt(
        material = Icons.Default::Bolt,
        sfSymbol = "bolt.fill",
    ),
    Bookmarks(
        material = Icons.Default::Bookmarks,
        sfSymbol = "bookmark.fill",
    ),
    Check(
        material = Icons.Default::Check,
        sfSymbol = "checkmark",
    ),
    CheckCircle(
        material = Icons.Default::CheckCircle,
        sfSymbol = "checkmark.circle.fill",
    ),
    ChevronForward(
        material = Icons.AutoMirrored.Filled::KeyboardArrowRight,
        sfSymbol = "chevron.forward",
    ),
    Close(
        material = Icons.Default::Close,
        sfSymbol = "xmark",
    ),
    Delete(
        material = Icons.Default::Delete,
        sfSymbol = "trash",
    ),
    DeleteSweep(
        material = Icons.Default::DeleteSweep,
        sfSymbol = "xmark.bin",
    ),
    Description(
        material = Icons.Default::Description,
        sfSymbol = "text.document",
    ),
    Edit(
        material = Icons.Default::Edit,
        sfSymbol = "pencil",
    ),
    EditNote(
        material = Icons.Default::EditNote,
        sfSymbol = "square.and.pencil",
    ),
    EditCalendar(
        material = Icons.Default::EditCalendar,
        sfSymbol = "calendar.badge.clock",
    ),
    Error(
        material = Icons.Default::Error,
        sfSymbol = "exclamationmark.circle.fill",
    ),
    ExpandLess(
        material = Icons.Default::ExpandLess,
        sfSymbol = "chevron.up",
    ),
    ExpandMore(
        material = Icons.Default::ExpandMore,
        sfSymbol = "chevron.down",
    ),
    Favorite(
        material = Icons.Default::Favorite,
        sfSymbol = "heart.fill",
    ),
    FilterList(
        material = Icons.Default::FilterList,
        sfSymbol = "line.3.horizontal.decrease",
    ),
    GridView(
        material = Icons.Default::GridView,
        sfSymbol = "square.grid.2x2",
    ),
    History(
        material = Icons.Default::History,
        sfSymbol = "clock.arrow.trianglehead.counterclockwise.rotate.90",
    ),
    KeyboardArrowDown(
        material = Icons.Default::KeyboardArrowDown,
        sfSymbol = "chevron.down",
    ),
    KeyboardArrowUp(
        material = Icons.Default::KeyboardArrowUp,
        sfSymbol = "chevron.up",
    ),
    ListView(
        material = Icons.AutoMirrored.Filled::List,
        sfSymbol = "list.bullet",
    ),
    LocalFireDepartment(
        material = Icons.Default::LocalFireDepartment,
        sfSymbol = "flame.fill",
    ),
    Logout(
        material = Icons.AutoMirrored.Filled::Logout,
        sfSymbol = "rectangle.portrait.and.arrow.right",
    ),
    MenuBook(
        material = Icons.AutoMirrored.Filled::MenuBook,
        sfSymbol = "book",
    ),
    MilitaryTech(
        material = Icons.Default::MilitaryTech,
        sfSymbol = "medal.fill",
    ),
    MoreVert(
        material = Icons.Default::MoreVert,
        sfSymbol = "ellipsis",
    ),
    OpenInNew(
        material = Icons.AutoMirrored.Filled::OpenInNew,
        sfSymbol = "arrow.up.right.square",
    ),
    Palette(
        material = Icons.Default::Palette,
        sfSymbol = "paintpalette",
    ),
    PersonRemove(
        material = Icons.Default::PersonRemove,
        sfSymbol = "person.badge.minus",
    ),
    PlayArrow(
        material = Icons.Default::PlayArrow,
        sfSymbol = "play.fill",
    ),
    RateReview(
        material = Icons.Default::RateReview,
        sfSymbol = "star.bubble",
    ),
    Schedule(
        material = Icons.Default::Schedule,
        sfSymbol = "clock",
    ),
    Search(
        material = Icons.Default::Search,
        sfSymbol = "magnifyingglass",
    ),
    Share(
        material = Icons.Default::Share,
        sfSymbol = "square.and.arrow.up",
    ),
    SortByAlpha(
        material = Icons.Default::SortByAlpha,
        sfSymbol = "arrow.up.arrow.down",
    ),
    Star(
        material = Icons.Default::Star,
        sfSymbol = "star.fill",
    ),
    SupportAgent(
        material = Icons.Default::SupportAgent,
        sfSymbol = "questionmark.bubble",
    ),
    Today(
        material = Icons.Default::Today,
        sfSymbol = "calendar",
    ),
    Translate(
        material = Icons.Default::Translate,
        sfSymbol = "translate",
    ),
    TrendingUp(
        material = Icons.AutoMirrored.Filled::TrendingUp,
        sfSymbol = "chart.line.uptrend.xyaxis",
    ),
    Update(
        material = Icons.Default::Update,
        sfSymbol = "arrow.down.app",
    ),
}
