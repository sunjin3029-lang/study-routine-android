package com.studyroutine.app.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.studyroutine.app.data.BlankNoteImageStore
import com.studyroutine.app.data.BlankNotePhoto
import com.studyroutine.app.data.CourseProgress
import com.studyroutine.app.data.SubjectTag
import com.studyroutine.app.ui.StudyViewModel
import com.studyroutine.app.ui.components.PillBadge
import com.studyroutine.app.ui.components.SectionCard
import com.studyroutine.app.ui.theme.StudyPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val STAGE_TAGS = listOf("① 1차 백지", "② 구멍 체크", "③ 재작성")

private fun stageBadgeColors(tag: String): Pair<Color, Color> = when {
    tag.contains("구멍") -> StudyPalette.KoreanAmberBg to StudyPalette.KoreanAmber
    tag.contains("재작성") -> StudyPalette.SuccessGreenBg to StudyPalette.SuccessGreen
    else -> StudyPalette.MathBlueBg to StudyPalette.MathBlue
}

@Composable
fun BlankNotesSection(
    viewModel: StudyViewModel,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.state.collectAsState()

    val mathCourses = remember(state.courses) {
        state.courses.filter { it.subject == SubjectTag.MATH }
    }
    var selectedCourseFilterId by rememberSaveable { mutableStateOf<String?>(null) }
    var showUploadDialog by rememberSaveable { mutableStateOf(false) }
    var uploadModeIsCamera by rememberSaveable { mutableStateOf(true) }

    // Persist pending metadata across external camera/gallery Activity recreation
    var pendingCourseId by rememberSaveable { mutableStateOf("") }
    var pendingCourseTitle by rememberSaveable { mutableStateOf("") }
    var pendingLectureNumber by rememberSaveable { mutableIntStateOf(1) }
    var pendingStageTag by rememberSaveable { mutableStateOf(STAGE_TAGS.first()) }
    var pendingMemo by rememberSaveable { mutableStateOf("") }
    var pendingCameraFilePath by rememberSaveable { mutableStateOf<String?>(null) }
    var launchGalleryAfterPermission by rememberSaveable { mutableStateOf(false) }

    var hasPhotoPerm by remember { mutableStateOf(BlankNoteImageStore.hasPhotoReadPermission(context)) }
    var viewingPhoto by remember { mutableStateOf<BlankNotePhoto?>(null) }
    var editingPhoto by remember { mutableStateOf<BlankNotePhoto?>(null) }
    var isProcessing by remember { mutableStateOf(false) }

    fun importPickedUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        isProcessing = true
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                viewModel.addBlankNotePhotosFromUris(
                    courseId = pendingCourseId.ifBlank { mathCourses.firstOrNull()?.id ?: "course_algebra" },
                    courseTitle = pendingCourseTitle.ifBlank { mathCourses.firstOrNull()?.title ?: "수학" },
                    lectureNumber = pendingLectureNumber,
                    stageTag = pendingStageTag,
                    memo = pendingMemo,
                    uris = uris,
                    resolverContext = context
                )
            }
            isProcessing = false
            res.onSuccess { count ->
                onShowMessage("${pendingCourseTitle.ifBlank { "수학" }} ${pendingLectureNumber}강 백지 노트 ${count}장 저장됨")
            }.onFailure {
                onShowMessage("사진 저장 실패: ${it.message}")
            }
        }
    }

    val legacyGalleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris -> importPickedUris(uris) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris -> importPickedUris(uris) }

    fun openGalleryPicker() {
        runCatching {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }.onFailure {
            legacyGalleryLauncher.launch("image/*")
        }
    }

    val photoPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        val granted = BlankNoteImageStore.hasPhotoReadPermission(context)
        hasPhotoPerm = granted
        if (launchGalleryAfterPermission) {
            launchGalleryAfterPermission = false
            // Proceed to official Photo Picker even on partial/selected access
            openGalleryPicker()
        } else if (granted) {
            onShowMessage("사진 접근 권한이 허용되었습니다.")
        } else {
            onShowMessage("사진 권한이 제한되어도 사진 선택기에서 직접 고를 수 있습니다.")
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { saved ->
        val tempFile = pendingCameraFilePath?.let { File(it) }
        if (saved && tempFile != null && tempFile.exists()) {
            isProcessing = true
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    viewModel.addBlankNotePhotoFromFile(
                        courseId = pendingCourseId.ifBlank { mathCourses.firstOrNull()?.id ?: "course_algebra" },
                        courseTitle = pendingCourseTitle.ifBlank { mathCourses.firstOrNull()?.title ?: "수학" },
                        lectureNumber = pendingLectureNumber,
                        stageTag = pendingStageTag,
                        memo = pendingMemo,
                        sourceFile = tempFile
                    )
                }
                tempFile.delete()
                pendingCameraFilePath = null
                isProcessing = false
                res.onSuccess {
                    onShowMessage("${pendingCourseTitle.ifBlank { "수학" }} ${pendingLectureNumber}강 백지 노트 촬영·저장됨")
                }.onFailure {
                    onShowMessage("사진 저장 실패: ${it.message}")
                }
            }
        } else {
            tempFile?.delete()
            pendingCameraFilePath = null
        }
    }

    val filteredPhotos = remember(state.blankNotePhotos, selectedCourseFilterId) {
        if (selectedCourseFilterId == null) {
            state.blankNotePhotos
        } else {
            state.blankNotePhotos.filter { it.courseId == selectedCourseFilterId }
        }
    }

    val groupedByLecture = remember(filteredPhotos) {
        filteredPhotos
            .groupBy { Triple(it.courseId, it.courseTitle, it.lectureNumber) }
            .entries
            .sortedWith(
                compareByDescending<Map.Entry<Triple<String, String, Int>, List<BlankNotePhoto>>> {
                    it.value.maxOfOrNull { p -> p.createdAtLabel } ?: ""
                }.thenByDescending { it.key.third }
            )
    }

    val storageSummary = remember(state.blankNotePhotos.size) {
        viewModel.blankNoteStorageSummary()
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Upload Actions Card (Single Primary CTA: Camera, Secondary: Gallery)
        SectionCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("강의별 백지 복습 노트", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${storageSummary.first}장 · ${storageSummary.second}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "자동 압축(1600px · JPEG 80%)으로 기기에 저장됩니다. 오프라인에서도 즉시 확대 열람 가능해요.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!hasPhotoPerm) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        launchGalleryAfterPermission = false
                        photoPermissionLauncher.launch(BlankNoteImageStore.requiredPhotoPermissions())
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "사진 접근 권한 허용하기",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = StudyPalette.KoreanAmber
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        uploadModeIsCamera = true
                        showUploadDialog = true
                    },
                    enabled = !isProcessing && mathCourses.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 46.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isProcessing) "저장 중..." else "카메라 찍기", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                }
                OutlinedButton(
                    onClick = {
                        uploadModeIsCamera = false
                        showUploadDialog = true
                    },
                    enabled = !isProcessing && mathCourses.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 46.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("갤러리 선택", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                }
            }
        }

        // Course Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = selectedCourseFilterId == null,
                onClick = { selectedCourseFilterId = null },
                label = { Text("전체 (${state.blankNotePhotos.size})") },
                modifier = Modifier.heightIn(min = 44.dp)
            )
            mathCourses.forEach { course ->
                val count = state.blankNotePhotos.count { it.courseId == course.id }
                FilterChip(
                    selected = selectedCourseFilterId == course.id,
                    onClick = { selectedCourseFilterId = course.id },
                    label = { Text("${course.title} ($count)") },
                    modifier = Modifier.heightIn(min = 44.dp)
                )
            }
        }

        // Gallery Grouped by Lecture
        if (groupedByLecture.isEmpty()) {
            SectionCard {
                Text(
                    text = "아직 등록된 백지 노트 사진이 없습니다.\n위 버튼으로 방금 쓴 백지 복습 노트를 찍거나 갤러리에서 올려보세요!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            groupedByLecture.forEach { (key, photos) ->
                val (_, courseTitle, lectureNum) = key
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PillBadge(
                                text = "%02d강".format(lectureNum),
                                backgroundColor = StudyPalette.Navy,
                                contentColor = Color.White
                            )
                            Text(
                                text = courseTitle,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${photos.size}장",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        photos.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { photo ->
                                    BlankNoteGridTile(
                                        photo = photo,
                                        onClick = { viewingPhoto = photo },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showUploadDialog && mathCourses.isNotEmpty()) {
        val defaultCourse = mathCourses.firstOrNull { it.id == selectedCourseFilterId } ?: mathCourses.first()
        BlankNoteUploadMetaDialog(
            courses = mathCourses,
            initialCourse = defaultCourse,
            isCamera = uploadModeIsCamera,
            onDismiss = { showUploadDialog = false },
            onConfirm = { course, lectureNum, stageTag, memo ->
                pendingCourseId = course.id
                pendingCourseTitle = course.title
                pendingLectureNumber = lectureNum
                pendingStageTag = stageTag
                pendingMemo = memo
                showUploadDialog = false
                if (uploadModeIsCamera) {
                    runCatching {
                        val (uri, tempFile) = BlankNoteImageStore.createCameraCaptureUri(context)
                        pendingCameraFilePath = tempFile.absolutePath
                        cameraLauncher.launch(uri)
                    }.onFailure {
                        pendingCameraFilePath = null
                        onShowMessage("카메라 실행 실패: ${it.message}")
                    }
                } else {
                    if (BlankNoteImageStore.hasPhotoReadPermission(context)) {
                        hasPhotoPerm = true
                        openGalleryPicker()
                    } else {
                        launchGalleryAfterPermission = true
                        photoPermissionLauncher.launch(BlankNoteImageStore.requiredPhotoPermissions())
                    }
                }
            }
        )
    }

    viewingPhoto?.let { photo ->
        FullscreenBlankNoteViewerDialog(
            photo = photo,
            onDismiss = { viewingPhoto = null },
            onEditMeta = {
                viewingPhoto = null
                editingPhoto = photo
            },
            onDelete = {
                viewModel.deleteBlankNotePhoto(photo.id)
                viewingPhoto = null
                onShowMessage("백지 노트 사진이 삭제되었습니다.")
            }
        )
    }

    editingPhoto?.let { photo ->
        EditBlankNoteMetaDialog(
            photo = photo,
            onDismiss = { editingPhoto = null },
            onSave = { lectureNum, stageTag, memo ->
                viewModel.updateBlankNotePhotoMeta(photo.id, lectureNum, stageTag, memo)
                editingPhoto = null
                onShowMessage("노트 정보를 수정했습니다.")
            }
        )
    }
}

@Composable
private fun BlankNoteGridTile(
    photo: BlankNotePhoto,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (tagBg, tagFg) = stageBadgeColors(photo.stageTag)
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column {
            BlankNoteThumbnail(
                fileName = photo.fileName,
                maxDim = 500,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            )
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                PillBadge(text = photo.stageTag, backgroundColor = tagBg, contentColor = tagFg)
                if (photo.memo.isNotBlank()) {
                    Text(
                        text = photo.memo,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = photo.createdDateIso,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun BlankNoteThumbnail(
    fileName: String,
    maxDim: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = fileName, key2 = maxDim) {
        value = withContext(Dispatchers.IO) {
            BlankNoteImageStore.decodeScaledBitmap(context, fileName, maxDim)
        }
    }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = "백지 복습 노트",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = "노트",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun FullscreenBlankNoteViewerDialog(
    photo: BlankNotePhoto,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onEditMeta: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val loadResult by produceState<Pair<Boolean, Bitmap?>>(
        initialValue = false to null,
        key1 = photo.fileName
    ) {
        val decoded = withContext(Dispatchers.IO) {
            BlankNoteImageStore.decodeScaledBitmap(context, photo.fileName, 1600)
        }
        value = true to decoded
    }
    val loadDone = loadResult.first
    val bitmap = loadResult.second

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF05070B))
        ) {
            // Zoomable & pannable image canvas
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1.2f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2.5f
                                }
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 5f)
                            scale = newScale
                            offset = if (newScale > 1.02f) {
                                offset + pan
                            } else {
                                Offset.Zero
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                val loaded = bitmap
                when {
                    loaded != null -> {
                        Image(
                            bitmap = loaded.asImageBitmap(),
                            contentDescription = "${photo.courseTitle} ${photo.lectureNumber}강 백지 노트",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offset.x,
                                    translationY = offset.y
                                )
                        )
                    }
                    loadDone -> {
                        Text(
                            text = "이미지 파일을 찾을 수 없습니다.\nZIP 백업 복원이 필요하거나 삭제된 파일일 수 있어요.",
                            color = Color(0xFFFCA5A5),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                    else -> {
                        Text("이미지를 불러오는 중...", color = Color(0xFFCBD5E1))
                    }
                }
            }

            // Top overlay bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.6f))
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
                    .align(Alignment.TopCenter),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "닫기", tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${photo.courseTitle} · ${photo.lectureNumber}강",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${photo.stageTag} · ${photo.createdAtLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }
                Row {
                    if (onEditMeta != null) {
                        IconButton(onClick = onEditMeta, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Rounded.Edit, contentDescription = "정보 수정", tint = Color.White)
                        }
                    }
                    if (onDelete != null) {
                        IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "삭제", tint = Color(0xFFFCA5A5))
                        }
                    }
                }
            }

            // Bottom overlay bar (memo & zoom reset)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.6f))
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .align(Alignment.BottomCenter),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (photo.memo.isNotBlank()) {
                    Text(
                        text = photo.memo,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "두 손가락 확대/이동 · 두 번 탭으로 확대 전환",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFCBD5E1)
                    )
                    if (scale > 1.05f) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    scale = 1f
                                    offset = Offset.Zero
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("원래 크기", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("사진 삭제") },
            text = { Text("${photo.courseTitle} ${photo.lectureNumber}강 백지 노트 사진을 삭제할까요?") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StudyPalette.DangerRed),
                    modifier = Modifier.heightIn(min = 44.dp)
                ) { Text("삭제") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }, modifier = Modifier.heightIn(min = 44.dp)) { Text("취소") }
            }
        )
    }
}

