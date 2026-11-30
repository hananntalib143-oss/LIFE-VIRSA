package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AppChannel
import com.example.data.model.AssetType
import com.example.data.model.CharacterIdentityType
import com.example.data.model.FamilyMember
import com.example.data.model.LifeResponsibility
import com.example.data.model.PhoneMessage
import com.example.data.model.PlayerProfile
import com.example.data.model.PublicPlayer
import com.example.data.model.ResponsibilityCategory
import com.example.data.model.SafetyReport
import com.example.data.model.VirtualAsset
import com.example.maps.WorldCatalog
import com.example.simulation.PropertyListing
import com.example.simulation.ShopItem
import com.example.simulation.SimulationCatalog
import com.example.ui.theme.DangerRed
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PremiumGold
import com.example.ui.theme.SignatureTeal
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

enum class VirtualPhoneApp(val label: String, val icon: ImageVector, val accent: Color) {
    BANKING("Banking", Icons.Default.AccountBalance, SuccessGreen),
    MAPS("Maps", Icons.Default.Map, SignatureTeal),
    MESSAGES("Messages", Icons.Default.Message, Color(0xFF6BA6FF)),
    CONTACTS("Contacts", Icons.Default.Contacts, PremiumGold),
    CALLS("Calls", Icons.Default.Call, SuccessGreen),
    EMAIL("Email", Icons.Default.Email, Color(0xFF9E8CFF)),
    JOB_PORTAL("Jobs", Icons.Default.Work, PremiumGold),
    REAL_ESTATE("Real Estate", Icons.Default.Apartment, SignatureTeal),
    SHOPPING("Shopping", Icons.Default.ShoppingBag, WarningAmber),
    SOCIAL("Social", Icons.Default.Forum, Color(0xFF6BA6FF)),
    BUSINESS("Business", Icons.Default.BusinessCenter, PremiumGold),
    CALENDAR("Calendar", Icons.Default.CalendarMonth, Color(0xFFD96C6C)),
    WEATHER("Weather", Icons.Default.WbSunny, WarningAmber),
    GALLERY("Gallery", Icons.Default.PhotoLibrary, SignatureTeal),
    SETTINGS("Settings", Icons.Default.Settings, Color(0xFF99A6B8))
}

