package com.spiderbiggen.tazza.presentation

import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.error_bag_not_found
import com.spiderbiggen.tazza.presentation.resources.error_bean_not_found
import com.spiderbiggen.tazza.presentation.resources.error_brew_not_found
import com.spiderbiggen.tazza.presentation.resources.error_file_not_saved
import com.spiderbiggen.tazza.presentation.resources.error_gear_not_found
import com.spiderbiggen.tazza.presentation.resources.error_in_use
import com.spiderbiggen.tazza.presentation.resources.error_login_expired
import com.spiderbiggen.tazza.presentation.resources.error_method_not_found
import com.spiderbiggen.tazza.presentation.resources.error_not_a_shop
import com.spiderbiggen.tazza.presentation.resources.error_not_in_catalog
import com.spiderbiggen.tazza.presentation.resources.error_photo_unusable
import com.spiderbiggen.tazza.presentation.resources.error_recipe_not_found
import com.spiderbiggen.tazza.presentation.resources.error_shop_read_again
import com.spiderbiggen.tazza.presentation.resources.error_shop_unavailable
import com.spiderbiggen.tazza.presentation.resources.error_too_many_attempts
import com.spiderbiggen.tazza.presentation.resources.error_unavailable
import com.spiderbiggen.tazza.presentation.resources.error_unknown
import com.spiderbiggen.tazza.presentation.resources.error_used_by_others
import com.spiderbiggen.tazza.presentation.resources.error_wrong_credentials
import org.jetbrains.compose.resources.StringResource

/** What a screen tells the user about a failure. It never carries the technical cause. */
internal enum class ErrorMessage(val resource: StringResource) {
    Unavailable(Res.string.error_unavailable),
    BeanNotFound(Res.string.error_bean_not_found),
    BagNotFound(Res.string.error_bag_not_found),
    BrewNotFound(Res.string.error_brew_not_found),
    RecipeNotFound(Res.string.error_recipe_not_found),
    MethodNotFound(Res.string.error_method_not_found),
    GearNotFound(Res.string.error_gear_not_found),
    /** A shared row that no longer exists. */
    NotInCatalog(Res.string.error_not_in_catalog),
    /** A shared row that the user may not change any more. */
    UsedByOthers(Res.string.error_used_by_others),
    /** Something that cannot be deleted because it is used. */
    InUse(Res.string.error_in_use),
    LoginExpired(Res.string.error_login_expired),
    WrongCredentials(Res.string.error_wrong_credentials),
    /** More logins than the server allows in a short time. */
    TooManyAttempts(Res.string.error_too_many_attempts),
    /** A file that the phone or the server cannot use as a photo. */
    PhotoUnusable(Res.string.error_photo_unusable),
    /** An address that does not lead to a Shopify shop. */
    NotAShop(Res.string.error_not_a_shop),
    /** A shop that refuses or does not answer. */
    ShopUnavailable(Res.string.error_shop_unavailable),
    /** The server no longer has what it read from a shop. */
    ShopReadAgain(Res.string.error_shop_read_again),
    /** An export that could not be written, for example because the storage is full. */
    FileNotSaved(Res.string.error_file_not_saved),
    Unknown(Res.string.error_unknown),
}

/** What is left of an error after a login, which solves [ErrorMessage.LoginExpired]. */
internal fun ErrorMessage?.afterLogin(): ErrorMessage? = takeIf { it != ErrorMessage.LoginExpired }

/**
 * Maps an error to what the user is told. Pass [notFound] when a missing row has a message of its
 * own.
 */
internal fun DomainError.toErrorMessage(
    notFound: ErrorMessage = ErrorMessage.Unknown
): ErrorMessage =
    when (this) {
        is DomainError.Unavailable -> ErrorMessage.Unavailable
        DomainError.NotFound -> notFound
        DomainError.TooManyRequests -> ErrorMessage.TooManyAttempts
        DomainError.Unauthorized,
        DomainError.Forbidden,
        DomainError.InUse,
        is DomainError.Invalid,
        is DomainError.Unexpected -> ErrorMessage.Unknown
    }

/**
 * Like [toErrorMessage], for requests that need a login: the server no longer accepts the token.
 */
internal fun DomainError.toPersonalErrorMessage(
    notFound: ErrorMessage = ErrorMessage.Unknown
): ErrorMessage =
    if (this == DomainError.Unauthorized) ErrorMessage.LoginExpired else toErrorMessage(notFound)

/** Like [toPersonalErrorMessage], for loading, storing or deleting a row of the shared catalog. */
internal fun DomainError.toCatalogErrorMessage(notFound: ErrorMessage): ErrorMessage =
    when (this) {
        DomainError.Forbidden -> ErrorMessage.UsedByOthers
        DomainError.InUse -> ErrorMessage.InUse
        else -> toPersonalErrorMessage(notFound)
    }
