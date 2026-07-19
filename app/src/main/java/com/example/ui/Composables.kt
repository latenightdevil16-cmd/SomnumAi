package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BulletinPost
import com.example.data.MealStatus
import com.example.data.Student
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// --- Color definitions matching the original web app ---
val ColorBg = Color(0xFF1C1613)
val ColorBg2 = Color(0xFF241C18)
val ColorPaper = Color(0xFFF6EFDD)
val ColorPaper2 = Color(0xFFEEE3C8)
val ColorInk = Color(0xFF2B211A)
val ColorInkSoft = Color(0xFF6B5D4F)
val ColorText = Color(0xFFF1E9D8)
val ColorMuted = Color(0xFFA89A86)
val ColorAccent = Color(0xFFE0902F)
val ColorAccentDim = Color(0xFFA86A26)
val ColorGreen = Color(0xFF7A9B6E)
val ColorRed = Color(0xFFC1554A)
val ColorChalkboard = Color(0xFF22302A)
val ColorChalkboardBorder = Color(0xFF34483E)
val ColorChalkboardText = Color(0xFFF4F8EE)
val ColorChalkboardMuted = Color(0xFF8BA38D)

// --- Helper Date Formatter functions ---
fun timeAgo(ts: Long?): String {
    if (ts == null || ts == 0L) return ""
    val diff = maxOf(0L, System.currentTimeMillis() - ts)
    val mins = diff / 60000
    if (mins < 1) return "just now"
    if (mins < 60) return "${mins}m ago"
    val hrs = mins / 60
    if (hrs < 24) return "${hrs}h ago"
    val days = hrs / 24
    return "${days}d ago"
}

fun dateLabel(ts: Long): String {
    val sdf = SimpleDateFormat("MMM dd", Locale.US)
    return sdf.format(Date(ts))
}

fun dateKey(ts: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return sdf.format(Date(ts))
}

// Group bulletin posts by calendar day
data class BulletinGroup(
    val label: String,
    val sortTs: Long,
    val posts: List<BulletinPost>
)

fun groupByDate(posts: List<BulletinPost>): List<BulletinGroup> {
    val groupsMap = mutableMapOf<String, MutableList<BulletinPost>>()
    val latestTsMap = mutableMapOf<String, Long>()
    
    for (post in posts) {
        val key = dateKey(post.timestamp)
        groupsMap.getOrPut(key) { mutableListOf() }.add(post)
        
        val currentMax = latestTsMap.getOrDefault(key, 0L)
        if (post.timestamp > currentMax) {
            latestTsMap[key] = post.timestamp
        }
    }
    
    return groupsMap.map { (key, groupPosts) ->
        val sortedSubPosts = groupPosts.sortedByDescending { it.timestamp }
        val label = if (groupPosts.isNotEmpty()) dateLabel(groupPosts.first().timestamp) else key
        BulletinGroup(
            label = label,
            sortTs = latestTsMap.getOrDefault(key, 0L),
            posts = sortedSubPosts
        )
    }.sortedByDescending { it.sortTs }
}

@Composable
fun MainLayout(viewModel: DiningHallViewModel) {
    val myStudentId by viewModel.myStudentId.collectAsState()
    
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = ColorBg
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    // Replicate web app's ambient background glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(ColorAccent.copy(alpha = 0.07f), Color.Transparent),
                            center = Offset(size.width * 0.15f, size.height * 0.08f),
                            radius = size.width * 0.8f
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(ColorGreen.copy(alpha = 0.06f), Color.Transparent),
                            center = Offset(size.width * 0.85f, size.height * 0.92f),
                            radius = size.width * 0.9f
                        )
                    )
                }
        ) {
            if (myStudentId == null) {
                NamePickerScreen(viewModel)
            } else {
                val students by viewModel.students.collectAsState()
                val me = students.find { it.id == myStudentId }
                
                if (me != null) {
                    if (me.isAdmin) {
                        AdminScreen(viewModel, me)
                    } else {
                        UserScreen(viewModel, me)
                    }
                } else {
                    // Fallback Name Picker
                    NamePickerScreen(viewModel)
                }
            }
        }
    }
}