@Composable
fun SmartphoneScreen(
    profile: PlayerProfile,
    family: List<FamilyMember>,
    responsibilities: List<LifeResponsibility>,
    assets: List<VirtualAsset>,
    messages: List<PhoneMessage>,
    publicPlayers: List<PublicPlayer>,
    safetyReports: List<SafetyReport>,
    initialApp: VirtualPhoneApp? = null,
    onNavigateToMaps: () -> Unit,
    onNavigateToJobs: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onBankTransfer: (Boolean, Long) -> Unit,
    onPurchaseProperty: (PropertyListing) -> Unit,
    onPurchaseShopItem: (ShopItem) -> Unit,
    onLaunchBusiness: (String, String) -> Unit,
    onSendMessage: (AppChannel, String, String, String, CharacterIdentityType) -> Unit,
    onMarkMessageRead: (PhoneMessage) -> Unit,
    onAddSchedule: (String, ResponsibilityCategory, String, String) -> Unit,
    onUpdateAvatarUri: (String) -> Unit,
    onBlockOrReport: (String, String, String, String) -> Unit
) {
    var activeApp by rememberSaveable(initialApp) { mutableStateOf(initialApp) }
    var dndEnabled by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = activeApp != null) {
        activeApp = null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        // Smartphone OS Bezel Frame
        Card(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // VIRTUAL PHONE STATUS BAR
                Surface(color = MidnightNavy) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = profile.simTimeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (activeApp == null) "VistaOS • ${profile.currentCity}" else activeApp!!.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = PremiumGold
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Wifi, contentDescription = "Wi-Fi", tint = SignatureTeal, modifier = Modifier.size(14.dp))
                            Icon(Icons.Default.SignalCellularAlt, contentDescription = "Signal", tint = Color.White, modifier = Modifier.size(14.dp))
                            Icon(Icons.Default.BatteryFull, contentDescription = "Battery", tint = SuccessGreen, modifier = Modifier.size(15.dp))
                        }
                    }
                }

                if (activeApp == null) {
                    // PHONE HOME SCREEN & LAUNCHER
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            // Quick Settings Bar
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("VistaOS Quick Bar", style = MaterialTheme.typography.labelLarge)
                                        Text(
                                            "${messages.count { it.unread }} unread • Bank $${profile.bankBalance}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("DND", style = MaterialTheme.typography.labelSmall)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Switch(checked = dndEnabled, onCheckedChange = { dndEnabled = it })
                                    }
                                }
                            }
                        }

                        // 15 Apps Grid (3 columns)
                        val apps = VirtualPhoneApp.entries
                        items(apps.chunked(3)) { rowApps ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowApps.forEach { app ->
                                    PhoneAppIconTile(
                                        app = app,
                                        badgeCount = when (app) {
                                            VirtualPhoneApp.MESSAGES -> messages.count { it.appChannel == AppChannel.SMS.name && it.unread }
                                            VirtualPhoneApp.EMAIL -> messages.count { it.appChannel == AppChannel.EMAIL.name && it.unread }
                                            else -> 0
                                        },
                                        onClick = {
                                            when (app) {
                                                VirtualPhoneApp.MAPS -> onNavigateToMaps()
                                                VirtualPhoneApp.JOB_PORTAL -> onNavigateToJobs()
                                                VirtualPhoneApp.SETTINGS -> onNavigateToSettings()
                                                else -> activeApp = app
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // ACTIVE MINI-APP HEADER
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { activeApp = null },
                            modifier = Modifier.testTag("phone_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to phone home")
                        }
                        Text(activeApp!!.label, style = MaterialTheme.typography.titleLarge)
                    }

                    when (activeApp!!) {
                        VirtualPhoneApp.BANKING -> BankingMiniApp(profile, assets, onBankTransfer)
                        VirtualPhoneApp.MESSAGES -> MessagingMiniApp(AppChannel.SMS, messages, onSendMessage, onMarkMessageRead)
                        VirtualPhoneApp.EMAIL -> MessagingMiniApp(AppChannel.EMAIL, messages, onSendMessage, onMarkMessageRead)
                        VirtualPhoneApp.CALLS -> MessagingMiniApp(AppChannel.CALL_LOG, messages, onSendMessage, onMarkMessageRead)
                        VirtualPhoneApp.CONTACTS -> ContactsMiniApp(family, publicPlayers, safetyReports, onSendMessage, onBlockOrReport)
                        VirtualPhoneApp.REAL_ESTATE -> RealEstateMiniApp(profile, assets, onPurchaseProperty)
                        VirtualPhoneApp.SHOPPING -> ShoppingMiniApp(profile, assets, onPurchaseShopItem)
                        VirtualPhoneApp.SOCIAL -> SocialMiniApp(profile, messages, publicPlayers, safetyReports, onSendMessage, onBlockOrReport)
                        VirtualPhoneApp.BUSINESS -> BusinessMiniApp(profile, assets, onLaunchBusiness)
                        VirtualPhoneApp.CALENDAR -> CalendarMiniApp(responsibilities, onAddSchedule)
                        VirtualPhoneApp.WEATHER -> WeatherMiniApp(profile)
                        VirtualPhoneApp.GALLERY -> GalleryMiniApp(profile, assets, onUpdateAvatarUri)
                        else -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun PhoneAppIconTile(
    app: VirtualPhoneApp,
    badgeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
            .testTag("phone_app_${app.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = app.accent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, app.accent.copy(alpha = 0.45f)),
                modifier = Modifier.size(54.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(app.icon, contentDescription = app.label, tint = app.accent, modifier = Modifier.size(26.dp))
                }
            }
            if (badgeCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = DangerRed,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(18.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(badgeCount.toString(), style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(app.label, style = MaterialTheme.typography.labelMedium, maxLines = 1, textAlign = TextAlign.Center)
    }
}

@Composable
private fun BankingMiniApp(
    profile: PlayerProfile,
    assets: List<VirtualAsset>,
    onTransfer: (Boolean, Long) -> Unit
) {
    val txList = assets.filter { it.assetType == AssetType.BANK_TX.name }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MidnightNavy), border = BorderStroke(1.dp, PremiumGold)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Vista National Bank", style = MaterialTheme.typography.labelMedium, color = PremiumGold)
                    Text("Bank Balance: $${profile.bankBalance}", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text("Cash on Hand: $${profile.cashBalance}  •  Monthly Salary: $${profile.monthlySalary}", style = MaterialTheme.typography.bodySmall, color = SignatureTeal)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onTransfer(true, 250L) }, modifier = Modifier.weight(1f)) { Text("Deposit $250") }
                        OutlinedButton(onClick = { onTransfer(false, 250L) }, modifier = Modifier.weight(1f)) { Text("Withdraw $250") }
                    }
                }
            }
        }
        item { Text("Ledger History", style = MaterialTheme.typography.titleMedium) }
        items(txList, key = { it.id }) { tx ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(tx.title, style = MaterialTheme.typography.titleMedium)
                        Text(tx.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = if (tx.valueAmount >= 0) "+$${tx.valueAmount}" else "-$${-tx.valueAmount}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (tx.valueAmount >= 0) SuccessGreen else DangerRed
                    )
                }
            }
        }
    }
}

