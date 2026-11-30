package com.example.navigation

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build

enum class MapAppOption(val displayName: String, val packageName: String?) {
    KAKAO_MAP("카카오맵 도보 길찾기", "net.daum.android.map"),
    NAVER_MAP("네이버 지도 도보 길찾기", "com.nhn.android.nmap"),
    GOOGLE_MAPS("구글 지도 도보 길찾기", "com.google.android.apps.maps"),
    SYSTEM_CHOOSER("기본 지도 앱으로 열기", null)
}

object MapNavigationHelper {

    fun getInstalledPreferredMaps(context: Context): List<MapAppOption> {
        val installed = mutableListOf<MapAppOption>()
        listOf(
            MapAppOption.KAKAO_MAP,
            MapAppOption.NAVER_MAP,
            MapAppOption.GOOGLE_MAPS
        ).forEach { option ->
            val pkg = option.packageName
            if (pkg != null && isPackageInstalled(context, pkg)) {
                installed.add(option)
            }
        }
        return installed
    }

    fun launchWalkingDirections(
        context: Context,
        latitude: Double,
        longitude: Double,
        label: String,
        preferredOption: MapAppOption? = null
    ): Boolean {
        val safeLabel = label.ifBlank { "내 차 주차 위치" }
        val encodedLabel = Uri.encode(safeLabel)

        val candidates: List<Intent> = when (preferredOption) {
            MapAppOption.KAKAO_MAP -> listOf(kakaoWalkIntent(latitude, longitude))
            MapAppOption.NAVER_MAP -> listOf(naverWalkIntent(context, latitude, longitude, encodedLabel))
            MapAppOption.GOOGLE_MAPS -> listOf(googleWalkIntent(latitude, longitude))
            MapAppOption.SYSTEM_CHOOSER -> listOf(geoIntent(latitude, longitude, encodedLabel))
            null -> {
                val installed = getInstalledPreferredMaps(context)
                buildList {
                    if (MapAppOption.KAKAO_MAP in installed) add(kakaoWalkIntent(latitude, longitude))
                    if (MapAppOption.NAVER_MAP in installed) add(naverWalkIntent(context, latitude, longitude, encodedLabel))
                    if (MapAppOption.GOOGLE_MAPS in installed) add(googleWalkIntent(latitude, longitude))
                    add(geoIntent(latitude, longitude, encodedLabel))
                }
            }
        }

        for (intent in candidates) {
            if (tryStartActivity(context, intent)) {
                return true
            }
        }

        // Last-resort geo chooser, then web map fallback so button is never a dead end
        val geoChooser = Intent.createChooser(
            geoIntent(latitude, longitude, encodedLabel),
            "도보 길찾기 지도 선택"
        )
        if (tryStartActivity(context, geoChooser)) return true

        val webFallback = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://maps.google.com/?daddr=$latitude,$longitude&dirflg=w")
        )
        return tryStartActivity(context, webFallback)
    }

    private fun kakaoWalkIntent(lat: Double, lng: Double): Intent {
        return Intent(Intent.ACTION_VIEW, Uri.parse("kakaomap://route?ep=$lat,$lng&by=FOOT")).apply {
            setPackage("net.daum.android.map")
        }
    }

    private fun naverWalkIntent(
        context: Context,
        lat: Double,
        lng: Double,
        encodedLabel: String
    ): Intent {
        val uri = Uri.parse(
            "nmap://route/walk?dlat=$lat&dlng=$lng&dname=$encodedLabel&appname=${context.packageName}"
        )
        return Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.nhn.android.nmap")
        }
    }

    private fun googleWalkIntent(lat: Double, lng: Double): Intent {
        return Intent(
            Intent.ACTION_VIEW,
            Uri.parse("google.navigation:q=$lat,$lng&mode=w")
        ).apply {
            setPackage("com.google.android.apps.maps")
        }
    }

    private fun geoIntent(lat: Double, lng: Double, encodedLabel: String): Intent {
        return Intent(
            Intent.ACTION_VIEW,
            Uri.parse("geo:$lat,$lng?q=$lat,$lng($encodedLabel)")
        )
    }

    private fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
            }
            true
        }.getOrDefault(false)
    }

    private fun tryStartActivity(context: Context, intent: Intent): Boolean {
        return runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
