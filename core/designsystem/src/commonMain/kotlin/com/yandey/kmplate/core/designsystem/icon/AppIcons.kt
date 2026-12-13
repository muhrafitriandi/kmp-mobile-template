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
public object AppIcons {
    public val Add: Painter @Composable get() = painterResource(Res.drawable.ic_add)
    public val ArrowBack: Painter @Composable get() = painterResource(Res.drawable.ic_arrow_back)
    public val ArrowDropDown: Painter @Composable get() = painterResource(Res.drawable.ic_arrow_drop_down)
    public val AttachFile: Painter @Composable get() = painterResource(Res.drawable.ic_attach_file)
    public val Bookmark: Painter @Composable get() = painterResource(Res.drawable.ic_bookmark)
    public val BookmarkFilled: Painter @Composable get() = painterResource(Res.drawable.ic_bookmark_filled)
    public val CalendarToday: Painter @Composable get() = painterResource(Res.drawable.ic_calendar_today)
    public val Check: Painter @Composable get() = painterResource(Res.drawable.ic_check)
    public val CheckCircle: Painter @Composable get() = painterResource(Res.drawable.ic_check_circle)
    public val ChevronLeft: Painter @Composable get() = painterResource(Res.drawable.ic_chevron_left)
    public val ChevronRight: Painter @Composable get() = painterResource(Res.drawable.ic_chevron_right)
    public val Circle: Painter @Composable get() = painterResource(Res.drawable.ic_circle)
    public val CircleFilled: Painter @Composable get() = painterResource(Res.drawable.ic_circle_filled)
    public val Close: Painter @Composable get() = painterResource(Res.drawable.ic_close)
    public val CloudOff: Painter @Composable get() = painterResource(Res.drawable.ic_cloud_off)
    public val ContentCopy: Painter @Composable get() = painterResource(Res.drawable.ic_content_copy)
    public val Delete: Painter @Composable get() = painterResource(Res.drawable.ic_delete)
    public val Description: Painter @Composable get() = painterResource(Res.drawable.ic_description)
    public val DirectionsRun: Painter @Composable get() = painterResource(Res.drawable.ic_directions_run)
    public val DoneAll: Painter @Composable get() = painterResource(Res.drawable.ic_done_all)
    public val Download: Painter @Composable get() = painterResource(Res.drawable.ic_download)
    public val Edit: Painter @Composable get() = painterResource(Res.drawable.ic_edit)
    public val Error: Painter @Composable get() = painterResource(Res.drawable.ic_error)
    public val ExpandMore: Painter @Composable get() = painterResource(Res.drawable.ic_expand_more)
    public val Favorite: Painter @Composable get() = painterResource(Res.drawable.ic_favorite)
    public val FavoriteFilled: Painter @Composable get() = painterResource(Res.drawable.ic_favorite_filled)
    public val FilterList: Painter @Composable get() = painterResource(Res.drawable.ic_filter_list)
    public val FlightTakeoff: Painter @Composable get() = painterResource(Res.drawable.ic_flight_takeoff)
    public val Group: Painter @Composable get() = painterResource(Res.drawable.ic_group)
    public val Home: Painter @Composable get() = painterResource(Res.drawable.ic_home)
    public val HomeFilled: Painter @Composable get() = painterResource(Res.drawable.ic_home_filled)
    public val Image: Painter @Composable get() = painterResource(Res.drawable.ic_image)
    public val Inbox: Painter @Composable get() = painterResource(Res.drawable.ic_inbox)
    public val Info: Painter @Composable get() = painterResource(Res.drawable.ic_info)
    public val Inventory2: Painter @Composable get() = painterResource(Res.drawable.ic_inventory_2)
    public val Link: Painter @Composable get() = painterResource(Res.drawable.ic_link)
    public val LocalOffer: Painter @Composable get() = painterResource(Res.drawable.ic_local_offer)
    public val LocalShipping: Painter @Composable get() = painterResource(Res.drawable.ic_local_shipping)
    public val Lock: Painter @Composable get() = painterResource(Res.drawable.ic_lock)
    public val Mail: Painter @Composable get() = painterResource(Res.drawable.ic_mail)
    public val MailFilled: Painter @Composable get() = painterResource(Res.drawable.ic_mail_filled)
    public val Menu: Painter @Composable get() = painterResource(Res.drawable.ic_menu)
    public val Mic: Painter @Composable get() = painterResource(Res.drawable.ic_mic)
    public val MoreVert: Painter @Composable get() = painterResource(Res.drawable.ic_more_vert)
    public val Notifications: Painter @Composable get() = painterResource(Res.drawable.ic_notifications)
    public val Palette: Painter @Composable get() = painterResource(Res.drawable.ic_palette)
    public val Payments: Painter @Composable get() = painterResource(Res.drawable.ic_payments)
    public val Person: Painter @Composable get() = painterResource(Res.drawable.ic_person)
    public val PersonFilled: Painter @Composable get() = painterResource(Res.drawable.ic_person_filled)
    public val PhotoCamera: Painter @Composable get() = painterResource(Res.drawable.ic_photo_camera)
    public val RadioButtonUnchecked: Painter @Composable get() = painterResource(Res.drawable.ic_radio_button_unchecked)
    public val ReceiptLong: Painter @Composable get() = painterResource(Res.drawable.ic_receipt_long)
    public val Refresh: Painter @Composable get() = painterResource(Res.drawable.ic_refresh)
    public val Remove: Painter @Composable get() = painterResource(Res.drawable.ic_remove)
    public val Schedule: Painter @Composable get() = painterResource(Res.drawable.ic_schedule)
    public val Search: Painter @Composable get() = painterResource(Res.drawable.ic_search)
    public val SearchFilled: Painter @Composable get() = painterResource(Res.drawable.ic_search_filled)
    public val Send: Painter @Composable get() = painterResource(Res.drawable.ic_send)
    public val Settings: Painter @Composable get() = painterResource(Res.drawable.ic_settings)
    public val Share: Painter @Composable get() = painterResource(Res.drawable.ic_share)
    public val ShoppingCart: Painter @Composable get() = painterResource(Res.drawable.ic_shopping_cart)
    public val Star: Painter @Composable get() = painterResource(Res.drawable.ic_star)
    public val StarFilled: Painter @Composable get() = painterResource(Res.drawable.ic_star_filled)
    public val TrendingDown: Painter @Composable get() = painterResource(Res.drawable.ic_trending_down)
    public val TrendingFlat: Painter @Composable get() = painterResource(Res.drawable.ic_trending_flat)
    public val TrendingUp: Painter @Composable get() = painterResource(Res.drawable.ic_trending_up)
    public val Visibility: Painter @Composable get() = painterResource(Res.drawable.ic_visibility)
    public val VisibilityOff: Painter @Composable get() = painterResource(Res.drawable.ic_visibility_off)
    public val Warning: Painter @Composable get() = painterResource(Res.drawable.ic_warning)
}