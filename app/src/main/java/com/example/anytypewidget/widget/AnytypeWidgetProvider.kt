package com.example.anytypewidget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.view.View
import android.widget.RemoteViews
import com.example.anytypewidget.MainActivity
import com.example.anytypewidget.R
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AnytypeWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { updateAppWidget(context, appWidgetManager, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_REFRESH) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val ids = intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS)
                ?: intArrayOf(intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID))
            ids.filter { it != AppWidgetManager.INVALID_APPWIDGET_ID }
                .forEach { updateAppWidget(context, appWidgetManager, it) }
        }
        super.onReceive(context, intent)
    }

    private fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val pendingResult = goAsync()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        CoroutineScope(Dispatchers.IO).launch {
            var objects: List<CollectionObject>
            val status: String
            try {
                objects = fetchObjects(prefs)
                status = context.getString(R.string.widget_count, objects.size)
            } catch (e: Exception) {
                objects = readCache(prefs)
                status = when {
                    objects.isNotEmpty() -> context.getString(R.string.widget_error_cache)
                    e is IllegalStateException -> context.getString(R.string.widget_not_configured)
                    else -> context.getString(R.string.widget_error)
                }
            }

            withContext(Dispatchers.Main) {
                val views = RemoteViews(context.packageName, R.layout.widget_collection)
                views.setTextViewText(R.id.widget_status, status)
                views.removeAllViews(R.id.widget_items_container)

                if (objects.isEmpty()) {
                    val empty = RemoteViews(context.packageName, R.layout.widget_item)
                    empty.setTextViewText(R.id.item_name, context.getString(R.string.widget_empty))
                    empty.setViewVisibility(R.id.item_sub, View.GONE)
                    views.addView(R.id.widget_items_container, empty)
                } else {
                    for (obj in objects) {
                        val item = RemoteViews(context.packageName, R.layout.widget_item)
                        item.setTextViewText(R.id.item_name, obj.name.ifBlank { obj.id })
                        val sub = obj.type?.takeIf { it.isNotBlank() } ?: ""
                        if (sub.isNotBlank()) {
                            item.setTextViewText(R.id.item_sub, sub)
                        } else {
                            item.setViewVisibility(R.id.item_sub, View.GONE)
                        }
                        views.addView(R.id.widget_items_container, item)
                    }
                }

                val refreshIntent = Intent(context, AnytypeWidgetProvider::class.java).apply {
                    action = ACTION_REFRESH
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                }
                views.setOnClickPendingIntent(
                    R.id.widget_refresh,
                    PendingIntent.getBroadcast(
                        context,
                        appWidgetId,
                        refreshIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )

                val openIntent = Intent(context, MainActivity::class.java)
                views.setOnClickPendingIntent(
                    R.id.widget_root,
                    PendingIntent.getActivity(
                        context,
                        0,
                        openIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )

                appWidgetManager.updateAppWidget(appWidgetId, views)
                pendingResult.finish()
            }
        }
    }

    private suspend fun fetchObjects(prefs: SharedPreferences): List<CollectionObject> {
        val apiKey = prefs.getString(KEY_API_KEY, "") ?: ""
        val spaceId = prefs.getString(KEY_SPACE_ID, "") ?: ""
        val collectionId = prefs.getString(KEY_COLLECTION_ID, "") ?: ""
        val baseUrl = prefs.getString(KEY_BASE_URL, DEFAULT_BASE_URL) ?: DEFAULT_BASE_URL
        if (apiKey.isBlank() || spaceId.isBlank() || collectionId.isBlank()) {
            throw IllegalStateException("Anytype API is not configured")
        }
        val api = AnytypeApi.create(baseUrl)
        val response = api.listCollectionObjects("Bearer $apiKey", spaceId, collectionId, limit = 20)
        prefs.edit()
            .putString(KEY_CACHED_OBJECTS, Gson().toJson(response.data))
            .putLong(KEY_CACHED_AT, System.currentTimeMillis())
            .apply()
        return response.data
    }

    private fun readCache(prefs: SharedPreferences): List<CollectionObject> {
        val json = prefs.getString(KEY_CACHED_OBJECTS, null) ?: return emptyList()
        return try {
            Gson().fromJson(json, object : TypeToken<List<CollectionObject>>() {}.type)
        } catch (e: Exception) {
            emptyList()
        }
    }

    companion object {
        const val PREFS_NAME = "anytype_widget_prefs"
        const val KEY_API_KEY = "api_key"
        const val KEY_SPACE_ID = "space_id"
        const val KEY_COLLECTION_ID = "collection_id"
        const val KEY_BASE_URL = "base_url"
        const val KEY_CACHED_OBJECTS = "cached_objects"
        const val KEY_CACHED_AT = "cached_at"
        const val DEFAULT_BASE_URL = "http://10.0.2.2:31009"
        const val ACTION_REFRESH = "com.example.anytypewidget.ACTION_REFRESH"
    }
}
