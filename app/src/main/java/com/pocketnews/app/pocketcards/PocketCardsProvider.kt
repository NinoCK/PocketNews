package com.pocketnews.app.pocketcards

import android.app.PendingIntent
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Bundle
import androidx.core.graphics.scale
import com.pocketnews.app.MainActivity
import com.pocketnews.app.R
import com.pocketnews.app.appContainer
import com.pocketnews.app.provider.FeedThumbnails
import com.pocketnews.app.provider.isArticleId
import com.pocketnews.app.provider.uiResources
import com.pocketnews.app.util.relativeTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * PocketNews's Pocket cards for the phone's home app (`docs/contracts/pocket-cards.md`, version 1):
 * one card, [PocketCardsContract.CARD_SAVED], with the newest saved stories.
 *
 * Saved stories are private, so this is opt-in: until the user switches on "Show saved stories in
 * PocketLauncher" the reply is an empty list. Even then only the home app may ask (no permission
 * attribute: [isHomeApp] checks the caller of every call), and only titles, sources, dates and
 * thumbnails already on the phone are offered; notes and texts are never read. Nothing here uses
 * the network.
 */
class PocketCardsProvider : ContentProvider() {

    private val container get() = requireNotNull(context).appContainer
    private val thumbnails by lazy { FeedThumbnails(requireNotNull(context).applicationContext, container.database.feedDao()) }

    override fun onCreate(): Boolean = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        val ctx = context ?: return null
        if (!isHomeApp(callingPackage, homePackage(ctx))) {
            throw SecurityException("Pocket cards are for the home app only")
        }
        return when (method) {
            PocketCardsContract.METHOD_CARDS -> cards(ctx)
            else -> null
        }
    }

    /** The package of the default home app, or null when there is none (or only the chooser). */
    private fun homePackage(ctx: Context): String? =
        ctx.packageManager
            .resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName

    private fun cards(ctx: Context): Bundle {
        val enabled = runBlocking(Dispatchers.IO) { container.settings.pocketCardsEnabled.first() }
        val cards = if (enabled) listOf(savedCard(ctx)) else emptyList()
        return Bundle().apply {
            putInt(PocketCardsContract.KEY_VERSION, PocketCardsContract.VERSION)
            putParcelableArrayList(PocketCardsContract.KEY_CARDS, ArrayList(cards))
        }
    }

    private fun savedCard(ctx: Context): Bundle {
        val res = uiResources(ctx)
        val now = System.currentTimeMillis()
        val stories = runBlocking(Dispatchers.IO) { container.database.savedDao().newest(PocketCardsContract.MAX_LINES) }
        val lines = SavedCard.lines(stories) { relativeTime(it, now) }
        val openSaved = openSaved(ctx, PocketCardsContract.REQUEST_HEADER, articleId = null)
        return Bundle().apply {
            putString(PocketCardsContract.KEY_ID, PocketCardsContract.CARD_SAVED)
            putString(PocketCardsContract.KEY_TITLE, res.getString(R.string.pocketcards_saved_title))
            putParcelable(PocketCardsContract.KEY_INTENT, openSaved)
            putString(PocketCardsContract.KEY_EMPTY, res.getString(R.string.pocketcards_saved_empty))
            putParcelableArrayList(
                PocketCardsContract.KEY_LINES,
                ArrayList(lines.mapIndexed { index, line -> lineBundle(ctx, line, PocketCardsContract.REQUEST_LINE_BASE + index) }),
            )
            putParcelableArrayList(
                PocketCardsContract.KEY_ACTIONS,
                arrayListOf(
                    Bundle().apply {
                        putString(PocketCardsContract.KEY_LABEL, res.getString(R.string.pocketcards_open_saved))
                        putParcelable(PocketCardsContract.KEY_INTENT, openSaved(ctx, PocketCardsContract.REQUEST_OPEN_SAVED, articleId = null))
                    },
                ),
            )
        }
    }

    private fun lineBundle(ctx: Context, line: CardLine, requestCode: Int): Bundle = Bundle().apply {
        putString(PocketCardsContract.KEY_TEXT, line.title)
        line.secondary?.let { putString(PocketCardsContract.KEY_SECONDARY, it) }
        thumbnailIcon(line.articleId)?.let { putParcelable(PocketCardsContract.KEY_IMAGE, it) }
        putParcelable(PocketCardsContract.KEY_INTENT, openSaved(ctx, requestCode, line.articleId))
    }

    /**
     * An explicit, immutable intent to PocketNews's own main screen: the Saved list, or with
     * [articleId] that saved story in the reader.
     */
    private fun openSaved(ctx: Context, requestCode: Int, articleId: String?): PendingIntent {
        val intent = Intent(ctx, MainActivity::class.java)
            .setAction(PocketCardsContract.ACTION_OPEN_SAVED)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (articleId != null) intent.putExtra(PocketCardsContract.EXTRA_ARTICLE_ID, articleId)
        return PendingIntent.getActivity(ctx, requestCode, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    /**
     * The story's thumbnail when the launcher feed has already made one (a file check: nothing is
     * fetched), scaled to at most [PocketCardsContract.IMAGE_MAX_PX] and sent as compressed bytes,
     * which keeps five of them far below the contract's size limit.
     */
    private fun thumbnailIcon(articleId: String): Icon? {
        if (!isArticleId(articleId)) return null
        val file: File = thumbnails.cached(articleId) ?: return null
        return runCatching {
            val source = BitmapFactory.decodeFile(file.path) ?: return null
            val (width, height) = SavedCard.imageSize(source.width, source.height)
            val bitmap = if (width == source.width && height == source.height) source else source.scale(width, height)
            val bytes = ByteArrayOutputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, IMAGE_QUALITY, out)
                out.toByteArray()
            }
            Icon.createWithData(bytes, 0, bytes.size)
        }.getOrNull()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        context?.appContainer?.pocketCardsNotifier?.languageChanged()
    }

    // ── Nothing else is offered ─────────────────────────────────────────────

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? = null

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = throw UnsupportedOperationException("Read-only")

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException("Read-only")

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException("Read-only")

    private companion object {
        const val IMAGE_QUALITY = 80
    }
}
