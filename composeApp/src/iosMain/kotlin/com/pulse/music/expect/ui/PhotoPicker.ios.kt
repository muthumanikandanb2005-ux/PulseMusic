package com.pulse.music.expect.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.pulse.music.topMostViewController
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import platform.Foundation.*
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerOriginalImage
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.darwin.NSObject

private object ActiveIosPhotoPickerHolder {
    var delegate: NSObject? = null
}

@Composable
actual fun photoPickerResult(onResultUri: (String?) -> Unit): PhotoPickerLauncher =
    remember(onResultUri) {
        object : PhotoPickerLauncher {
            override fun launch() {
                val presenter = topMostViewController() ?: run {
                    onResultUri(null)
                    return
                }
                val pickerDelegate =
                    IosPhotoPickerDelegate { uri ->
                        ActiveIosPhotoPickerHolder.delegate = null
                        onResultUri(uri)
                    }
                ActiveIosPhotoPickerHolder.delegate = pickerDelegate
                val picker =
                    UIImagePickerController().apply {
                        sourceType = UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypePhotoLibrary
                        delegate = pickerDelegate
                    }
                presenter.presentViewController(picker, animated = true, completion = null)
            }
        }
    }

private class IosPhotoPickerDelegate(
    private val onPicked: (String?) -> Unit,
) : NSObject(), UIImagePickerControllerDelegateProtocol, UINavigationControllerDelegateProtocol {
    @OptIn(ExperimentalForeignApi::class)
    @ObjCSignatureOverride
    override fun imagePickerController(
        picker: UIImagePickerController,
        didFinishPickingMediaWithInfo: Map<Any?, *>,
    ) {
        val image = didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage] as? UIImage
        var savedUri: String? = null
        if (image != null) {
            val data = UIImageJPEGRepresentation(image, 0.92)
            if (data != null) {
                val ts = NSDate().timeIntervalSince1970.toLong()
                val path = NSTemporaryDirectory() + "pulse_photo_$ts.jpg"
                if (data.writeToFile(path, atomically = true)) {
                    savedUri = "file://$path"
                }
            }
        }
        picker.dismissViewControllerAnimated(true) {
            onPicked(savedUri)
        }
    }

    override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
        picker.dismissViewControllerAnimated(true) {
            onPicked(null)
        }
    }
}
