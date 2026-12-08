package com.yandey.kmplate.core.designsystem.icon

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.ic_add
import com.yandey.kmplate.core.designsystem.generated.resources.ic_arrow_back
import com.yandey.kmplate.core.designsystem.generated.resources.ic_arrow_drop_down
import com.yandey.kmplate.core.designsystem.generated.resources.ic_attach_file
import com.yandey.kmplate.core.designsystem.generated.resources.ic_bookmark
import com.yandey.kmplate.core.designsystem.generated.resources.ic_bookmark_filled
import com.yandey.kmplate.core.designsystem.generated.resources.ic_calendar_today
import com.yandey.kmplate.core.designsystem.generated.resources.ic_check
import com.yandey.kmplate.core.designsystem.generated.resources.ic_check_circle
import com.yandey.kmplate.core.designsystem.generated.resources.ic_chevron_left
import com.yandey.kmplate.core.designsystem.generated.resources.ic_chevron_right
import com.yandey.kmplate.core.designsystem.generated.resources.ic_circle
import com.yandey.kmplate.core.designsystem.generated.resources.ic_circle_filled
import com.yandey.kmplate.core.designsystem.generated.resources.ic_close
import com.yandey.kmplate.core.designsystem.generated.resources.ic_cloud_off
import com.yandey.kmplate.core.designsystem.generated.resources.ic_content_copy
import com.yandey.kmplate.core.designsystem.generated.resources.ic_delete
import com.yandey.kmplate.core.designsystem.generated.resources.ic_description
import com.yandey.kmplate.core.designsystem.generated.resources.ic_directions_run
import com.yandey.kmplate.core.designsystem.generated.resources.ic_done_all
import com.yandey.kmplate.core.designsystem.generated.resources.ic_download
import com.yandey.kmplate.core.designsystem.generated.resources.ic_edit
import com.yandey.kmplate.core.designsystem.generated.resources.ic_error
import com.yandey.kmplate.core.designsystem.generated.resources.ic_expand_more
import com.yandey.kmplate.core.designsystem.generated.resources.ic_favorite
import com.yandey.kmplate.core.designsystem.generated.resources.ic_favorite_filled
import com.yandey.kmplate.core.designsystem.generated.resources.ic_filter_list
import com.yandey.kmplate.core.designsystem.generated.resources.ic_flight_takeoff
import com.yandey.kmplate.core.designsystem.generated.resources.ic_group
import com.yandey.kmplate.core.designsystem.generated.resources.ic_home
import com.yandey.kmplate.core.designsystem.generated.resources.ic_home_filled
import com.yandey.kmplate.core.designsystem.generated.resources.ic_image
import com.yandey.kmplate.core.designsystem.generated.resources.ic_inbox
import com.yandey.kmplate.core.designsystem.generated.resources.ic_info
import com.yandey.kmplate.core.designsystem.generated.resources.ic_inventory_2
import com.yandey.kmplate.core.designsystem.generated.resources.ic_link
import com.yandey.kmplate.core.designsystem.generated.resources.ic_local_offer
import com.yandey.kmplate.core.designsystem.generated.resources.ic_local_shipping
import com.yandey.kmplate.core.designsystem.generated.resources.ic_lock
import com.yandey.kmplate.core.designsystem.generated.resources.ic_mail
import com.yandey.kmplate.core.designsystem.generated.resources.ic_mail_filled
import com.yandey.kmplate.core.designsystem.generated.resources.ic_menu
import com.yandey.kmplate.core.designsystem.generated.resources.ic_mic
import com.yandey.kmplate.core.designsystem.generated.resources.ic_more_vert
import com.yandey.kmplate.core.designsystem.generated.resources.ic_notifications
import com.yandey.kmplate.core.designsystem.generated.resources.ic_palette
import com.yandey.kmplate.core.designsystem.generated.resources.ic_payments
import com.yandey.kmplate.core.designsystem.generated.resources.ic_person
import com.yandey.kmplate.core.designsystem.generated.resources.ic_person_filled
import com.yandey.kmplate.core.designsystem.generated.resources.ic_photo_camera
import com.yandey.kmplate.core.designsystem.generated.resources.ic_radio_button_unchecked
import com.yandey.kmplate.core.designsystem.generated.resources.ic_receipt_long
import com.yandey.kmplate.core.designsystem.generated.resources.ic_refresh
import com.yandey.kmplate.core.designsystem.generated.resources.ic_remove
import com.yandey.kmplate.core.designsystem.generated.resources.ic_schedule
import com.yandey.kmplate.core.designsystem.generated.resources.ic_search
import com.yandey.kmplate.core.designsystem.generated.resources.ic_search_filled
import com.yandey.kmplate.core.designsystem.generated.resources.ic_send
import com.yandey.kmplate.core.designsystem.generated.resources.ic_settings
import com.yandey.kmplate.core.designsystem.generated.resources.ic_share
import com.yandey.kmplate.core.designsystem.generated.resources.ic_shopping_cart
import com.yandey.kmplate.core.designsystem.generated.resources.ic_star
import com.yandey.kmplate.core.designsystem.generated.resources.ic_star_filled
import com.yandey.kmplate.core.designsystem.generated.resources.ic_trending_down
import com.yandey.kmplate.core.designsystem.generated.resources.ic_trending_flat
import com.yandey.kmplate.core.designsystem.generated.resources.ic_trending_up
import com.yandey.kmplate.core.designsystem.generated.resources.ic_visibility
import com.yandey.kmplate.core.designsystem.generated.resources.ic_visibility_off
import com.yandey.kmplate.core.designsystem.generated.resources.ic_warning
import org.jetbrains.compose.resources.painterResource

