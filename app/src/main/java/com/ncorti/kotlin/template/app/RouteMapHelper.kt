package com.ncorti.kotlin.template.app

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.location.Location
import android.location.LocationManager
import android.view.View
import android.widget.RemoteViews
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object RouteMapHelper {
    fun renderWidgetViews(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray,
        statusLabel: String,
        currSubj: String,
        currTime: String,
        timeLeft: String,
        rightNow: String,
        nextSubj: String,
        nextTime: String,
        mapBmp: Bitmap?
    ) {
        val prefs = context.getSharedPreferences("school_prefs", Context.MODE_PRIVATE)
        val bgHex = prefs.getString("theme_bg", "3D3226") ?: "3D3226"
        val txtHex = prefs.getString("theme_txt", "FFFFFF") ?: "FFFFFF"
        val alpha = prefs.getInt("theme_alpha", 145)
        val radius = prefs.getInt("theme_radius", 48).toFloat()
        val glassBmp = buildGlassBitmap(bgHex, alpha, radius)
        val txtColor = Color.parseColor("#$txtHex")

        for (id in ids) {
            val v = RemoteViews(context.packageName, R.layout.school_widget)
            v.setImageViewBitmap(R.id.iv_widget_bg, glassBmp)
            v.setTextColor(R.id.tv_status_label, txtColor)
            v.setTextColor(R.id.tv_current_subject, txtColor)
            v.setTextColor(R.id.tv_current_time, txtColor)
            v.setTextColor(R.id.tv_time_left, txtColor)
            v.setTextColor(R.id.tv_right_now, txtColor)
            v.setTextColor(R.id.tv_next_subject, txtColor)
            v.setTextColor(R.id.tv_next_time, txtColor)

            v.setTextViewText(R.id.tv_status_label, statusLabel)
            v.setTextViewText(R.id.tv_current_subject, currSubj)
            v.setTextViewText(R.id.tv_current_time, currTime)
            v.setTextViewText(R.id.tv_time_left, timeLeft)
            v.setTextViewText(R.id.tv_right_now, rightNow)
            v.setTextViewText(R.id.tv_next_subject, nextSubj)
            v.setTextViewText(R.id.tv_next_time, nextTime)

            if (mapBmp != null) {
                v.setViewVisibility(R.id.iv_mini_map, View.VISIBLE)
                v.setViewVisibility(R.id.tv_next_label, View.GONE)
                v.setImageViewBitmap(R.id.iv_mini_map, mapBmp)
            } else {
                v.setViewVisibility(R.id.iv_mini_map, View.GONE)
                v.setViewVisibility(R.id.tv_next_label, View.VISIBLE)
            }
            manager.updateAppWidget(id, v)
        }
    }

    fun buildGlassBitmap(bgHex: String, alpha: Int, radius: Float): Bitmap {
        val w = 600
        val h = 300
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val rect = RectF(2f, 2f, w - 2f, h - 2f)
        val r = radius * 2.5f

        val baseColor = Color.parseColor("#$bgHex")
        val fillColor = Color.argb(alpha.coerceIn(25, 240), Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor; style = Paint.Style.FILL }
        canvas.drawRoundRect(rect, r, r, paint)

        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(100, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(rect, r, r, stroke)
        return bmp
    }

    fun getLastLocation(context: Context): Location? {
        if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED
        ) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
    }

    fun fetchRouteAndMap(context: Context, address: String, isWalk: Boolean, onReady: (Int, Bitmap?) -> Unit) {
        Thread {
            try {
                val loc = getLastLocation(context)
                val lat1 = loc?.latitude ?: 55.8020
                val lon1 = loc?.longitude ?: 37.7950

                val q = URLEncoder.encode("Москва, $address", "UTF-8")
                val geoUrl = URL("https://openstreetmap.org")
                val conn = (geoUrl.openConnection() as HttpURLConnection).apply {
                    setRequestProperty("User-Agent", "SchoolWidgetApp/1.0")
                    connectTimeout = 5000
                }
                val arr = JSONArray(conn.inputStream.bufferedReader().readText())
                var lat2 = lat1 + 0.008
                var lon2 = lon1 + 0.008
                if (arr.length() > 0) {
                    val obj = arr.getJSONObject(0)
                    lat2 = obj.getString("lat").toDouble()
                    lon2 = obj.getString("lon").toDouble()
                }

                val profile = if (isWalk) "foot" else "driving"
                val osrmUrl = URL("https://project-osrm.org")
                val osrmRes = JSONObject(osrmUrl.openStream().bufferedReader().readText())
                val durationSec = osrmRes.getJSONArray("routes").getJSONObject(0).getDouble("duration")
                val mins = (durationSec / 60.0).toInt().coerceAtLeast(1)

                val mapUrl = URL("https://openstreetmap.de|$lat2,$lon2,red")
                val mapBmp = try { BitmapFactory.decodeStream(mapUrl.openStream()) } catch (_: Exception) { drawFallbackMap() }
                onReady(mins, mapBmp)
            } catch (_: Exception) {
                onReady(-1, drawFallbackMap())
            }
        }.start()
    }

    private fun drawFallbackMap(): Bitmap {
        val bmp = Bitmap.createBitmap(320, 140, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#253042"))
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3B82F6"); strokeWidth = 8f }
        c.drawLine(50f, 100f, 270f, 40f, line)
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.CYAN }
        c.drawCircle(50f, 100f, 14f, dot)
        dot.color = Color.RED
        c.drawCircle(270f, 40f, 14f, dot)
        return bmp
    }
}