// ── NAME PICKER SCREEN ──
@Composable
fun NamePickerScreen(viewModel: DiningHallViewModel) {
    val students by viewModel.students.collectAsState()
    var claimName by remember { mutableStateOf("") }
    var claimKey by remember { mutableStateOf("") }
    var claimMsg by remember { mutableStateOf("") }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(18.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // App Notice pincard wrapper
        NoticeBoardCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Who are you?",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    color = ColorInk,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                
                Text(
                    text = "Pick your name. This device will remember you.",
                    fontSize = 14.sp,
                    color = ColorInkSoft,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                
                // Sorted list of students as buttons
                val sortedStudents = remember(students) {
                    students.sortedBy { it.name.lowercase() }
                }
                
                if (sortedStudents.isEmpty()) {
                    Text(
                        text = "No students added yet. If you're the admin, use 'First time setup' below.",
                        fontSize = 13.sp,
                        fontStyle = FontStyle.Italic,
                        color = ColorInkSoft,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        sortedStudents.forEach { s ->
                            Button(
                                onClick = { viewModel.selectStudent(s.id, s.name) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = ColorInk
                                ),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, Color(0xFFE2D5B4)),
                                contentPadding = PaddingValues(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("name_picker_${s.id}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = s.name + if (s.isAdmin) " 👑" else "",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = ColorInkSoft
                                    )
                                }
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(14.dp))
                
                // Chalk dashed divider line
                DashedDivider()
                
                Text(
                    text = "Don't see your name? Ask the admin to add you.",
                    fontSize = 12.sp,
                    color = ColorInkSoft,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp)
                )
                
                Spacer(modifier = Modifier.height(14.dp))
                
                // Expander detail drawer for "Claim admin"
                var claimExpanded by remember { mutableStateOf(false) }
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { claimExpanded = !claimExpanded }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (claimExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowRight,
                            contentDescription = null,
                            tint = ColorInkSoft,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "First time setup? Claim admin",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = ColorInkSoft
                        )
                    }
                    
                    if (claimExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = claimName,
                                onValueChange = { claimName = it },
                                placeholder = { Text("Your name", color = ColorMuted) },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ColorAccent,
                                    unfocusedBorderColor = Color(0xFFD8CAA8),
                                    focusedTextColor = ColorInk,
                                    unfocusedTextColor = ColorInk,
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            
                            OutlinedTextField(
                                value = claimKey,
                                onValueChange = { claimKey = it },
                                placeholder = { Text("Admin setup key", color = ColorMuted) },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ColorAccent,
                                    unfocusedBorderColor = Color(0xFFD8CAA8),
                                    focusedTextColor = ColorInk,
                                    unfocusedTextColor = ColorInk,
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            
                            Button(
                                onClick = {
                                    if (claimName.trim().isBlank()) {
                                        claimMsg = "Enter your name."
                                        return@Button
                                    }
                                    val anyAdmin = students.any { it.isAdmin }
                                    if (anyAdmin) {
                                        claimMsg = "An admin already exists. Ask them to promote you from inside the app."
                                        return@Button
                                    }
                                    if (claimKey.trim() != "mamas-first-admin-2026") {
                                        claimMsg = "Wrong setup key."
                                        return@Button
                                    }
                                    viewModel.claimAdminBootstrap(claimName.trim())
                                    claimMsg = "Admin claimed successfully!"
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ColorAccent),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Become Admin",
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2A1704)
                                )
                            }
                            
                            if (claimMsg.isNotEmpty()) {
                                Text(
                                    text = claimMsg,
                                    fontSize = 12.sp,
                                    color = ColorRed,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── REGULAR USER SCREEN ──
@Composable
fun UserScreen(viewModel: DiningHallViewModel, me: Student) {
    val mealStatus by viewModel.mealStatus.collectAsState()
    val bulletin by viewModel.bulletin.collectAsState()
    val students by viewModel.students.collectAsState()
    
    var noticeInput by remember { mutableStateOf("") }
    var noticeMsg by remember { mutableStateOf("") }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Shared Custom Header Bar
        TopHeaderBar(
            title = "🍽️ Dining Hall Board",
            subtitle = "Signed in as ${me.name}",
            onSwitchClicked = { viewModel.clearStudentSelection() }
        )
        
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // 1. Signature Chalkboard Meal Status Card
            item {
                ChalkboardStatusCard(mealStatus)
            }
            
            // 2. Notice Bulletin Card (with date grouped collapsible notice group rows)
            item {
                val approvedPosts = remember(bulletin) {
                    bulletin.filter { it.status == "approved" }
                }
                NoticeBulletinBoard(approvedPosts)
            }
            
            // 3. Post a Notice Card
            item {
                NoticeBoardCard {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Post a Notice",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = ColorInk,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        Text(
                            text = "Goes to the admin for approval before it appears on the board.",
                            fontSize = 12.sp,
                            color = ColorInkSoft,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                        
                        OutlinedTextField(
                            value = noticeInput,
                            onValueChange = { noticeInput = it },
                            placeholder = { Text("Write your notice...", color = ColorMuted) },
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ColorAccent,
                                unfocusedBorderColor = Color(0xFFD8CAA8),
                                focusedTextColor = ColorInk,
                                unfocusedTextColor = ColorInk,
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp)
                                .testTag("notice_text_field")
                        )
                        
                        Spacer(modifier = Modifier.height(10.dp))
                        
                        Button(
                            onClick = {
                                if (noticeInput.trim().isBlank()) {
                                    noticeMsg = "Write something first."
                                    return@Button
                                }
                                viewModel.submitBulletinPost(noticeInput.trim(), autoApprove = false)
                                noticeInput = ""
                                noticeMsg = "Sent for admin approval!"
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ColorAccent),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("submit_notice_button")
                        ) {
                            Text(
                                text = "Submit for approval",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2A1704)
                            )
                        }
                        
                        if (noticeMsg.isNotEmpty()) {
                            Text(
                                text = noticeMsg,
                                fontSize = 12.sp,
                                color = ColorInkSoft,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }
            }
            
            // 4. Meal Pick Ups Card
            item {
                val sortedStudents = remember(students) {
                    students.sortedBy { it.name.lowercase() }
                }
                
                NoticeBoardCard {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Meal Pick Ups",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = ColorInk,
                            modifier = Modifier.padding(bottom = 14.dp)
                        )
                        
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            sortedStudents.forEach { s ->
                                val isMe = s.id == me.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            color = if (isMe) ColorAccent.copy(alpha = 0.09f) else Color.Transparent,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = if (isMe) 8.dp else 4.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = s.name + if (s.isAdmin) " 👑" else "",
                                        fontWeight = if (isMe) FontWeight.Bold else FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = ColorInk
                                    )
                                    
                                    if (isMe) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Button(
                                                onClick = { viewModel.setStudentPickup(true) },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (s.pickedUp) ColorGreen else Color.White
                                                ),
                                                border = BorderStroke(1.dp, if (s.pickedUp) ColorGreen else Color(0xFFD8CAA8)),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                shape = RoundedCornerShape(20.dp),
                                                modifier = Modifier
                                                    .height(34.dp)
                                                    .testTag("pickup_yes_btn")
                                            ) {
                                                Text(
                                                    text = "Picked",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    color = if (s.pickedUp) Color.White else ColorInkSoft
                                                )
                                            }
                                            
                                            Button(
                                                onClick = { viewModel.setStudentPickup(false) },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (!s.pickedUp) ColorRed else Color.White
                                                ),
                                                border = BorderStroke(1.dp, if (!s.pickedUp) ColorRed else Color(0xFFD8CAA8)),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                shape = RoundedCornerShape(20.dp),
                                                modifier = Modifier
                                                    .height(34.dp)
                                                    .testTag("pickup_no_btn")
                                            ) {
                                                Text(
                                                    text = "Not Picked",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    color = if (!s.pickedUp) Color.White else ColorInkSoft
                                                )
                                            }
                                        }
                                    } else {
                                        BadgePickupState(s.pickedUp)
                                    }
                                }
                                DashedDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── ADMINISTRATOR SCREEN ──
@Composable
fun AdminScreen(viewModel: DiningHallViewModel, me: Student) {
    val mealStatus by viewModel.mealStatus.collectAsState()
    val bulletin by viewModel.bulletin.collectAsState()
    val students by viewModel.students.collectAsState()
    
    var adminTab by remember { mutableStateOf("status") } // "status", "requests", "students", "bulletin"
    
    val pendingCount = remember(bulletin) {
        bulletin.count { it.status == "pending" }
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Admin topbar
        TopHeaderBar(
            title = "🍽️ Dining Hall Board",
            subtitle = "Signed in as ${me.name}",
            isAdmin = true,
            onSwitchClicked = { viewModel.clearStudentSelection() }
        )
        
        // Navigation Tabs (Horizontal scrollable)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AdminTabButton("status", "Status", adminTab) { adminTab = it }
            AdminTabButton("requests", "Requests" + if (pendingCount > 0) " ($pendingCount)" else "", adminTab) { adminTab = it }
            AdminTabButton("students", "Students", adminTab) { adminTab = it }
            AdminTabButton("bulletin", "Bulletin", adminTab) { adminTab = it }
        }
        
        // Tab Contents
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            when (adminTab) {
                "status" -> AdminStatusTab(viewModel, mealStatus)
                "requests" -> AdminRequestsTab(viewModel, bulletin)
                "students" -> AdminStudentsTab(viewModel, students, me.id)
                "bulletin" -> AdminBulletinTab(viewModel, bulletin)
            }
        }
    }
}

