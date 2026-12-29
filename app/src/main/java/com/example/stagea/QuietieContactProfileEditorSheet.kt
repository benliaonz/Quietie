package com.example.stagea

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalQuietieColors
import com.example.ui.theme.QuietieMonoFontFamily

val QUIETIE_RELATIONSHIP_PRESETS = listOf("Partner", "Family", "Work", "Friend", "VIP")

fun localizedRelationshipTag(rawTag: String, lang: QuietieLanguage): String {
    return when (rawTag.trim().lowercase()) {
        "partner" -> when (lang) {
            QuietieLanguage.EN -> "Partner"
            QuietieLanguage.ZH_CN -> "伴侣"
            QuietieLanguage.ZH_TW -> "伴侶"
        }
        "family" -> when (lang) {
            QuietieLanguage.EN -> "Family"
            QuietieLanguage.ZH_CN -> "家人"
            QuietieLanguage.ZH_TW -> "家人"
        }
        "work" -> when (lang) {
            QuietieLanguage.EN -> "Work"
            QuietieLanguage.ZH_CN -> "工作"
            QuietieLanguage.ZH_TW -> "工作"
        }
        "friend" -> when (lang) {
            QuietieLanguage.EN -> "Friend"
            QuietieLanguage.ZH_CN -> "好友"
            QuietieLanguage.ZH_TW -> "好友"
        }
        "vip" -> "VIP"
        else -> rawTag.trim()
    }
}

