package com.example.domain

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.example.data.model.AppPermissionLevel
import com.example.data.model.InstalledAppPrivacyInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PrivacyInspector(private val context: Context) {

    suspend fun loadVisibleAppsPrivacy(): List<InstalledAppPrivacyInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }

        val uniquePackages = resolveInfos
            .map { it.activityInfo.packageName }
            .distinct()

        uniquePackages.mapNotNull { pkg ->
            try {
                val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(
                        pkg,
                        PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
                    )
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, PackageManager.GET_PERMISSIONS)
                }
                val appInfo = pkgInfo.applicationInfo ?: return@mapNotNull null
                val appName = pm.getApplicationLabel(appInfo).toString()
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val requested = pkgInfo.requestedPermissions?.toSet().orEmpty()

                val declaresFine = Manifest.permission.ACCESS_FINE_LOCATION in requested
                val declaresCoarse = Manifest.permission.ACCESS_COARSE_LOCATION in requested
                val declaresBg = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                    Manifest.permission.ACCESS_BACKGROUND_LOCATION in requested

                val fineGranted = declaresFine &&
                    pm.checkPermission(Manifest.permission.ACCESS_FINE_LOCATION, pkg) == PackageManager.PERMISSION_GRANTED
                val coarseGranted = declaresCoarse &&
                    pm.checkPermission(Manifest.permission.ACCESS_COARSE_LOCATION, pkg) == PackageManager.PERMISSION_GRANTED
                val bgGranted = declaresBg &&
                    pm.checkPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION, pkg) == PackageManager.PERMISSION_GRANTED

                val level = when {
                    !declaresFine && !declaresCoarse && !declaresBg -> AppPermissionLevel.NO_LOCATION_DECLARED
                    bgGranted -> AppPermissionLevel.ALLOW_BACKGROUND
                    fineGranted -> AppPermissionLevel.ALLOW_FOREGROUND_PRECISE
                    coarseGranted -> AppPermissionLevel.ALLOW_FOREGROUND_COARSE
                    else -> AppPermissionLevel.DENIED_OR_NOT_GRANTED
                }

                InstalledAppPrivacyInfo(
                    appName = appName,
                    packageName = pkg,
                    versionName = pkgInfo.versionName ?: "—",
                    declaresFine = declaresFine,
                    declaresCoarse = declaresCoarse,
                    declaresBackground = declaresBg,
                    permissionLevel = level,
                    isSystemApp = isSystem
                )
            } catch (_: Exception) {
                null
            }
        }.sortedWith(
            compareByDescending<InstalledAppPrivacyInfo> {
                it.permissionLevel != AppPermissionLevel.NO_LOCATION_DECLARED
            }.thenByDescending {
                it.permissionLevel == AppPermissionLevel.ALLOW_BACKGROUND ||
                    it.permissionLevel == AppPermissionLevel.ALLOW_FOREGROUND_PRECISE
            }.thenBy { it.appName.lowercase() }
        )
    }

    fun openAppPermissionSettings(packageName: String): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openDeviceLocationSettings(): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openDeveloperOptions(): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            openGeneralSettings()
        }
    }

    fun openPrivacySettings(): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_PRIVACY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            openDeviceLocationSettings()
        }
    }

    private fun openGeneralSettings(): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
