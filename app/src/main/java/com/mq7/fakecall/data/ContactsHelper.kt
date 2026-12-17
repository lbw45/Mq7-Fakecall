package com.mq7.fakecall.data

import android.content.ContentProviderOperation
import android.content.Context
import android.provider.ContactsContract

/**
 * 联系人读写：读取本地通讯录供界面选择来电人、把模拟来电人保存到通讯录。
 * 隐私约定：通讯录数据只在本地读取与使用，不联网、不上传、不外发。
 */
object ContactsHelper {

    enum class SaveResult { SAVED, ALREADY_EXISTS, FAILED }

    /** 联系人条目（取每个联系人第一个号码）。 */
    data class ContactEntry(val name: String, val number: String)

    /** 本地读取全部联系人（仅本地使用，无任何网络行为）。按姓名排序，同人多号取第一个。 */
    fun loadContacts(context: Context): List<ContactEntry> {
        return runCatching {
            val map = linkedMapOf<Long, ContactEntry>()
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                null, null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idIdx)
                    if (map.containsKey(id)) continue
                    val number = cursor.getString(numIdx).orEmpty().trim()
                    if (number.isBlank()) continue
                    map[id] = ContactEntry(
                        name = cursor.getString(nameIdx).orEmpty().trim(),
                        number = number
                    )
                }
            }
            map.values.toList()
        }.getOrDefault(emptyList())
    }

    /** 按号码查重后写入（显示名 + 手机号）。 */
    fun saveContact(context: Context, name: String, number: String): SaveResult {
        val trimmedName = name.trim()
        val trimmedNumber = number.trim()
        if (trimmedNumber.isBlank()) return SaveResult.FAILED

        if (existsByNumber(context, trimmedNumber)) return SaveResult.ALREADY_EXISTS

        return runCatching {
            val ops = arrayListOf<ContentProviderOperation>()
            ops.add(
                ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                    .build()
            )
            ops.add(
                ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(
                        ContactsContract.Data.MIMETYPE,
                        ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE
                    )
                    .withValue(
                        ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME,
                        trimmedName.ifBlank { trimmedNumber }
                    )
                    .build()
            )
            ops.add(
                ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(
                        ContactsContract.Data.MIMETYPE,
                        ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE
                    )
                    .withValue(
                        ContactsContract.CommonDataKinds.Phone.NUMBER,
                        trimmedNumber
                    )
                    .withValue(
                        ContactsContract.CommonDataKinds.Phone.TYPE,
                        ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
                    )
                    .build()
            )
            context.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
            SaveResult.SAVED
        }.getOrElse { SaveResult.FAILED }
    }

    private fun existsByNumber(context: Context, number: String): Boolean {
        val normalized = number.replace("\\s|-".toRegex(), "")
        return runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                null, null, null
            )?.use { cursor ->
                val idx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext()) {
                    val existing = cursor.getString(idx)?.replace("\\s|-".toRegex(), "") ?: continue
                    if (existing == normalized) return true
                }
                false
            } ?: false
        }.getOrDefault(false)
    }
}