@Composable
fun AdminTabButton(id: String, text: String, activeId: String, onSelect: (String) -> Unit) {
    val isActive = id == activeId
    Button(
        onClick = { onSelect(id) },
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isActive) ColorAccent else Color.Transparent,
            contentColor = if (isActive) Color(0xFF2A1704) else ColorMuted
        ),
        border = BorderStroke(1.dp, if (isActive) ColorAccent else ColorBg2),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(horizontal = 15.dp, vertical = 8.dp),
        modifier = Modifier
            .height(36.dp)
            .testTag("admin_tab_$id")
    ) {
        Text(
            text = text,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
    }
}

// ── ADMIN STATUS TAB ──
@Composable
fun AdminStatusTab(viewModel: DiningHallViewModel, mealStatus: MealStatus) {
    var statusText by remember(mealStatus.text) { mutableStateOf(mealStatus.text) }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        NoticeBoardCard {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Set Meal Status",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = ColorInk,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Text(
                    text = "Current: \"${mealStatus.text}\"",
                    fontSize = 12.sp,
                    color = ColorInkSoft,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                
                DashedDivider()
                Spacer(modifier = Modifier.height(10.dp))
                
                OutlinedTextField(
                    value = statusText,
                    onValueChange = { statusText = it },
                    placeholder = { Text("e.g. Food is ready!", color = ColorMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ColorAccent,
                        unfocusedBorderColor = Color(0xFFD8CAA8),
                        focusedTextColor = ColorInk,
                        unfocusedTextColor = ColorInk,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_status_input")
                )
                
                Spacer(modifier = Modifier.height(10.dp))
                
                Button(
                    onClick = { viewModel.updateMealStatus(statusText.trim()) },
                    colors = ButtonDefaults.buttonColors(containerColor = ColorAccent),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_update_status_btn")
                ) {
                    Text(
                        text = "Update Status",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2A1704)
                    )
                }
                
                Spacer(modifier = Modifier.height(14.dp))
                
                // Quick Presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val presets = listOf("Food is ready!", "Not ready yet", "Almost ready...")
                    presets.forEach { preset ->
                        Button(
                            onClick = {
                                statusText = preset
                                viewModel.updateMealStatus(preset)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = ColorInk
                            ),
                            border = BorderStroke(1.dp, Color(0xFFD8CAA8)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .testTag("preset_${preset.replace(" ", "_")}")
                        ) {
                            Text(
                                text = preset,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        
        // Reminder Settings card
        NoticeBoardCard {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "🔔 Notifications & Alarms",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = ColorInk,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Text(
                    text = "Lunch (12:30) and dinner (7:30) reminders only fire for you, the admin, in Asia/Dhaka timezone while this app is open.",
                    fontSize = 12.sp,
                    color = ColorInkSoft
                )
            }
        }
    }
}

// ── ADMIN REQUESTS TAB ──
@Composable
fun AdminRequestsTab(viewModel: DiningHallViewModel, posts: List<BulletinPost>) {
    val pending = remember(posts) {
        posts.filter { it.status == "pending" }.sortedBy { it.timestamp }
    }
    
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        NoticeBoardCard {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Pending Notice Requests",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = ColorInk,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                
                if (pending.isEmpty()) {
                    Text(
                        text = "No pending requests.",
                        fontSize = 13.sp,
                        fontStyle = FontStyle.Italic,
                        color = ColorInkSoft,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                    ) {
                        items(pending) { p ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(ColorPaper2, shape = RoundedCornerShape(6.dp))
                                    .drawBehind {
                                        // Colored left border
                                        drawLine(
                                            color = ColorAccent,
                                            start = Offset(0f, 0f),
                                            end = Offset(0f, size.height),
                                            strokeWidth = 6.dp.toPx()
                                        )
                                    }
                                    .padding(start = 14.dp, top = 11.dp, bottom = 11.dp, end = 11.dp)
                            ) {
                                Text(
                                    text = p.author,
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = ColorInk
                                )
                                Text(
                                    text = p.text,
                                    fontSize = 14.sp,
                                    color = ColorInk,
                                    modifier = Modifier.padding(vertical = 5.dp)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { viewModel.approveNotice(p.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = ColorAccent),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .height(34.dp)
                                            .testTag("approve_${p.id}")
                                    ) {
                                        Text(
                                            text = "Approve",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = Color(0xFF2A1704)
                                        )
                                    }
                                    
                                    Button(
                                        onClick = { viewModel.rejectNotice(p.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = ColorRed),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .height(34.dp)
                                            .testTag("reject_${p.id}")
                                    ) {
                                        Text(
                                            text = "Reject",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── ADMIN STUDENTS TAB ──
@Composable
fun AdminStudentsTab(viewModel: DiningHallViewModel, students: List<Student>, myStudentId: String) {
    var newStudentName by remember { mutableStateOf("") }
    
    val sortedStudents = remember(students) {
        students.sortedBy { it.name.lowercase() }
    }
    
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // Add Student form card
        item {
            NoticeBoardCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Add Student",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = ColorInk,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                    
                    OutlinedTextField(
                        value = newStudentName,
                        onValueChange = { newStudentName = it },
                        placeholder = { Text("Student name", color = ColorMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ColorAccent,
                            unfocusedBorderColor = Color(0xFFD8CAA8),
                            focusedTextColor = ColorInk,
                            unfocusedTextColor = ColorInk,
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_add_student_input")
                    )
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    Button(
                        onClick = {
                            if (newStudentName.trim().isNotBlank()) {
                                viewModel.addStudent(newStudentName.trim())
                                newStudentName = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ColorAccent),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_add_student_btn")
                    ) {
                        Text(
                            text = "Add Student",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2A1704)
                        )
                    }
                }
            }
        }
        
        // Students List card
        item {
            NoticeBoardCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "All Students",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = ColorInk,
                        modifier = Modifier.padding(bottom = 14.dp)
                    )
                    
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        sortedStudents.forEach { s ->
                            val isMe = s.id == myStudentId
                            Column(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = s.name + if (s.isAdmin) " 👑" else "",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = ColorInk
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        BadgePickupState(s.pickedUp)
                                    }
                                    
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (!s.isAdmin) {
                                            Button(
                                                onClick = { viewModel.promoteToAdmin(s.id) },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = Color.White,
                                                    contentColor = ColorInkSoft
                                                ),
                                                border = BorderStroke(1.dp, Color(0xFFD8CAA8)),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier
                                                    .height(30.dp)
                                                    .testTag("promote_${s.id}")
                                            ) {
                                                Text(
                                                    text = "Make Admin",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                        
                                        if (!isMe) {
                                            Button(
                                                onClick = { viewModel.removeStudent(s.id) },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = ColorRed,
                                                    contentColor = Color.White
                                                ),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier
                                                    .height(30.dp)
                                                    .testTag("remove_${s.id}")
                                            ) {
                                                Text(
                                                    text = "Remove",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                DashedDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── ADMIN BULLETIN TAB ──
@Composable
fun AdminBulletinTab(viewModel: DiningHallViewModel, posts: List<BulletinPost>) {
    var adminNoticeText by remember { mutableStateOf("") }
    var adminMsg by remember { mutableStateOf("") }
    
    val approved = remember(posts) {
        posts.filter { it.status == "approved" }.sortedByDescending { it.timestamp }
    }
    
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // Direct post notice card
        item {
            NoticeBoardCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Post a Notice",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = ColorInk,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                    
                    OutlinedTextField(
                        value = adminNoticeText,
                        onValueChange = { adminNoticeText = it },
                        placeholder = { Text("Write an announcement...", color = ColorMuted) },
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ColorAccent,
                            unfocusedBorderColor = Color(0xFFD8CAA8),
                            focusedTextColor = ColorInk,
                            unfocusedTextColor = ColorInk,
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .testTag("admin_bulletin_input")
                    )
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    Button(
                        onClick = {
                            if (adminNoticeText.trim().isBlank()) {
                                adminMsg = "Write something first."
                                return@Button
                            }
                            viewModel.submitBulletinPost(adminNoticeText.trim(), autoApprove = true)
                            adminNoticeText = ""
                            adminMsg = "Posted!"
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ColorAccent),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_post_bulletin_btn")
                    ) {
                        Text(
                            text = "Post Notice",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2A1704)
                        )
                    }
                    
                    if (adminMsg.isNotEmpty()) {
                        Text(
                            text = adminMsg,
                            fontSize = 12.sp,
                            color = ColorInkSoft,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }
        }
        
        // Approved Notices list
        item {
            val groups = remember(approved) { groupByDate(approved) }
            
            NoticeBoardCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Approved Notices",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = ColorInk,
                        modifier = Modifier.padding(bottom = 14.dp)
                    )
                    
                    if (groups.isEmpty()) {
                        Text(
                            text = "Nothing posted yet.",
                            fontSize = 13.sp,
                            fontStyle = FontStyle.Italic,
                            color = ColorInkSoft,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        // Keeps track of which dates are currently expanded in accordion
                        var expandedDates by remember { mutableStateOf(setOf<String>()) }
                        
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            groups.forEach { group ->
                                val isOpen = expandedDates.contains(group.label)
                                Column(
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                expandedDates = if (isOpen) {
                                                    expandedDates - group.label
                                                } else {
                                                    expandedDates + group.label
                                                }
                                            }
                                            .padding(vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = group.label,
                                            fontFamily = FontFamily.Serif,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = ColorInk
                                        )
                                        Icon(
                                            imageVector = if (isOpen) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = ColorInkSoft
                                        )
                                    }
                                    
                                    AnimatedVisibility(
                                        visible = isOpen,
                                        enter = expandVertically() + fadeIn(),
                                        exit = shrinkVertically() + fadeOut()
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.padding(bottom = 10.dp)
                                        ) {
                                            group.posts.forEach { post ->
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .background(ColorPaper2, shape = RoundedCornerShape(6.dp))
                                                        .drawBehind {
                                                            drawLine(
                                                                color = ColorAccent,
                                                                start = Offset(0f, 0f),
                                                                end = Offset(0f, size.height),
                                                                strokeWidth = 3.dp.toPx()
                                                            )
                                                        }
                                                        .padding(11.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.Top
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = post.author,
                                                                fontFamily = FontFamily.Serif,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 13.sp,
                                                                color = ColorInk
                                                            )
                                                            Text(
                                                                text = post.text,
                                                                fontSize = 14.sp,
                                                                color = ColorInk,
                                                                modifier = Modifier.padding(vertical = 4.dp)
                                                            )
                                                            Text(
                                                                text = timeAgo(post.timestamp),
                                                                fontSize = 11.sp,
                                                                color = ColorInkSoft
                                                            )
                                                        }
                                                        
                                                        IconButton(
                                                            onClick = { viewModel.rejectNotice(post.id) },
                                                            modifier = Modifier.size(24.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Delete,
                                                                contentDescription = "Delete post",
                                                                tint = ColorRed,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    DashedDivider()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── SHARED TOP HEADER BAR ──
@Composable
fun TopHeaderBar(
    title: String,
    subtitle: String,
    isAdmin: Boolean = false,
    onSwitchClicked: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .drawBehind {
                // Dashed border at the bottom
                val dashLength = 12f
                val gapLength = 12f
                var startX = 0f
                while (startX < size.width) {
                    drawLine(
                        color = ColorChalkboardBorder,
                        start = Offset(startX, size.height),
                        end = Offset(startX + dashLength, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                    startX += dashLength + gapLength
                }
            }
            .padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = ColorText
                )
                if (isAdmin) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .background(ColorAccent, shape = CircleShape)
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "ADMIN",
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = Color(0xFF241505)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = ColorMuted
            )
        }
        
        Button(
            onClick = onSwitchClicked,
            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.06f)),
            border = BorderStroke(1.dp, ColorChalkboardBorder),
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp),
            modifier = Modifier
                .height(34.dp)
                .testTag("switch_identity_button")
        ) {
            Text(
                text = "Switch",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = ColorText
            )
        }
    }
}

// ── SIGNATURE CHALKBOARD MEAL STATUS CARD ──
@Composable
fun ChalkboardStatusCard(mealStatus: MealStatus) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("meal_status_card"),
        colors = CardDefaults.cardColors(containerColor = ColorChalkboard),
        border = BorderStroke(1.dp, ColorChalkboardBorder),
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    // Small green circular peg top-left
                    drawCircle(
                        color = ColorGreen,
                        radius = 7.dp.toPx(),
                        center = Offset(22.dp.toPx(), -3.dp.toPx())
                    )
                }
                .padding(18.dp)
        ) {
            Column {
                Text(
                    text = "Meal Status",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = ColorChalkboardMuted
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = mealStatus.text,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 25.sp,
                    color = ColorChalkboardText
                )
                if (mealStatus.updatedAt != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Updated ${timeAgo(mealStatus.updatedAt)}",
                        fontSize = 12.sp,
                        color = ColorChalkboardMuted
                    )
                }
            }
        }
    }
}

// ── NOTICE BULLETIN BOARD (COLLAPSIBLE DATE GROUPS) ──
@Composable
fun NoticeBulletinBoard(approvedPosts: List<BulletinPost>) {
    val groups = remember(approvedPosts) { groupByDate(approvedPosts) }
    var expandedDates by remember { mutableStateOf(setOf<String>()) }
    
    NoticeBoardCard {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Notice Bulletin",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = ColorInk,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            
            if (groups.isEmpty()) {
                Text(
                    text = "No notices yet.",
                    fontSize = 13.sp,
                    fontStyle = FontStyle.Italic,
                    color = ColorInkSoft,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    groups.forEach { group ->
                        val isOpen = expandedDates.contains(group.label)
                        Column(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        expandedDates = if (isOpen) {
                                            expandedDates - group.label
                                        } else {
                                            expandedDates + group.label
                                        }
                                    }
                                    .padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = group.label,
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = ColorInk
                                )
                                Icon(
                                    imageVector = if (isOpen) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = ColorInkSoft
                                )
                            }
                            
                            AnimatedVisibility(
                                visible = isOpen,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(bottom = 12.dp)
                                ) {
                                    group.posts.forEach { post ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(ColorPaper2, shape = RoundedCornerShape(6.dp))
                                                .drawBehind {
                                                    // Left accent line
                                                    drawLine(
                                                        color = ColorAccent,
                                                        start = Offset(0f, 0f),
                                                        end = Offset(0f, size.height),
                                                        strokeWidth = 3.dp.toPx()
                                                    )
                                                }
                                                .padding(horizontal = 13.dp, vertical = 11.dp)
                                        ) {
                                            Text(
                                                text = post.author,
                                                fontFamily = FontFamily.Serif,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = ColorInk
                                            )
                                            Text(
                                                text = post.text,
                                                fontSize = 14.sp,
                                                color = ColorInk,
                                                modifier = Modifier.padding(vertical = 4.dp)
                                            )
                                            Text(
                                                text = timeAgo(post.timestamp),
                                                fontSize = 11.sp,
                                                color = ColorInkSoft
                                            )
                                        }
                                    }
                                }
                            }
                            DashedDivider()
                        }
                    }
                }
            }
        }
    }
}

// ── CUSTOM REUSABLE NOTICE BOARD CARD (PAPER TEXTURE LOOK) ──
@Composable
fun NoticeBoardCard(content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ColorPaper),
        shape = RoundedCornerShape(6.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                // Replicate the orange top-left paper pin
                drawCircle(
                    color = ColorAccent,
                    radius = 7.dp.toPx(),
                    center = Offset(22.dp.toPx(), -3.dp.toPx())
                )
            }
    ) {
        content()
    }
}

// ── ACCENT STATE BADGE ──
@Composable
fun BadgePickupState(pickedUp: Boolean) {
    val bgColor = if (pickedUp) ColorGreen.copy(alpha = 0.16f) else ColorRed.copy(alpha = 0.13f)
    val txtColor = if (pickedUp) Color(0xFF4B6944) else Color(0xFFA3392F)
    val text = if (pickedUp) "Picked up" else "Not picked"
    
    Box(
        modifier = Modifier
            .background(bgColor, shape = CircleShape)
            .padding(horizontal = 11.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = txtColor
        )
    }
}

// ── DASHED DIVIDER ROW ──
@Composable
fun DashedDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .drawBehind {
                val dashLength = 8f
                val gapLength = 8f
                var startX = 0f
                while (startX < size.width) {
                    drawLine(
                        color = Color(0xFFD8CAA8),
                        start = Offset(startX, 0f),
                        end = Offset(startX + dashLength, 0f),
                        strokeWidth = 1.dp.toPx()
                    )
                    startX += dashLength + gapLength
                }
            }
    )
}