@Composable
private fun MessagingMiniApp(
    channel: AppChannel,
    messages: List<PhoneMessage>,
    onSend: (AppChannel, String, String, String, CharacterIdentityType) -> Unit,
    onMarkRead: (PhoneMessage) -> Unit
) {
    val list = messages.filter { it.appChannel == channel.name }
    var recipient by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = recipient, onValueChange = { recipient = it }, label = { Text("Recipient") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Message / Note") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onSend(channel, recipient, channel.name, text, CharacterIdentityType.PLAYER)
                            text = ""
                        },
                        enabled = text.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Send") }
                }
            }
        }
        items(list, key = { it.id }) { msg ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onMarkRead(msg) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (msg.unread) 0.7f else 0.35f))
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(msg.senderName, style = MaterialTheme.typography.titleMedium)
                        Text(msg.timestampLabel, style = MaterialTheme.typography.labelSmall, color = PremiumGold)
                    }
                    if (msg.subject.isNotBlank()) {
                        Text(msg.subject, style = MaterialTheme.typography.labelMedium, color = SignatureTeal)
                    }
                    Text(msg.body, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun ContactsMiniApp(
    family: List<FamilyMember>,
    publicPlayers: List<PublicPlayer>,
    safetyReports: List<SafetyReport>,
    onSend: (AppChannel, String, String, String, CharacterIdentityType) -> Unit,
    onBlockOrReport: (String, String, String, String) -> Unit
) {
    val blockedIds = remember(safetyReports) { safetyReports.filter { it.actionType == "BLOCK" }.map { it.targetId }.toSet() }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Family Contacts", style = MaterialTheme.typography.titleMedium) }
        items(family, key = { it.id }) { member ->
            ContactRow(
                name = member.fullName,
                subtitle = "${member.relationType} • ${member.occupation}",
                badge = "FAMILY",
                onCall = { onSend(AppChannel.CALL_LOG, member.fullName, "Voice Call", "Connected with ${member.fullName}.", CharacterIdentityType.NPC) }
            )
        }
        item { Text("Simulated Citizens (NPCs)", style = MaterialTheme.typography.titleMedium) }
        items(SimulationCatalog.simulatedNpcs, key = { it.npcId }) { npc ->
            ContactRow(
                name = npc.fullName,
                subtitle = "${npc.occupation} • ${npc.city}",
                badge = "SIMULATED NPC",
                onCall = { onSend(AppChannel.CALL_LOG, npc.fullName, "Call", "Chatted with simulated citizen ${npc.fullName}.", CharacterIdentityType.NPC) }
            )
        }
        item { Text("Real Registered Players (Opt-In)", style = MaterialTheme.typography.titleMedium) }
        val visiblePlayers = publicPlayers.filter { it.userId !in blockedIds }
        if (visiblePlayers.isEmpty()) {
            item { Text("No discoverable online players right now.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(visiblePlayers, key = { it.userId }) { player ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(player.displayName, style = MaterialTheme.typography.titleMedium)
                            Text("REGISTERED PLAYER • ${player.city} • ${player.occupation}", style = MaterialTheme.typography.labelSmall, color = SignatureTeal)
                        }
                        IconButton(onClick = { onBlockOrReport(player.userId, player.displayName, "BLOCK", "Blocked from contacts") }) {
                            Icon(Icons.Default.Block, contentDescription = "Block player", tint = WarningAmber)
                        }
                        IconButton(onClick = { onBlockOrReport(player.userId, player.displayName, "REPORT", "Reported profile") }) {
                            Icon(Icons.Default.Flag, contentDescription = "Report player", tint = DangerRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactRow(name: String, subtitle: String, badge: String, onCall: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                Text("$badge • $subtitle", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onCall) {
                Icon(Icons.Default.Call, contentDescription = "Call $name", tint = SuccessGreen)
            }
        }
    }
}

@Composable
private fun RealEstateMiniApp(
    profile: PlayerProfile,
    assets: List<VirtualAsset>,
    onBuy: (PropertyListing) -> Unit
) {
    val owned = assets.filter { it.assetType == AssetType.PROPERTY.name }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Owned Properties (${owned.size})", style = MaterialTheme.typography.titleMedium) }
        items(owned, key = { it.id }) { prop ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))) {
                Column(Modifier.padding(12.dp)) {
                    Text(prop.title, style = MaterialTheme.typography.titleMedium)
                    Text("${prop.subtitle} • Yield +$${prop.monthlyYield}/mo", style = MaterialTheme.typography.bodySmall, color = SuccessGreen)
                }
            }
        }
        item { Text("Property Market (Bank: $${profile.bankBalance})", style = MaterialTheme.typography.titleMedium) }
        items(SimulationCatalog.properties, key = { it.propertyId }) { listing ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(listing.title, style = MaterialTheme.typography.titleMedium)
                    Text("${listing.neighborhood}, ${listing.city} • Price $${listing.price} • Yield +$${listing.monthlyRentOrYield}/mo", style = MaterialTheme.typography.bodySmall, color = PremiumGold)
                    Text(listing.description, style = MaterialTheme.typography.bodySmall)
                    Button(onClick = { onBuy(listing) }, modifier = Modifier.fillMaxWidth()) { Text("Acquire Property") }
                }
            }
        }
    }
}

