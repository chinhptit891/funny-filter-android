package com.titanbbl.funny.face.filter.game.utils

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.titanbbl.funny.face.filter.game.R

/**
 * Xin và kiểm tra quyền CAMERA, RECORD_AUDIO (và WRITE_EXTERNAL_STORAGE trên Android < 10).
 * Dùng trước khi vào màn quay filter.
 */
object PermissionUtils {

    const val PERMISSIONS_REQUEST_CODE = 100

    val REQUIRED_PERMISSIONS = arrayOf(
        Manifest.permission.CAMERA,
        Manifest.permission.RECORD_AUDIO,
        Manifest.permission.WRITE_EXTERNAL_STORAGE
    )

    /** True nếu đã đủ quyền camera/micro (bỏ qua WRITE_EXTERNAL_STORAGE từ Android 10). */
    fun hasRequiredPermissions(context: Context): Boolean {
        return REQUIRED_PERMISSIONS.all {
            if (it == Manifest.permission.WRITE_EXTERNAL_STORAGE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

                true
            } else {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
        }
    }

    /** Xin các quyền còn thiếu từ Fragment (Home Try Now). */
    fun requestRequiredPermissions(fragment: Fragment) {
        val permissionsToRequest = REQUIRED_PERMISSIONS.filter {
            if (it == Manifest.permission.WRITE_EXTERNAL_STORAGE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

                false
            } else {
                ContextCompat.checkSelfPermission(fragment.requireContext(), it) != PackageManager.PERMISSION_GRANTED
            }
        }.toTypedArray()

        if (permissionsToRequest.isNotEmpty()) {
            fragment.requestPermissions(permissionsToRequest, PERMISSIONS_REQUEST_CODE)
        }
    }

    fun requestRequiredPermissions(activity: Activity) {
        val permissionsToRequest = REQUIRED_PERMISSIONS.filter {
            if (it == Manifest.permission.WRITE_EXTERNAL_STORAGE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

                false
            } else {
                ContextCompat.checkSelfPermission(activity, it) != PackageManager.PERMISSION_GRANTED
            }
        }.toTypedArray()

        if (permissionsToRequest.isNotEmpty()) {
            ActivityCompat.requestPermissions(activity, permissionsToRequest, PERMISSIONS_REQUEST_CODE)
        }
    }

    fun handlePermissionsResult(requestCode: Int, grantResults: IntArray): Boolean {
        return when (requestCode) {
            PERMISSIONS_REQUEST_CODE -> {
                grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }
            }
            else -> false
        }
    }

    fun showPermissionsDeniedMessage(context: Context) {
        Toast.makeText(
            context,
            context.getString(R.string.permissions_are_required_to_use_this_feature),
            Toast.LENGTH_LONG
        ).show()
    }
}
