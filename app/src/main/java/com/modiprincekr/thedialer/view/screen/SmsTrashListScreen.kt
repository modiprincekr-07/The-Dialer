package com.modiprincekr.thedialer.view.screen

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.modiprincekr.thedialer.controller.SmsViewModel
import com.modiprincekr.thedialer.controller.util.DefaultSmsManager
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.controller.util.formatDate
import com.modiprincekr.thedialer.modal.data.SmsConversation
import com.modiprincekr.thedialer.view.components.RivoDropdownMenu
import com.modiprincekr.thedialer.view.components.RivoDropdownMenuItem
import com.modiprincekr.thedialer.view.components.SettingsPillTopAppBar
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.modiprincekr.thedialer.view.theme.settingsMotionBlur
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.ContactDetailsScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinActivityViewModel

@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun SmsTrashListScreen(
    navigator: DestinationsNavigator
) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val smsVM = koinActivityViewModel<SmsViewModel>()
    val settingsVer by prefs.settingsChanged.collectAsState()

    val rawConversations by smsVM.filteredConversations.collectAsState()
    val trashThreadIds = remember(settingsVer) { prefs.getSmsTrashThreadIds() }
    val trashConversations = remember(rawConversations, trashThreadIds) {
        rawConversations.filter { trashThreadIds.contains(it.threadId) }.sortedByDescending { it.date }
    }

    val autoColor = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_COLORFUL_AVATARS, true)
    }
    val showAvatar = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_SMS_SHOW_AVATAR, true)
    }
    val use24HourTime = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_CALL_TIME_FORMAT_24H, false)
    }

    var selectedConvForMenu by remember { mutableStateOf<SmsConversation?>(null) }
    var threadToDeletePermanently by remember { mutableStateOf<SmsConversation?>(null) }
    var showEmptyTrashDialog by remember { mutableStateOf(false) }
    var showDefaultSmsRequiredDialog by remember { mutableStateOf(false) }

    val defaultSmsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        smsVM.refreshConversations()
    }

    com.modiprincekr.thedialer.view.theme.ExpandingScreenContainer(onClose = { navigator.navigateUp() }) { closeWithAnimation ->
        Scaffold(
            modifier = Modifier.settingsMotionBlur(),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                SettingsPillTopAppBar(
                    title = "Trash",
                    onBackClick = { closeWithAnimation() },
                    actions = {
                        if (trashConversations.isNotEmpty()) {
                            TextButton(
                                onClick = { showEmptyTrashDialog = true },
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text("Empty")
                            }
                        }
                    }
                )
            }
        ) { paddingValues ->
            if (trashConversations.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(72.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                        Text(
                            text = "Trash is empty",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Deleted conversations moved here can be restored or permanently removed",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    itemsIndexed(
                        items = trashConversations,
                        key = { _, conv -> conv.threadId }
                    ) { index, conv ->
                        val isFirst = index == 0
                        val isLast = index == trashConversations.size - 1
                        val itemShape = RoundedCornerShape(
                            topStart = if (isFirst) 20.dp else 4.dp,
                            topEnd = if (isFirst) 20.dp else 4.dp,
                            bottomStart = if (isLast) 20.dp else 4.dp,
                            bottomEnd = if (isLast) 20.dp else 4.dp
                        )

                        Surface(
                            shape = itemShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                if (!isFirst) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                        thickness = 0.5.dp
                                    )
                                }
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    ConversationItemRow(
                                        conversation = conv,
                                        timeStr = if (conv.date <= 0) "" else formatDate(conv.date, use24HourTime),
                                        isSelected = false,
                                        isSelectionMode = false,
                                        autoColor = autoColor,
                                        showAvatar = showAvatar,
                                        shape = itemShape,
                                        onClick = {
                                            selectedConvForMenu = conv
                                        },
                                        onLongClick = {
                                            selectedConvForMenu = conv
                                        },
                                        onAvatarClick = {
                                            navigator.navigate(
                                                ContactDetailsScreenDestination(
                                                    phoneNumber = conv.address
                                                )
                                            )
                                        }
                                    )

                                    if (selectedConvForMenu?.threadId == conv.threadId) {
                                        RivoDropdownMenu(
                                            expanded = true,
                                            onDismissRequest = { selectedConvForMenu = null }
                                        ) {
                                            RivoDropdownMenuItem(
                                                text = "Restore",
                                                icon = Icons.Outlined.Restore,
                                                iconTint = Color(0xFF4CAF50),
                                                onClick = {
                                                    selectedConvForMenu = null
                                                    prefs.setSmsThreadInTrash(conv.threadId, false)
                                                    Toast.makeText(context, "Restored chat", Toast.LENGTH_SHORT).show()
                                                }
                                            )
                                            RivoDropdownMenuItem(
                                                text = "Delete permanently",
                                                icon = Icons.Outlined.DeleteForever,
                                                iconTint = MaterialTheme.colorScheme.error,
                                                isDestructive = true,
                                                onClick = {
                                                    selectedConvForMenu = null
                                                    threadToDeletePermanently = conv
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }

    threadToDeletePermanently?.let { conv ->
        AlertDialog(
            onDismissRequest = { threadToDeletePermanently = null },
            icon = { Icon(Icons.Outlined.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Delete permanently?") },
            text = { Text("This will permanently delete the conversation with ${conv.contactName ?: conv.address}. This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val tid = conv.threadId
                        threadToDeletePermanently = null
                        if (!DefaultSmsManager.isDefaultSms(context)) {
                            showDefaultSmsRequiredDialog = true
                        } else {
                            prefs.setSmsThreadInTrash(tid, false)
                            smsVM.deleteThread(tid) { success ->
                                Toast.makeText(
                                    context,
                                    if (success) "Permanently deleted" else "Could not delete conversation",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete permanently")
                }
            },
            dismissButton = {
                TextButton(onClick = { threadToDeletePermanently = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showEmptyTrashDialog) {
        AlertDialog(
            onDismissRequest = { showEmptyTrashDialog = false },
            icon = { Icon(Icons.Outlined.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Empty trash?") },
            text = { Text("All conversations in trash will be permanently deleted. This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showEmptyTrashDialog = false
                        if (!DefaultSmsManager.isDefaultSms(context)) {
                            showDefaultSmsRequiredDialog = true
                        } else {
                            val currentTrash = prefs.getSmsTrashThreadIds().toList()
                            prefs.clearSmsTrash()
                            smsVM.deleteMultipleThreads(currentTrash) { success ->
                                Toast.makeText(
                                    context,
                                    if (success) "Trash emptied" else "Some conversations could not be deleted",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Empty trash")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyTrashDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDefaultSmsRequiredDialog) {
        AlertDialog(
            onDismissRequest = { showDefaultSmsRequiredDialog = false },
            icon = { Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Default SMS app required") },
            text = { Text("Android requires The Dialer to be set as the default SMS app to permanently delete messages or conversations from your device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDefaultSmsRequiredDialog = false
                        DefaultSmsManager.requestDefaultSms(defaultSmsLauncher, context)
                    }
                ) {
                    Text("Set as default")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDefaultSmsRequiredDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