@Composable
private fun ShoppingMiniApp(
    profile: PlayerProfile,
    assets: List<VirtualAsset>,
    onBuy: (ShopItem) -> Unit
) {
    val owned = assets.filter { it.assetType == AssetType.PURCHASE.name }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Marketplace (Bank: $${profile.bankBalance}) • Owned: ${owned.size}", style = MaterialTheme.typography.titleMedium) }
        items(SimulationCatalog.shopItems, key = { it.itemId }) { item ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                        Text("${item.benefitLabel} • $${item.price}", style = MaterialTheme.typography.bodySmall, color = SignatureTeal)
                    }
                    Button(onClick = { onBuy(item) }) { Text("Buy") }
                }
            }
        }
    }
}

@Composable
private fun SocialMiniApp(
    profile: PlayerProfile,
    messages: List<PhoneMessage>,
    publicPlayers: List<PublicPlayer>,
    safetyReports: List<SafetyReport>,
    onPost: (AppChannel, String, String, String, CharacterIdentityType) -> Unit,
    onBlockOrReport: (String, String, String, String) -> Unit
) {
    var postText by remember { mutableStateOf("") }
    val blockedNames = remember(safetyReports) { safetyReports.filter { it.actionType == "BLOCK" }.map { it.targetName }.toSet() }
    val posts = messages.filter { it.appChannel == AppChannel.SOCIAL.name && it.senderName !in blockedNames }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            OutlinedTextField(value = postText, onValueChange = { postText = it }, label = { Text("Share a status update") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = {
                    onPost(AppChannel.SOCIAL, "${profile.characterName} • Registered Player", profile.currentCity, postText, CharacterIdentityType.PLAYER)
                    postText = ""
                },
                enabled = postText.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Post to Vista Social") }
        }
        items(posts, key = { it.id }) { post ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(post.senderName, style = MaterialTheme.typography.titleMedium)
                        Text(post.senderType, style = MaterialTheme.typography.labelSmall, color = PremiumGold)
                    }
                    Text(post.body, style = MaterialTheme.typography.bodySmall)
                    Row {
                        IconButton(onClick = { onBlockOrReport(post.id, post.senderName, "REPORT", "Social post report") }) {
                            Icon(Icons.Default.Flag, contentDescription = "Report post", tint = DangerRed, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
        if (publicPlayers.isNotEmpty()) {
            item { Text("Registered Community Members: ${publicPlayers.size}", style = MaterialTheme.typography.labelMedium, color = SignatureTeal) }
        }
    }
}

@Composable
private fun BusinessMiniApp(
    profile: PlayerProfile,
    assets: List<VirtualAsset>,
    onLaunch: (String, String) -> Unit
) {
    val ventures = assets.filter { it.assetType == AssetType.BUSINESS.name }
    var name by remember { mutableStateOf("") }
    var sector by remember { mutableStateOf("Software Studio") }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Launch New Enterprise ($2,500 Capital)", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Company Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sector, onValueChange = { sector = it }, label = { Text("Industry Sector") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = { onLaunch(name, sector); name = "" },
                        enabled = name.trim().length >= 3,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Register Venture in ${profile.currentCity}") }
                }
            }
        }
        items(ventures, key = { it.id }) { biz ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))) {
                Column(Modifier.padding(12.dp)) {
                    Text(biz.title, style = MaterialTheme.typography.titleMedium)
                    Text("${biz.subtitle} • Projected Revenue: +$${biz.monthlyYield}/mo", style = MaterialTheme.typography.bodySmall, color = SuccessGreen)
                }
            }
        }
    }
}

