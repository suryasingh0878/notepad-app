package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import com.example.data.DiaryDatabase
import com.example.data.DiaryRepository
import com.example.ui.DiaryViewModel
import com.example.ui.DiaryViewModelFactory
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = DiaryDatabase.getDatabase(applicationContext)
        val repository = DiaryRepository(database.diaryPageDao())
        val viewModel = ViewModelProvider(
            this,
            DiaryViewModelFactory(repository)
        )[DiaryViewModel::class.java]

        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    PocketDiaryScreen(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun PocketDiaryScreen(
    viewModel: DiaryViewModel,
    modifier: Modifier = Modifier
) {
    val allPages by viewModel.allPages.collectAsState()
    val currentPageNumber by viewModel.currentPageNumber.collectAsState()
    val currentContent by viewModel.currentContent.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()

    val totalPages = viewModel.getTotalPages()
    val isDark = isSystemInDarkTheme()

    // Screen background colors (Desk style)
    val deskBg = if (isDark) Color(0xFF161514) else Color(0xFFEFECE4)
    val paperColor = if (isDark) Color(0xFF222325) else Color(0xFFFEFBF4)
    val paperTextColor = if (isDark) Color(0xFFEAEAEA) else Color(0xFF2C2A29)
    val paperHintColor = if (isDark) Color(0xFF5E6064) else Color(0xFFA5A29D)
    
    // Line colors in light and dark
    val lineRulingColor = if (isDark) Color(0xFF33353B) else Color(0xFFDFEAEB)
    val marginLineColor = if (isDark) Color(0xFF8B4744) else Color(0xFFEAA298)

    // Focus utility
    val focusRequester = remember { FocusRequester() }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(deskBg)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // App Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(bottom = 12.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "POCKET DIARY",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    letterSpacing = 2.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                )
                // Save Status Indicator
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start,
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    val statusColor = if (isSaving) Color(0xFFE5A93B) else Color(0xFF52B788)
                    val statusText = if (isSaving) "Writing..." else "Saved"
                    
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(statusColor, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = statusText,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                    )
                }
            }

            // Tear current page icon button (only active if > 1 page inside book)
            if (totalPages > 1) {
                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.testTag("tear_page_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Tear out page",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                    )
                }
            }
        }

        // The Lined paper notepad page
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(12.dp),
                    clip = false
                )
                .background(paperColor, RoundedCornerShape(12.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    focusRequester.requestFocus()
                }
        ) {
            val lineSpacingPx = with(LocalDensity.current) { 32.sp.toPx() }
            val redLineXPx = with(LocalDensity.current) { 46.dp.toPx() }
            val topPaddingPx = with(LocalDensity.current) { 24.dp.toPx() }
            val scrollState = rememberScrollState()

            // Custom paper lines rendering behind text
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .drawBehind {
                        // 1. Draw red margin line
                        drawLine(
                            color = marginLineColor,
                            start = Offset(redLineXPx, 0f),
                            end = Offset(redLineXPx, size.height),
                            strokeWidth = 1.2.dp.toPx()
                        )

                        // 2. Draw subtle blue line grid
                        var y = topPaddingPx + lineSpacingPx
                        while (y < size.height) {
                            drawLine(
                                color = lineRulingColor,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 0.8.dp.toPx()
                            )
                            y += lineSpacingPx
                        }
                    }
                    .padding(start = 58.dp, end = 20.dp, top = 24.dp, bottom = 24.dp)
            ) {
                // Hint text if currently blank
                if (currentContent.isEmpty()) {
                    Text(
                        text = "Page $currentPageNumber is empty.\nStart typing here...",
                        style = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 16.sp,
                            lineHeight = 32.sp,
                            color = paperHintColor
                        )
                    )
                }

                BasicTextField(
                    value = currentContent,
                    onValueChange = { viewModel.updateContent(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 400.dp)
                        .focusRequester(focusRequester)
                        .testTag("notes_textarea"),
                    textStyle = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 16.sp,
                        lineHeight = 32.sp,
                        color = paperTextColor
                    ),
                    cursorBrush = SolidColor(if (isDark) Color(0xFFD4AF37) else Color(0xFF1A1A1A))
                )
            }

            // Silver Spiral binder decorative loop binder at left top corner
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 8.dp)
                    .width(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                repeat(12) {
                    Box(
                        modifier = Modifier
                            .size(width = 12.dp, height = 4.dp)
                            .background(
                                brush = Brush.linearGradient(
                                    colors = listOf(Color(0xFF7F8C8D), Color(0xFFBDC3C7), Color(0xFF95A5A6))
                                ),
                                shape = RoundedCornerShape(2.dp)
                            )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Page flipping controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Elegant Back page button
            IconButton(
                onClick = { viewModel.goToPreviousPage() },
                enabled = currentPageNumber > 1,
                modifier = Modifier.testTag("prev_page_button")
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Previous page",
                    tint = if (currentPageNumber > 1) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.2f)
                )
            }

            // Elegant centered page counter
            Text(
                text = "Page $currentPageNumber of $totalPages",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                modifier = Modifier.weight(1f)
            )

            // Next page button
            IconButton(
                onClick = { viewModel.goToNextPage() },
                enabled = currentPageNumber < totalPages,
                modifier = Modifier.testTag("next_page_button")
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowForward,
                    contentDescription = "Next page",
                    tint = if (currentPageNumber < totalPages) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.2f)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // "+ Add" button inside controls row
            OutlinedButton(
                onClick = { viewModel.addNewPage() },
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                border = ButtonDefaults.outlinedButtonBorder(enabled = true),
                modifier = Modifier
                    .height(38.dp)
                    .testTag("new_page_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add page",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "NEW PAGE",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    // Custom dialog to confirm tearing out page
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { 
                Text(
                    text = "Tear out page $currentPageNumber?", 
                    fontFamily = FontFamily.Monospace,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                ) 
            },
            text = { 
                Text(
                    text = "This will permanently delete page $currentPageNumber and renumber all subsequent pages to maintain the sequence.",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp
                ) 
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteCurrentPage()
                        showDeleteConfirm = false
                    }
                ) {
                    Text(
                        text = "TEAR OUT", 
                        color = MaterialTheme.colorScheme.error, 
                        fontWeight = FontWeight.Bold, 
                        fontFamily = FontFamily.Monospace
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(
                        text = "CANCEL", 
                        fontFamily = FontFamily.Monospace
                    )
                }
            },
            shape = RoundedCornerShape(12.dp)
        )
    }
}

// Retain a compatibility Greeting function for Roborazzi/Screenshot tests
@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFEFECE4)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Welcome to Pocket Diary!\nLoading $name...",
            fontFamily = FontFamily.Monospace,
            fontSize = 16.sp,
            textAlign = TextAlign.Center
        )
    }
}
