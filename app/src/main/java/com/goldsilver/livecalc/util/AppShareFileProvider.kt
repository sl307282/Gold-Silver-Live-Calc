package com.goldsilver.livecalc.util

import androidx.core.content.FileProvider
import com.goldsilver.livecalc.R

/**
 * Dedicated FileProvider for sharing generated PNG comparison cards from cacheDir/shared/
 * under authority "${applicationId}.fileprovider", isolated from the OTA APK provider.
 */
class AppShareFileProvider : FileProvider(R.xml.file_paths)
