package com.nitish.picsartclone

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class FolderActivity : AppCompatActivity() {
    private val picker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            contentResolver.takePersistableUriPermission(uri, flags)
            getSharedPreferences("settings", MODE_PRIVATE).edit().putString("folder", uri.toString()).apply()
        }
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) picker.launch(null)
    }
}

/** Writes into the chosen folder. Returns false if there is none or it is no longer usable. */
fun Context.writeToFolder(name: String, mime: String, bytes: ByteArray): Boolean = runCatching {
    val saved = getSharedPreferences("settings", Context.MODE_PRIVATE).getString("folder", null)!!
    val tree = Uri.parse(saved)
    val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
    val target = DocumentsContract.createDocument(contentResolver, parent, mime, name)!!
    contentResolver.openOutputStream(target)!!.use { it.write(bytes) }
    target
}.onSuccess { offerShare(it, mime) }.isSuccess

private fun Context.offerShare(file: Uri, mime: String) {
    if (this !is Activity) return
    AlertDialog.Builder(this)
        .setMessage(R.string.saved_folder)
        .setNegativeButton(android.R.string.ok, null)
        .setPositiveButton(R.string.share) { _, _ ->
            val send = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, file)
                clipData = ClipData.newRawUri(null, file)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(send, getString(R.string.share)))
        }
        .show()
}