/**
 * Every icon of the design system: Material Symbols Rounded (weight 400, optical size 24) by Google, Apache License 2.0,
 * as vector drawables in composeResources/drawable. Names match the spec (AppIcons.<PascalCase of the symbol name>);
 * <Name>Filled is the filled variant, used for selected and rated states. Use these, never Material Icons.
 * The icons that point somewhere (ArrowBack, ChevronLeft/Right, Send, Trending*, DirectionsRun, ReceiptLong) carry
 * `android:autoMirrored`, so they flip in right-to-left layouts; DirectionalIconsTest keeps that list.
 */
object AppIcons {
    val Add: Painter @Composable get() = painterResource(Res.drawable.ic_add)
    val ArrowBack: Painter @Composable get() = painterResource(Res.drawable.ic_arrow_back)
    val ArrowDropDown: Painter @Composable get() = painterResource(Res.drawable.ic_arrow_drop_down)
    val AttachFile: Painter @Composable get() = painterResource(Res.drawable.ic_attach_file)
    val Bookmark: Painter @Composable get() = painterResource(Res.drawable.ic_bookmark)
    val BookmarkFilled: Painter @Composable get() = painterResource(Res.drawable.ic_bookmark_filled)
    val CalendarToday: Painter @Composable get() = painterResource(Res.drawable.ic_calendar_today)
    val Check: Painter @Composable get() = painterResource(Res.drawable.ic_check)
    val CheckCircle: Painter @Composable get() = painterResource(Res.drawable.ic_check_circle)
    val ChevronLeft: Painter @Composable get() = painterResource(Res.drawable.ic_chevron_left)
    val ChevronRight: Painter @Composable get() = painterResource(Res.drawable.ic_chevron_right)
    val Circle: Painter @Composable get() = painterResource(Res.drawable.ic_circle)
    val CircleFilled: Painter @Composable get() = painterResource(Res.drawable.ic_circle_filled)
    val Close: Painter @Composable get() = painterResource(Res.drawable.ic_close)
    val CloudOff: Painter @Composable get() = painterResource(Res.drawable.ic_cloud_off)
    val ContentCopy: Painter @Composable get() = painterResource(Res.drawable.ic_content_copy)
    val Delete: Painter @Composable get() = painterResource(Res.drawable.ic_delete)
    val Description: Painter @Composable get() = painterResource(Res.drawable.ic_description)
    val DirectionsRun: Painter @Composable get() = painterResource(Res.drawable.ic_directions_run)
    val DoneAll: Painter @Composable get() = painterResource(Res.drawable.ic_done_all)
    val Download: Painter @Composable get() = painterResource(Res.drawable.ic_download)
    val Edit: Painter @Composable get() = painterResource(Res.drawable.ic_edit)
    val Error: Painter @Composable get() = painterResource(Res.drawable.ic_error)
    val ExpandMore: Painter @Composable get() = painterResource(Res.drawable.ic_expand_more)
    val Favorite: Painter @Composable get() = painterResource(Res.drawable.ic_favorite)
    val FavoriteFilled: Painter @Composable get() = painterResource(Res.drawable.ic_favorite_filled)
    val FilterList: Painter @Composable get() = painterResource(Res.drawable.ic_filter_list)
    val FlightTakeoff: Painter @Composable get() = painterResource(Res.drawable.ic_flight_takeoff)
    val Group: Painter @Composable get() = painterResource(Res.drawable.ic_group)
    val Home: Painter @Composable get() = painterResource(Res.drawable.ic_home)
    val HomeFilled: Painter @Composable get() = painterResource(Res.drawable.ic_home_filled)
    val Image: Painter @Composable get() = painterResource(Res.drawable.ic_image)
    val Inbox: Painter @Composable get() = painterResource(Res.drawable.ic_inbox)
    val Info: Painter @Composable get() = painterResource(Res.drawable.ic_info)
    val Inventory2: Painter @Composable get() = painterResource(Res.drawable.ic_inventory_2)
    val Link: Painter @Composable get() = painterResource(Res.drawable.ic_link)
    val LocalOffer: Painter @Composable get() = painterResource(Res.drawable.ic_local_offer)
    val LocalShipping: Painter @Composable get() = painterResource(Res.drawable.ic_local_shipping)
    val Lock: Painter @Composable get() = painterResource(Res.drawable.ic_lock)
    val Mail: Painter @Composable get() = painterResource(Res.drawable.ic_mail)
    val MailFilled: Painter @Composable get() = painterResource(Res.drawable.ic_mail_filled)
    val Menu: Painter @Composable get() = painterResource(Res.drawable.ic_menu)
    val Mic: Painter @Composable get() = painterResource(Res.drawable.ic_mic)
    val MoreVert: Painter @Composable get() = painterResource(Res.drawable.ic_more_vert)
    val Notifications: Painter @Composable get() = painterResource(Res.drawable.ic_notifications)
    val Palette: Painter @Composable get() = painterResource(Res.drawable.ic_palette)
    val Payments: Painter @Composable get() = painterResource(Res.drawable.ic_payments)
    val Person: Painter @Composable get() = painterResource(Res.drawable.ic_person)
    val PersonFilled: Painter @Composable get() = painterResource(Res.drawable.ic_person_filled)
    val PhotoCamera: Painter @Composable get() = painterResource(Res.drawable.ic_photo_camera)
    val RadioButtonUnchecked: Painter @Composable get() = painterResource(Res.drawable.ic_radio_button_unchecked)
    val ReceiptLong: Painter @Composable get() = painterResource(Res.drawable.ic_receipt_long)
    val Refresh: Painter @Composable get() = painterResource(Res.drawable.ic_refresh)
    val Remove: Painter @Composable get() = painterResource(Res.drawable.ic_remove)
    val Schedule: Painter @Composable get() = painterResource(Res.drawable.ic_schedule)
    val Search: Painter @Composable get() = painterResource(Res.drawable.ic_search)
    val SearchFilled: Painter @Composable get() = painterResource(Res.drawable.ic_search_filled)
    val Send: Painter @Composable get() = painterResource(Res.drawable.ic_send)
    val Settings: Painter @Composable get() = painterResource(Res.drawable.ic_settings)
    val Share: Painter @Composable get() = painterResource(Res.drawable.ic_share)
    val ShoppingCart: Painter @Composable get() = painterResource(Res.drawable.ic_shopping_cart)
    val Star: Painter @Composable get() = painterResource(Res.drawable.ic_star)
    val StarFilled: Painter @Composable get() = painterResource(Res.drawable.ic_star_filled)
    val TrendingDown: Painter @Composable get() = painterResource(Res.drawable.ic_trending_down)
    val TrendingFlat: Painter @Composable get() = painterResource(Res.drawable.ic_trending_flat)
    val TrendingUp: Painter @Composable get() = painterResource(Res.drawable.ic_trending_up)
    val Visibility: Painter @Composable get() = painterResource(Res.drawable.ic_visibility)
    val VisibilityOff: Painter @Composable get() = painterResource(Res.drawable.ic_visibility_off)
    val Warning: Painter @Composable get() = painterResource(Res.drawable.ic_warning)
}