@Composable
private fun BlankNoteUploadMetaDialog(
    courses: List<CourseProgress>,
    initialCourse: CourseProgress,
    isCamera: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (CourseProgress, Int, String, String) -> Unit
) {
    var selectedCourse by remember { mutableStateOf(initialCourse) }
    var lectureText by remember { mutableStateOf(maxOf(1, initialCourse.completedUnits).toString()) }
    var stageTag by remember { mutableStateOf(STAGE_TAGS.first()) }
    var memo by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isCamera) "백지 노트 촬영 정보" else "백지 노트 업로드 정보") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("과목 선택", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    courses.forEach { course ->
                        FilterChip(
                            selected = selectedCourse.id == course.id,
                            onClick = {
                                selectedCourse = course
                                lectureText = maxOf(1, course.completedUnits).toString()
                            },
                            label = { Text(course.title) }
                        )
                    }
                }
                Text("강의 번호", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val cur = lectureText.toIntOrNull() ?: 1
                            lectureText = (cur - 1).coerceAtLeast(1).toString()
                        },
                        modifier = Modifier.size(44.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "이전 강")
                    }
                    OutlinedTextField(
                        value = lectureText,
                        onValueChange = { v -> lectureText = v.filter { it.isDigit() } },
                        singleLine = true,
                        label = { Text("강") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            val cur = lectureText.toIntOrNull() ?: 0
                            lectureText = (cur + 1).toString()
                        },
                        modifier = Modifier.size(44.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "다음 강")
                    }
                }
                Text("복습 단계 태그", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    STAGE_TAGS.forEach { tag ->
                        FilterChip(
                            selected = stageTag == tag,
                            onClick = { stageTag = tag },
                            label = { Text(tag) }
                        )
                    }
                }
                OutlinedTextField(
                    value = memo,
                    onValueChange = { memo = it },
                    label = { Text("한 줄 메모 (선택, 예: 로그 밑 조건 실수)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val lec = (lectureText.toIntOrNull() ?: 1).coerceAtLeast(1)
                    onConfirm(selectedCourse, lec, stageTag, memo)
                },
                modifier = Modifier.heightIn(min = 44.dp)
            ) {
                Text(if (isCamera) "카메라 열기" else "사진 고르기")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 44.dp)) { Text("취소") }
        }
    )
}

@Composable
private fun EditBlankNoteMetaDialog(
    photo: BlankNotePhoto,
    onDismiss: () -> Unit,
    onSave: (Int, String, String) -> Unit
) {
    var lectureText by remember { mutableStateOf(photo.lectureNumber.toString()) }
    var stageTag by remember { mutableStateOf(photo.stageTag) }
    var memo by remember { mutableStateOf(photo.memo) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${photo.courseTitle} 노트 정보 수정") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = lectureText,
                    onValueChange = { v -> lectureText = v.filter { it.isDigit() } },
                    label = { Text("강의 번호") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    STAGE_TAGS.forEach { tag ->
                        FilterChip(
                            selected = stageTag == tag,
                            onClick = { stageTag = tag },
                            label = { Text(tag) }
                        )
                    }
                }
                OutlinedTextField(
                    value = memo,
                    onValueChange = { memo = it },
                    label = { Text("메모") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave((lectureText.toIntOrNull() ?: 1).coerceAtLeast(1), stageTag, memo) },
                modifier = Modifier.heightIn(min = 44.dp)
            ) { Text("저장") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 44.dp)) { Text("취소") }
        }
    )
}
