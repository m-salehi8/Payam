package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.sms.DeviceContact
import com.example.sms.SimSlotInfo
import com.example.ui.components.AmbientAuroraOrb
import com.example.ui.components.GroupedListRowContainer
import com.example.ui.components.HairlineCard
import com.example.ui.components.SectionLabelHeader
import com.example.ui.components.pressScale
import com.example.ui.theme.LocalDisplaySettings
import com.example.ui.theme.MidnightGradientBackdrop
import com.example.ui.theme.PayamYarTokens
import com.example.ui.theme.PersonalSky
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.util.PersianFormatters

@Composable
fun NewMessageScreen(
    recipientInput: String,
    bodyText: String,
    contacts: List<DeviceContact>,
    hasContactsPermission: Boolean,
    isSending: Boolean,
    onRecipientChange: (String) -> Unit,
    onBodyChange: (String) -> Unit,
    onRequestContactsPermission: () -> Unit,
    onSendClick: (recipientNumber: String, recipientName: String, body: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    availableSims: List<SimSlotInfo> = emptyList(),
    selectedSimSubscriptionId: Int? = null,
    onSelectSim: (Int) -> Unit = {},
    showEnableDualSimPrompt: Boolean = false,
    onRequestPhoneStatePermission: () -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val display = LocalDisplaySettings.current
    val isRtl = display.isRtl

    var selectedContact by remember { mutableStateOf<DeviceContact?>(null) }

    val filteredContacts = remember(contacts, recipientInput) {
        val q = PersianFormatters.normalizeForSearch(recipientInput.trim())
        if (q.isBlank()) {
            contacts.take(40)
        } else {
            val compactQ = q.replace(" ", "").replace("-", "")
            contacts.filter {
                PersianFormatters.normalizeForSearch(it.name).contains(q) ||
                    PersianFormatters.normalizeForSearch(it.phoneNumber)
                        .replace(" ", "")
                        .replace("-", "")
                        .contains(compactQ)
            }.take(40)
        }
    }

    val effectiveNumber = (selectedContact?.phoneNumber ?: recipientInput).trim()
    val effectiveName = selectedContact?.name?.ifBlank { effectiveNumber } ?: effectiveNumber
    val hasValidRecipient = effectiveNumber.any { it.isDigit() } && effectiveNumber.length >= 3

    MidnightGradientBackdrop(
        ambientAccent = PayamYarTokens.Colors.AccentBlue,
        showTopGlow = true,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.ime.only(WindowInsetsSides.Bottom))
        ) {
            // Top Header extending cleanly behind status bar
            Surface(
                color = PayamYarTokens.Colors.SurfaceCard.copy(alpha = 0.90f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("new_msg_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = if (isRtl) "بازگشت" else "Back",
                                tint = TextPrimary
                            )
                        }
                        Text(
                            text = if (isRtl) "پیام جدید" else "New Message",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }

                    // Recipient Field
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isRtl) "به:" else "To:",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                        if (selectedContact != null) {
                            Surface(
                                shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
                                color = PayamYarTokens.Colors.AccentBlueSoft,
                                border = BorderStroke(1.dp, PayamYarTokens.Colors.AccentBlue.copy(alpha = 0.45f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = selectedContact!!.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = selectedContact!!.phoneNumber,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = PersonalSky
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            selectedContact = null
                                            onRecipientChange("")
                                        },
                                        modifier = Modifier.testTag("new_msg_clear_contact")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove recipient",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            TextField(
                                value = recipientInput,
                                onValueChange = onRecipientChange,
                                placeholder = {
                                    Text(
                                        text = if (isRtl) "شماره یا نام مخاطب..." else "Phone number or contact name...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextMuted
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                                trailingIcon = {
                                    if (recipientInput.isNotEmpty()) {
                                        IconButton(onClick = { onRecipientChange("") }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Clear",
                                                tint = TextMuted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = PayamYarTokens.Colors.SurfaceElevated,
                                    unfocusedContainerColor = PayamYarTokens.Colors.SurfaceElevated,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    cursorColor = PayamYarTokens.Colors.AccentBlueBright
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .border(1.dp, PayamYarTokens.Colors.HairlineBorder, RoundedCornerShape(PayamYarTokens.Radii.Pill))
                                    .testTag("new_msg_recipient_input")
                            )
                        }
                    }
                    HorizontalDivider(color = PayamYarTokens.Colors.HairlineDivider)
                }
            }

            // Contacts Picker List (virtualized LazyColumn)
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
            ) {
                if (selectedContact == null) {
                    if (!hasContactsPermission) {
                        item(key = "contacts_perm_hint", contentType = "banner") {
                            HairlineCard {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = if (isRtl) {
                                            "برای انتخاب سریع مخاطب، دسترسی مخاطبین را فعال کنید یا شماره را بالا وارد نمایید."
                                        } else {
                                            "Grant Contacts permission to pick recipients quickly, or type any phone number above."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                    OutlinedButton(
                                        onClick = onRequestContactsPermission,
                                        shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
                                        border = BorderStroke(1.dp, PayamYarTokens.Colors.AccentBlue.copy(alpha = 0.50f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("new_msg_request_contacts_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Contacts,
                                            contentDescription = null,
                                            tint = PayamYarTokens.Colors.AccentBlueBright,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.size(8.dp))
                                        Text(
                                            text = if (isRtl) "اعطای دسترسی مخاطبین" else "Allow Contacts Access",
                                            color = PayamYarTokens.Colors.AccentBlueBright
                                        )
                                    }
                                }
                            }
                        }
                    } else if (filteredContacts.isNotEmpty()) {
                        item(key = "contacts_header", contentType = "section_header") {
                            SectionLabelHeader(
                                title = if (isRtl) "مخاطبین" else "CONTACTS",
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }
                        itemsIndexed(
                            items = filteredContacts,
                            key = { _, contact -> "contact_${contact.phoneNumber}_${contact.name}" },
                            contentType = { _, _ -> "contact_row" }
                        ) { idx, contact ->
                            GroupedListRowContainer(
                                isFirst = idx == 0,
                                isLast = idx == filteredContacts.lastIndex,
                                dividerStartPadding = 68.dp,
                                dividerEndPadding = 14.dp
                            ) {
                                ContactPickerRow(
                                    contact = contact,
                                    onClick = {
                                        selectedContact = contact
                                        onRecipientChange(contact.phoneNumber)
                                    }
                                )
                            }
                        }
                    } else if (recipientInput.isNotBlank() && hasValidRecipient) {
                        item(key = "direct_number_ready") {
                            HairlineCard(borderColor = PayamYarTokens.Colors.AccentBlue.copy(alpha = 0.35f)) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(PayamYarTokens.Colors.AccentBlueSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Person,
                                            contentDescription = null,
                                            tint = PayamYarTokens.Colors.AccentBlueBright,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = if (isRtl) "ارسال به شماره" else "Send to number",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextSecondary
                                        )
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = effectiveNumber,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item(key = "ready_to_type_hint") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AmbientAuroraOrb(orbSize = 96.dp)
                                Text(
                                    text = if (isRtl) "گفتگو با ${selectedContact!!.name}" else "Chat with ${selectedContact!!.name}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (isRtl) "پیام خود را پایین بنویسید و ارسال کنید" else "Write your message below and tap Send",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }

            // Bottom Morphing Composer Bar with Dual-SIM Selector
            ChatComposerBar(
                text = bodyText,
                onTextChange = onBodyChange,
                isSending = isSending,
                canSend = hasValidRecipient && bodyText.isNotBlank() && !isSending,
                onSendClick = { onSendClick(effectiveNumber, effectiveName, bodyText) },
                availableSims = availableSims,
                selectedSimSubscriptionId = selectedSimSubscriptionId,
                onSelectSim = onSelectSim,
                showEnableDualSimPrompt = showEnableDualSimPrompt,
                onRequestPhoneStatePermission = onRequestPhoneStatePermission,
                inputTestTag = "new_msg_body_input",
                sendTestTag = "new_msg_send_button"
            )
        }
    }
}

@Composable
private fun ContactPickerRow(
    contact: DeviceContact,
    onClick: () -> Unit
) {
    val accent = senderAvatarColor(contact.phoneNumber)
    val initials = remember(contact.name) { PersianFormatters.extractAvatarInitials(contact.name) }
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interactionSource, pressedScale = 0.985f)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f))
                .border(1.dp, accent.copy(alpha = 0.32f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (initials.isNotEmpty()) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    maxLines = 1
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = contact.name,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = contact.phoneNumber,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    maxLines = 1
                )
            }
        }
    }
}
