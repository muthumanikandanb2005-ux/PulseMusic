package com.pulse.music.expect.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.pulse.music.topMostViewController
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSURL
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UniformTypeIdentifiers.UTTypeData
import platform.UniformTypeIdentifiers.UTTypeFolder
import platform.UniformTypeIdentifiers.UTTypeItem
import platform.darwin.NSObject

private object ActiveIosPickerHolder {
    var delegate: NSObject? = null
}

@Composable
actual fun filePickerResult(
    mimeType: String,
    onResultUri: (String?) -> Unit,
): FilePickerLauncher =
    remember(mimeType, onResultUri) {
        object : FilePickerLauncher {
            override fun launch() {
                val presenter = topMostViewController() ?: run {
                    onResultUri(null)
                    return
                }
                val pickerDelegate =
                    IosDocumentPickerDelegate(
                        appendFileName = null,
                        onPicked = { picked ->
                            ActiveIosPickerHolder.delegate = null
                            onResultUri(picked)
                        },
                    )
                ActiveIosPickerHolder.delegate = pickerDelegate
                val types = listOf(UTTypeItem, UTTypeData)
                val picker =
                    UIDocumentPickerViewController(forOpeningContentTypes = types).apply {
                        delegate = pickerDelegate
                        allowsMultipleSelection = false
                    }
                presenter.presentViewController(picker, animated = true, completion = null)
            }
        }
    }

@Composable
actual fun fileSaverResult(
    fileName: String,
    mimeType: String,
    onResultUri: (String?) -> Unit,
): FilePickerLauncher =
    remember(fileName, mimeType, onResultUri) {
        object : FilePickerLauncher {
            override fun launch() {
                val presenter = topMostViewController() ?: run {
                    onResultUri(null)
                    return
                }
                val pickerDelegate =
                    IosDocumentPickerDelegate(
                        appendFileName = fileName,
                        onPicked = { picked ->
                            ActiveIosPickerHolder.delegate = null
                            onResultUri(picked)
                        },
                    )
                ActiveIosPickerHolder.delegate = pickerDelegate
                val picker =
                    UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeFolder)).apply {
                        delegate = pickerDelegate
                        allowsMultipleSelection = false
                    }
                presenter.presentViewController(picker, animated = true, completion = null)
            }
        }
    }

private class IosDocumentPickerDelegate(
    private val appendFileName: String?,
    private val onPicked: (String?) -> Unit,
) : NSObject(), UIDocumentPickerDelegateProtocol {
    @OptIn(ExperimentalForeignApi::class)
    override fun documentPicker(
        controller: UIDocumentPickerViewController,
        didPickDocumentsAtURLs: List<*>,
    ) {
        val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL
        if (url == null) {
            onPicked(null)
            return
        }
        url.startAccessingSecurityScopedResource()
        val resolved =
            if (appendFileName != null) {
                val base = url.absoluteString?.trimEnd('/') ?: ""
                if (base.isNotEmpty()) "$base/$appendFileName" else null
            } else {
                url.absoluteString
            }
        onPicked(resolved)
    }

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
        onPicked(null)
    }
}