@Composable
private fun CalendarMiniApp(
    responsibilities: List<LifeResponsibility>,
    onAddSchedule: (String, ResponsibilityCategory, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("03:00 PM") }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("New Appointment / Task") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = { onAddSchedule(title, ResponsibilityCategory.APPOINTMENT, time, "City Center"); title = "" },
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Add to Life Schedule") }
        }
        items(responsibilities, key = { it.id }) { item ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(item.title, style = MaterialTheme.typography.titleMedium)
                    Text("${item.scheduledTime} • ${item.locationName}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun WeatherMiniApp(profile: PlayerProfile) {
    val cfg = remember(profile.currentCity) { WorldCatalog.findCityConfig(profile.currentCity) }
    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(Icons.Default.WbSunny, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(48.dp))
        Text("${cfg.city}, ${cfg.country}", style = MaterialTheme.typography.headlineMedium)
        Text(profile.weatherSummary, style = MaterialTheme.typography.titleLarge, color = SignatureTeal)
        Text("Basin / Feature: ${cfg.riverOrFeatureName}", style = MaterialTheme.typography.bodyMedium)
        Text("Tomorrow: Mild & Sunny • Day +2: Gentle Foothill Breeze", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun GalleryMiniApp(
    profile: PlayerProfile,
    assets: List<VirtualAsset>,
    onUpdateAvatarUri: (String) -> Unit
) {
    val photos = assets.filter { it.assetType == AssetType.GALLERY_PHOTO.name }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let { onUpdateAvatarUri(it.toString()) }
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Button(
                onClick = {
                    photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Select Avatar Photo (Zero-Permission Picker)")
            }
        }
        if (!profile.avatarUri.isNullOrBlank()) {
            item {
                Card {
                    AsyncImage(
                        model = Uri.parse(profile.avatarUri),
                        contentDescription = "Selected avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(180.dp)
                    )
                }
            }
        }
        items(photos, key = { it.id }) { p ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(p.title, style = MaterialTheme.typography.titleMedium)
                    Text(p.subtitle, style = MaterialTheme.typography.bodySmall, color = SignatureTeal)
                }
            }
        }
    }
}
