package com.example

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import java.io.File

/**
 * Utilidad de acceso rápido a carpetas SAF mediante consultas masivas a DocumentsContract.
 * Evita la sobrecarga N*5 de llamadas IPC de DocumentFile.listFiles() / findFile().
 */
object SafFastHelper {

    data class SafChild(
        val documentId: String,
        val uri: Uri,
        val name: String,
        val isDirectory: Boolean,
        val sizeBytes: Long
    )

    private val CHILD_PROJECTION = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
        DocumentsContract.Document.COLUMN_SIZE
    )

    private val DOC_NAME_PROJECTION = arrayOf(
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE
    )

    fun listChildren(context: Context, dirUri: Uri): List<SafChild> {
        if (dirUri.scheme == "file") {
            val dir = dirUri.path?.let { File(it) } ?: return emptyList()
            if (!dir.exists() || !dir.isDirectory) return emptyList()
            val files = dir.listFiles() ?: return emptyList()
            val result = ArrayList<SafChild>(files.size)
            for (f in files) {
                result.add(
                    SafChild(
                        documentId = f.absolutePath,
                        uri = Uri.fromFile(f),
                        name = f.name,
                        isDirectory = f.isDirectory,
                        sizeBytes = if (f.isFile) f.length() else 0L
                    )
                )
            }
            return result
        }

        val docId = resolveDocumentId(context, dirUri)
        if (!docId.isNullOrBlank()) {
            try {
                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(dirUri, docId)
                val results = mutableListOf<SafChild>()
                context.contentResolver.query(childrenUri, CHILD_PROJECTION, null, null, null)?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                    while (cursor.moveToNext()) {
                        val childId = if (idIdx >= 0) cursor.getString(idIdx) else null
                        val childName = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                        if (childId.isNullOrBlank() || childName.isNullOrBlank()) continue
                        val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else ""
                        val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else 0L
                        val childUri = DocumentsContract.buildDocumentUriUsingTree(dirUri, childId)
                        results.add(
                            SafChild(
                                documentId = childId,
                                uri = childUri,
                                name = childName,
                                isDirectory = mime == DocumentsContract.Document.MIME_TYPE_DIR,
                                sizeBytes = size
                            )
                        )
                    }
                }
                return results
            } catch (_: Exception) {
                // Fallback a DocumentFile solo si el proveedor SAF rechaza buildChildDocumentsUriUsingTree
            }
        }

        return try {
            val rootDoc = DocumentFile.fromTreeUri(context, dirUri) ?: return emptyList()
            rootDoc.listFiles().mapNotNull { doc ->
                val name = doc.name ?: return@mapNotNull null
                val isDir = doc.isDirectory
                SafChild(
                    documentId = try { DocumentsContract.getDocumentId(doc.uri) } catch (_: Exception) { name },
                    uri = doc.uri,
                    name = name,
                    isDirectory = isDir,
                    sizeBytes = if (!isDir) doc.length() else 0L
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun findChildByName(
        context: Context,
        dirUri: Uri,
        targetName: String,
        ignoreCase: Boolean = true
    ): SafChild? {
        if (dirUri.scheme == "file") {
            val dir = dirUri.path?.let { File(it) } ?: return null
            if (!dir.exists() || !dir.isDirectory) return null
            val exact = File(dir, targetName)
            if (exact.exists()) {
                return SafChild(
                    documentId = exact.absolutePath,
                    uri = Uri.fromFile(exact),
                    name = exact.name,
                    isDirectory = exact.isDirectory,
                    sizeBytes = if (exact.isFile) exact.length() else 0L
                )
            }
            if (!ignoreCase) return null
            val match = dir.listFiles()?.firstOrNull { it.name.equals(targetName, ignoreCase = true) } ?: return null
            return SafChild(
                documentId = match.absolutePath,
                uri = Uri.fromFile(match),
                name = match.name,
                isDirectory = match.isDirectory,
                sizeBytes = if (match.isFile) match.length() else 0L
            )
        }

        // Atajo directo en ExternalStorageProvider si el documento tiene nombre exacto (1 sola consulta ligera)
        if (dirUri.authority == "com.android.externalstorage.documents") {
            val parentDocId = resolveDocumentId(context, dirUri)
            if (!parentDocId.isNullOrBlank()) {
                val sep = if (parentDocId.endsWith(":") || parentDocId.endsWith("/")) "" else "/"
                val candidateDocId = "$parentDocId$sep$targetName"
                try {
                    val candidateUri = DocumentsContract.buildDocumentUriUsingTree(dirUri, candidateDocId)
                    context.contentResolver.query(
                        candidateUri,
                        arrayOf(
                            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                            DocumentsContract.Document.COLUMN_MIME_TYPE,
                            DocumentsContract.Document.COLUMN_SIZE
                        ),
                        null,
                        null,
                        null
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val name = cursor.getString(0) ?: targetName
                            val mime = cursor.getString(1) ?: ""
                            val size = if (!cursor.isNull(2)) cursor.getLong(2) else 0L
                            return SafChild(
                                documentId = candidateDocId,
                                uri = candidateUri,
                                name = name,
                                isDirectory = mime == DocumentsContract.Document.MIME_TYPE_DIR,
                                sizeBytes = size
                            )
                        }
                    }
                } catch (_: Exception) {
                    // Si no existe con mayúsculas/minúsculas exactas o falla, probamos listChildren abajo
                }
            }
        }

        return listChildren(context, dirUri).firstOrNull {
            it.name.equals(targetName, ignoreCase = ignoreCase)
        }
    }

    fun getDirectoryDisplayName(context: Context, dirUri: Uri): String? {
        if (dirUri.scheme == "file") {
            return dirUri.path?.let { File(it).name }
        }
        val docId = resolveDocumentId(context, dirUri) ?: return null
        try {
            val docUri = DocumentsContract.buildDocumentUriUsingTree(dirUri, docId)
            context.contentResolver.query(docUri, DOC_NAME_PROJECTION, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val mime = cursor.getString(1) ?: ""
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        return cursor.getString(0)
                    }
                    return null
                }
            }
        } catch (_: Exception) {}
        return docId.substringAfterLast('/').substringAfterLast(':').takeIf { it.isNotBlank() }
    }

    fun isDirectoryAccessible(context: Context, dirUri: Uri): Boolean {
        if (dirUri.scheme == "file") {
            val f = dirUri.path?.let { File(it) } ?: return false
            return f.exists() && f.isDirectory
        }
        val docId = resolveDocumentId(context, dirUri) ?: return false
        return try {
            val docUri = DocumentsContract.buildDocumentUriUsingTree(dirUri, docId)
            context.contentResolver.query(docUri, DOC_NAME_PROJECTION, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val mime = cursor.getString(1) ?: ""
                    mime == DocumentsContract.Document.MIME_TYPE_DIR
                } else false
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

    fun buildChildDocumentUri(treeOrDirUri: Uri, relativePath: String): Uri {
        val cleanRel = relativePath.replace('\\', '/').trimStart('.').trimStart('/')
        if (treeOrDirUri.scheme == "file") {
            val base = treeOrDirUri.path?.let { File(it) } ?: return treeOrDirUri
            return Uri.fromFile(File(base, cleanRel))
        }
        val parentDocId = try {
            if (treeOrDirUri.toString().contains("/document/")) {
                DocumentsContract.getDocumentId(treeOrDirUri)
            } else {
                DocumentsContract.getTreeDocumentId(treeOrDirUri)
            }
        } catch (_: Exception) {
            try { DocumentsContract.getTreeDocumentId(treeOrDirUri) } catch (_: Exception) { null }
        }
        if (!parentDocId.isNullOrBlank()) {
            val sep = if (parentDocId.endsWith(":") || parentDocId.endsWith("/")) "" else "/"
            return try {
                DocumentsContract.buildDocumentUriUsingTree(treeOrDirUri, "$parentDocId$sep$cleanRel")
            } catch (_: Exception) {
                treeOrDirUri.buildUpon().appendPath(cleanRel).build()
            }
        }
        return treeOrDirUri.buildUpon().appendPath(cleanRel).build()
    }

    fun resolveDocumentId(context: Context, uri: Uri): String? {
        return try {
            if (DocumentsContract.isDocumentUri(context, uri)) {
                DocumentsContract.getDocumentId(uri)
            } else {
                DocumentsContract.getTreeDocumentId(uri)
            }
        } catch (_: Exception) {
            try {
                DocumentsContract.getTreeDocumentId(uri)
            } catch (_: Exception) {
                null
            }
        }
    }
}
