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
    /** The Material Symbol `add`. */
    val Add: Painter @Composable get() = painterResource(Res.drawable.ic_add)

    /** The Material Symbol `arrow_back`. */
    val ArrowBack: Painter @Composable get() = painterResource(Res.drawable.ic_arrow_back)

    /** The Material Symbol `arrow_drop_down`. */
    val ArrowDropDown: Painter @Composable get() = painterResource(Res.drawable.ic_arrow_drop_down)

    /** The Material Symbol `attach_file`. */
    val AttachFile: Painter @Composable get() = painterResource(Res.drawable.ic_attach_file)

    /** The Material Symbol `bookmark`. */
    val Bookmark: Painter @Composable get() = painterResource(Res.drawable.ic_bookmark)

    /** The Material Symbol `bookmark`, filled. */
    val BookmarkFilled: Painter @Composable get() = painterResource(Res.drawable.ic_bookmark_filled)

    /** The Material Symbol `calendar_today`. */
    val CalendarToday: Painter @Composable get() = painterResource(Res.drawable.ic_calendar_today)

    /** The Material Symbol `check`. */
    val Check: Painter @Composable get() = painterResource(Res.drawable.ic_check)

    /** The Material Symbol `check_circle`. */
    val CheckCircle: Painter @Composable get() = painterResource(Res.drawable.ic_check_circle)

    /** The Material Symbol `chevron_left`. */
    val ChevronLeft: Painter @Composable get() = painterResource(Res.drawable.ic_chevron_left)

    /** The Material Symbol `chevron_right`. */
    val ChevronRight: Painter @Composable get() = painterResource(Res.drawable.ic_chevron_right)

    /** The Material Symbol `circle`. */
    val Circle: Painter @Composable get() = painterResource(Res.drawable.ic_circle)

    /** The Material Symbol `circle`, filled. */
    val CircleFilled: Painter @Composable get() = painterResource(Res.drawable.ic_circle_filled)

    /** The Material Symbol `close`. */
    val Close: Painter @Composable get() = painterResource(Res.drawable.ic_close)

    /** The Material Symbol `cloud_off`. */
    val CloudOff: Painter @Composable get() = painterResource(Res.drawable.ic_cloud_off)

    /** The Material Symbol `content_copy`. */
    val ContentCopy: Painter @Composable get() = painterResource(Res.drawable.ic_content_copy)

    /** The Material Symbol `delete`. */
    val Delete: Painter @Composable get() = painterResource(Res.drawable.ic_delete)

    /** The Material Symbol `description`. */
    val Description: Painter @Composable get() = painterResource(Res.drawable.ic_description)

    /** The Material Symbol `directions_run`. */
    val DirectionsRun: Painter @Composable get() = painterResource(Res.drawable.ic_directions_run)

    /** The Material Symbol `done_all`. */
    val DoneAll: Painter @Composable get() = painterResource(Res.drawable.ic_done_all)

    /** The Material Symbol `download`. */
    val Download: Painter @Composable get() = painterResource(Res.drawable.ic_download)

    /** The Material Symbol `edit`. */
    val Edit: Painter @Composable get() = painterResource(Res.drawable.ic_edit)

    /** The Material Symbol `error`. */
    val Error: Painter @Composable get() = painterResource(Res.drawable.ic_error)

    /** The Material Symbol `expand_more`. */
    val ExpandMore: Painter @Composable get() = painterResource(Res.drawable.ic_expand_more)

    /** The Material Symbol `favorite`. */
    val Favorite: Painter @Composable get() = painterResource(Res.drawable.ic_favorite)

    /** The Material Symbol `favorite`, filled. */
    val FavoriteFilled: Painter @Composable get() = painterResource(Res.drawable.ic_favorite_filled)

    /** The Material Symbol `filter_list`. */
    val FilterList: Painter @Composable get() = painterResource(Res.drawable.ic_filter_list)

    /** The Material Symbol `flight_takeoff`. */
    val FlightTakeoff: Painter @Composable get() = painterResource(Res.drawable.ic_flight_takeoff)

    /** The Material Symbol `group`. */
    val Group: Painter @Composable get() = painterResource(Res.drawable.ic_group)

    /** The Material Symbol `home`. */
    val Home: Painter @Composable get() = painterResource(Res.drawable.ic_home)

    /** The Material Symbol `home`, filled. */
    val HomeFilled: Painter @Composable get() = painterResource(Res.drawable.ic_home_filled)

    /** The Material Symbol `image`. */
    val Image: Painter @Composable get() = painterResource(Res.drawable.ic_image)

    /** The Material Symbol `inbox`. */
    val Inbox: Painter @Composable get() = painterResource(Res.drawable.ic_inbox)

    /** The Material Symbol `info`. */
    val Info: Painter @Composable get() = painterResource(Res.drawable.ic_info)

    /** The Material Symbol `inventory_2`. */
    val Inventory2: Painter @Composable get() = painterResource(Res.drawable.ic_inventory_2)

    /** The Material Symbol `link`. */
    val Link: Painter @Composable get() = painterResource(Res.drawable.ic_link)

    /** The Material Symbol `local_offer`. */
    val LocalOffer: Painter @Composable get() = painterResource(Res.drawable.ic_local_offer)

    /** The Material Symbol `local_shipping`. */
    val LocalShipping: Painter @Composable get() = painterResource(Res.drawable.ic_local_shipping)

    /** The Material Symbol `lock`. */
    val Lock: Painter @Composable get() = painterResource(Res.drawable.ic_lock)

    /** The Material Symbol `mail`. */
    val Mail: Painter @Composable get() = painterResource(Res.drawable.ic_mail)

    /** The Material Symbol `mail`, filled. */
    val MailFilled: Painter @Composable get() = painterResource(Res.drawable.ic_mail_filled)

    /** The Material Symbol `menu`. */
    val Menu: Painter @Composable get() = painterResource(Res.drawable.ic_menu)

    /** The Material Symbol `mic`. */
    val Mic: Painter @Composable get() = painterResource(Res.drawable.ic_mic)

    /** The Material Symbol `more_vert`. */
    val MoreVert: Painter @Composable get() = painterResource(Res.drawable.ic_more_vert)

    /** The Material Symbol `notifications`. */
    val Notifications: Painter @Composable get() = painterResource(Res.drawable.ic_notifications)

    /** The Material Symbol `palette`. */
    val Palette: Painter @Composable get() = painterResource(Res.drawable.ic_palette)

    /** The Material Symbol `payments`. */
    val Payments: Painter @Composable get() = painterResource(Res.drawable.ic_payments)

    /** The Material Symbol `person`. */
    val Person: Painter @Composable get() = painterResource(Res.drawable.ic_person)

    /** The Material Symbol `person`, filled. */
    val PersonFilled: Painter @Composable get() = painterResource(Res.drawable.ic_person_filled)

    /** The Material Symbol `photo_camera`. */
    val PhotoCamera: Painter @Composable get() = painterResource(Res.drawable.ic_photo_camera)

    /** The Material Symbol `radio_button_unchecked`. */
    val RadioButtonUnchecked: Painter @Composable get() = painterResource(Res.drawable.ic_radio_button_unchecked)

    /** The Material Symbol `receipt_long`. */
    val ReceiptLong: Painter @Composable get() = painterResource(Res.drawable.ic_receipt_long)

    /** The Material Symbol `refresh`. */
    val Refresh: Painter @Composable get() = painterResource(Res.drawable.ic_refresh)

    /** The Material Symbol `remove`. */
    val Remove: Painter @Composable get() = painterResource(Res.drawable.ic_remove)

    /** The Material Symbol `schedule`. */
    val Schedule: Painter @Composable get() = painterResource(Res.drawable.ic_schedule)

    /** The Material Symbol `search`. */
    val Search: Painter @Composable get() = painterResource(Res.drawable.ic_search)

    /** The Material Symbol `search`, filled. */
    val SearchFilled: Painter @Composable get() = painterResource(Res.drawable.ic_search_filled)

    /** The Material Symbol `send`. */
    val Send: Painter @Composable get() = painterResource(Res.drawable.ic_send)

    /** The Material Symbol `settings`. */
    val Settings: Painter @Composable get() = painterResource(Res.drawable.ic_settings)

    /** The Material Symbol `share`. */
    val Share: Painter @Composable get() = painterResource(Res.drawable.ic_share)

    /** The Material Symbol `shopping_cart`. */
    val ShoppingCart: Painter @Composable get() = painterResource(Res.drawable.ic_shopping_cart)

    /** The Material Symbol `star`. */
    val Star: Painter @Composable get() = painterResource(Res.drawable.ic_star)

    /** The Material Symbol `star`, filled. */
    val StarFilled: Painter @Composable get() = painterResource(Res.drawable.ic_star_filled)

    /** The Material Symbol `trending_down`. */
    val TrendingDown: Painter @Composable get() = painterResource(Res.drawable.ic_trending_down)

    /** The Material Symbol `trending_flat`. */
    val TrendingFlat: Painter @Composable get() = painterResource(Res.drawable.ic_trending_flat)

    /** The Material Symbol `trending_up`. */
    val TrendingUp: Painter @Composable get() = painterResource(Res.drawable.ic_trending_up)

    /** The Material Symbol `visibility`. */
    val Visibility: Painter @Composable get() = painterResource(Res.drawable.ic_visibility)

    /** The Material Symbol `visibility_off`. */
    val VisibilityOff: Painter @Composable get() = painterResource(Res.drawable.ic_visibility_off)

    /** The Material Symbol `warning`. */
    val Warning: Painter @Composable get() = painterResource(Res.drawable.ic_warning)
}