/**
 * Full Contact Profile Editor Sheet ("Edit Contact"):
 * - Editable Nickname (preserves original Android system contact name underneath for caller matching)
 * - Relationship quick-pick chips (Partner / Family / Work / Friend / VIP)
 * - Primary & Optional Secondary Phone numbers (both matched by incoming call & screening engines)
 * - Optional Local Note
 * - Direct shortcuts to Avatar Studio ("Change photo") & Contacts photo sync ("Sync from Contacts")
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactEditProfileSheet(
    person: PreviewPersonRule,
    avatarStatusMessage: String? = null,
    onOpenAvatarStudio: () -> Unit,
    onSyncPhotoFromContacts: () -> Unit,
    onSave: (
        displayName: String,
        phoneNumber: String,
        secondaryPhoneNumber: String,
        relationshipTag: String,
        personalNote: String,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    val lang = LocalQuietieLanguage.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f

    var nickname by remember(person.id) { mutableStateOf(person.name) }
    var primaryPhone by remember(person.id) { mutableStateOf(person.phoneNumber) }
    var secondaryPhone by remember(person.id) { mutableStateOf(person.secondaryPhoneNumber) }
    var relationshipTag by remember(person.id) { mutableStateOf(person.relationshipTag) }
    var personalNote by remember(person.id) { mutableStateOf(person.personalNote) }

    val canSave = nickname.trim().isNotEmpty()
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = extra.brandSage.copy(alpha = 0.85f),
        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.24f else 0.28f),
        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.26f else 0.38f),
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.16f else 0.24f),
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        cursorColor = extra.brandSage,
    )

    fun submitSave() {
        if (!canSave) return
        onSave(
            nickname.trim(),
            primaryPhone.trim(),
            secondaryPhone.trim(),
            relationshipTag.trim(),
            personalNote.trim(),
        )
        onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
        scrimColor = Color.Black.copy(alpha = 0.34f),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 4.dp),
        ) {
            // Top bar: Cancel | Edit Contact | Save
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("edit_contact_cancel_button"),
                ) {
                    Text(
                        text = tr("Cancel", "取消", "取消"),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = tr("Edit Contact", "编辑联系人", "編輯聯絡人"),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    onClick = { submitSave() },
                    enabled = canSave,
                    shape = RoundedCornerShape(50),
                    color = if (canSave) extra.primaryButtonBg else extra.trackBg,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .testTag("edit_contact_top_save_button"),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = tr("Save", "保存", "儲存"),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = if (canSave) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Centered editable avatar + Change photo / Sync from Contacts pills
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(86.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenAvatarStudio)
                    .testTag("edit_contact_avatar_target"),
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    extra.brandSage.copy(alpha = if (isDark) 0.28f else 0.22f),
                                    Color.Transparent,
                                ),
                            ),
                        ),
                )
                ContactAvatar(
                    person = person,
                    size = 76.dp,
                    showStatusDot = false,
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.94f else 0.96f),
                    border = BorderStroke(1.25.dp, extra.brandSage.copy(alpha = if (isDark) 0.72f else 0.55f)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 3.dp, bottom = 3.dp)
                        .size(26.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = tr("Change photo", "更换头像", "更換頭像"),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    onClick = onOpenAvatarStudio,
                    shape = RoundedCornerShape(50),
                    color = extra.brandSage.copy(alpha = if (isDark) 0.16f else 0.12f),
                    border = BorderStroke(1.dp, extra.brandSage.copy(alpha = if (isDark) 0.36f else 0.28f)),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 34.dp)
                        .testTag("edit_contact_change_photo_pill"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = null,
                            tint = extra.brandSage,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tr("Change photo", "更换头像", "更換頭像"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = extra.brandSage,
                        )
                    }
                }

                Surface(
                    onClick = onSyncPhotoFromContacts,
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.34f else 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.24f else 0.20f)),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 34.dp)
                        .testTag("edit_contact_sync_contacts_pill"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Sync,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tr("Sync from Contacts", "同步通讯录头像", "同步通訊錄頭像"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            AnimatedVisibility(visible = !avatarStatusMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = extra.brandSage.copy(alpha = if (isDark) 0.16f else 0.12f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                ) {
                    Text(
                        text = avatarStatusMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = extra.brandSage,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Grouped glass form card
            QuietieCard(
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    // 1. Nickname / Display Name
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = tr("Nickname", "昵称 / 显示名称", "暱稱 / 顯示名稱"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                        OutlinedTextField(
                            value = nickname,
                            onValueChange = { if (it.length <= 48) nickname = it },
                            singleLine = true,
                            placeholder = {
                                Text(
                                    text = tr("Enter display name", "输入昵称或备注名", "輸入暱稱或備註名"),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            },
                            trailingIcon = if (nickname.isNotEmpty()) {
                                {
                                    IconButton(onClick = { nickname = "" }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = tr("Clear", "清空", "清空"),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            } else {
                                null
                            },
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_contact_nickname_input"),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val originalLabel = person.systemContactName.ifBlank { person.name }
                        Text(
                            text = tr(
                                "Original contact name \"$originalLabel\" is kept for caller matching.",
                                "修改后仍保留系统原名「$originalLabel」参与来电识别。",
                                "修改後仍保留系統原名「$originalLabel」參與來電識別。",
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f),
                        )
                    }

                    // 2. Relationship Tag Chips
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = tr("Relationship", "关系标签", "關係標籤"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                        ) {
                            QUIETIE_RELATIONSHIP_PRESETS.forEach { tagKey ->
                                val selected = relationshipTag.equals(tagKey, ignoreCase = true)
                                Surface(
                                    onClick = {
                                        relationshipTag = if (selected) "" else tagKey
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) {
                                        extra.primaryButtonBg
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.30f else 0.45f)
                                    },
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (selected) {
                                            Color.Transparent
                                        } else {
                                            MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.22f else 0.18f)
                                        },
                                    ),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 36.dp)
                                        .testTag("edit_contact_tag_${tagKey.lowercase()}"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    ) {
                                        Text(
                                            text = localizedRelationshipTag(tagKey, lang),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontSize = 13.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            ),
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Primary Phone
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = tr("Primary Phone", "主号码", "主號碼"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                        OutlinedTextField(
                            value = primaryPhone,
                            onValueChange = { if (it.length <= 32) primaryPhone = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = QuietieMonoFontFamily),
                            placeholder = {
                                Text(
                                    text = tr("e.g. 021-082-34561", "例如 138-0000-0000", "例如 0912-345-678"),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = QuietieMonoFontFamily),
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_contact_primary_phone_input"),
                        )
                    }

                    // 4. Secondary Phone (Optional)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = tr("Secondary Phone (Optional)", "备用号码（选填）", "備用號碼（選填）"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                        OutlinedTextField(
                            value = secondaryPhone,
                            onValueChange = { if (it.length <= 32) secondaryPhone = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = QuietieMonoFontFamily),
                            placeholder = {
                                Text(
                                    text = tr("+ Add backup or work number", "+ 添加工作号或副号", "+ 新增工作號或副號"),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_contact_secondary_phone_input"),
                        )
                    }

                    // 5. Local Note (Optional)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = tr("Local Note (Optional)", "本地备注（选填）", "本地備註（選填）"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                        OutlinedTextField(
                            value = personalNote,
                            onValueChange = { if (it.length <= 80) personalNote = it },
                            singleLine = true,
                            placeholder = {
                                Text(
                                    text = tr("e.g. Night shift, always answer", "例如：夜班、紧急必接", "例如：夜班、緊急必接"),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_contact_note_input"),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Primary full-width Save Changes pill CTA
            Surface(
                onClick = { submitSave() },
                enabled = canSave,
                shape = RoundedCornerShape(50),
                color = if (canSave) extra.primaryButtonBg else extra.trackBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("edit_contact_save_changes_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = tr("Save Changes", "保存修改", "儲存變更"),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = if (canSave) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
