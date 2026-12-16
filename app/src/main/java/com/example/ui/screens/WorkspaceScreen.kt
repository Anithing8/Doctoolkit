package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AspectRatioOption
import com.example.model.DocScanMode
import com.example.model.DocTool
import com.example.model.DpiOption
import com.example.model.GovtDocumentSpec
import com.example.model.IdMergeLayout
import com.example.model.ImageFormatOption
import com.example.model.PassportSheetLayout
import com.example.model.PdfPageSizeOption
import com.example.model.PdfRotationOption
import com.example.model.PdfToImageDpi
import com.example.model.ProcessingState
import com.example.model.RotationOption
import com.example.model.ToolId
import com.example.model.WatermarkColorOption
import com.example.model.WatermarkPlacement
import com.example.ui.WorkspaceFormState
import com.example.ui.components.BackdropSwatchPicker
import com.example.ui.components.ChoiceChipRow
import com.example.ui.components.CompressionLevelSelector
import com.example.ui.components.FieldLabel
import com.example.ui.components.FilePickerField
import com.example.ui.components.LabeledDropdown
import com.example.ui.components.LabeledSlider
import com.example.ui.components.LabeledTextInput
import com.example.ui.components.MultiFilePickerList
import com.example.ui.components.OutputResultCard
import com.example.ui.components.ToggleOptionRow
import com.example.ui.theme.LocalDocToolkitColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun WorkspaceScreen(
    tool: DocTool,
    formState: WorkspaceFormState,
    processingState: ProcessingState,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPickPrimaryImage: (android.net.Uri) -> Unit,
    onPickSecondaryImage: (android.net.Uri) -> Unit,
    onPickPrimaryPdf: (android.net.Uri) -> Unit,
    onAddMultiFiles: (List<android.net.Uri>) -> Unit,
    onMoveMultiFile: (Int, Int) -> Unit,
    onRemoveMultiFile: (Int) -> Unit,
    onUpdateForm: ((WorkspaceFormState) -> WorkspaceFormState) -> Unit,
    onUpdateResizeWidth: (String) -> Unit,
    onUpdateResizeHeight: (String) -> Unit,
    onRunTool: () -> Unit,
    onSaveOutput: (android.net.Uri) -> Unit,
    onCreateShareIntent: () -> Intent?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ext = LocalDocToolkitColors.current

    val pickSingleImage = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPickPrimaryImage(uri) }

    val pickSecondaryImage = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPickSecondaryImage(uri) }

    val pickMultipleImages = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 30)
    ) { uris -> if (uris.isNotEmpty()) onAddMultiFiles(uris) }

    val pickSinglePdf = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onPickPrimaryPdf(uri) }

    val pickMultiplePdfs = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> if (uris.isNotEmpty()) onAddMultiFiles(uris) }

    val activeOutput = (processingState as? ProcessingState.Success)?.output
    val saveDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(activeOutput?.mimeType ?: "*/*")
    ) { destUri ->
        if (destUri != null) onSaveOutput(destUri)
    }

    val isRunning = processingState is ProcessingState.Running

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .imePadding()
        ) {
            // Top bar: back, breadcrumb, bookmark
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 4.dp, end = 4.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("back_to_toolkit_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.back_to_toolkit),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = tool.category.shortLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("workspace_pin_button")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (isFavorite) "Remove bookmark" else "Bookmark tool",
                        tint = if (isFavorite) ext.accent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                // Editorial header
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = tool.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = tool.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = tool.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Spacer(modifier = Modifier.height(20.dp))

                // Form
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.borderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            ToolFormBody(
                                toolId = tool.id,
                                state = formState,
                                hasResult = activeOutput != null,
                                onLaunchImagePicker = {
                                    pickSingleImage.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onLaunchSecondaryImagePicker = {
                                    pickSecondaryImage.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onLaunchMultiImagePicker = {
                                    pickMultipleImages.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onLaunchPdfPicker = {
                                    pickSinglePdf.launch(arrayOf("application/pdf"))
                                },
                                onLaunchMultiPdfPicker = {
                                    pickMultiplePdfs.launch(arrayOf("application/pdf"))
                                },
                                onMoveMultiFile = onMoveMultiFile,
                                onRemoveMultiFile = onRemoveMultiFile,
                                onUpdateForm = onUpdateForm,
                                onUpdateResizeWidth = onUpdateResizeWidth,
                                onUpdateResizeHeight = onUpdateResizeHeight
                            )
                        }

                        AnimatedVisibility(visible = activeOutput != null) {
                            if (activeOutput != null) {
                                OutputResultCard(
                                    output = activeOutput,
                                    onSaveToDevice = { saveDocumentLauncher.launch(activeOutput.fileName) },
                                    onShare = {
                                        onCreateShareIntent()?.let { shareIntent ->
                                            context.startActivity(
                                                Intent.createChooser(shareIntent, "Share ${activeOutput.fileName}")
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }

            // Pinned action bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(thickness = 1.dp, color = ext.borderSubtle)
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AnimatedVisibility(visible = processingState is ProcessingState.Error) {
                            val errMsg = (processingState as? ProcessingState.Error)?.message.orEmpty()
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = errMsg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = onRunTool,
                            enabled = !isRunning,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                disabledContentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("process_action_button")
                        ) {
                            if (isRunning) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = (processingState as ProcessingState.Running).statusText,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            } else {
                                Text(
                                    text = actionLabelFor(tool.id),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ToolFormBody(
    toolId: ToolId,
    state: WorkspaceFormState,
    hasResult: Boolean,
    onLaunchImagePicker: () -> Unit,
    onLaunchSecondaryImagePicker: () -> Unit,
    onLaunchMultiImagePicker: () -> Unit,
    onLaunchPdfPicker: () -> Unit,
    onLaunchMultiPdfPicker: () -> Unit,
    onMoveMultiFile: (Int, Int) -> Unit,
    onRemoveMultiFile: (Int) -> Unit,
    onUpdateForm: ((WorkspaceFormState) -> WorkspaceFormState) -> Unit,
    onUpdateResizeWidth: (String) -> Unit,
    onUpdateResizeHeight: (String) -> Unit
) {
    val ext = LocalDocToolkitColors.current
    when (toolId) {
        ToolId.BG_REMOVE -> {
            FilePickerField(
                label = "Human Portrait Photo",
                pickedFile = state.primaryFile,
                buttonLabel = "Select Photo",
                testTag = "bg_remove_file_picker",
                onPick = onLaunchImagePicker
            )

            // Live portrait preview right before running cutout
            AnimatedVisibility(visible = state.primaryFile?.thumbnail != null && !hasResult) {
                state.primaryFile?.thumbnail?.let { thumb ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, ext.borderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 210.dp)
                    ) {
                        Image(
                            bitmap = thumb.asImageBitmap(),
                            contentDescription = "Selected portrait preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 140.dp, max = 200.dp)
                                .padding(8.dp)
                        )
                    }
                }
            }

            BackdropSwatchPicker(
                selected = state.bgBackdrop,
                onSelect = { opt -> onUpdateForm { it.copy(bgBackdrop = opt) } }
            )

            LabeledSlider(
                label = "Silhouette Precision",
                valueText = "${(state.bgSensitivity * 100).roundToInt()}%",
                value = state.bgSensitivity,
                valueRange = 0.30f..0.85f,
                onValueChange = { v -> onUpdateForm { it.copy(bgSensitivity = v) } },
                testTag = "bg_sensitivity_slider"
            )

            LabeledSlider(
                label = "Hair & Edge Feathering",
                valueText = "${(state.bgEdgeFeather * 100).roundToInt()}%",
                value = state.bgEdgeFeather,
                valueRange = 0.0f..1.0f,
                onValueChange = { v -> onUpdateForm { it.copy(bgEdgeFeather = v) } },
                testTag = "bg_feather_slider"
            )

            ToggleOptionRow(
                title = "Remove Edge Color Spill",
                subtitle = "Cleans background color fringe along hair and clothing edges",
                checked = state.bgDecontaminateEdges,
                onCheckedChange = { v -> onUpdateForm { it.copy(bgDecontaminateEdges = v) } },
                testTag = "bg_decontaminate_toggle"
            )
        }

        ToolId.UNIVERSAL_RESIZER -> {
            LabeledDropdown(
                label = "Document Requirement",
                options = GovtDocumentSpec.entries,
                selected = state.govtSpec,
                itemLabel = { it.label },
                onSelect = { spec -> onUpdateForm { it.copy(govtSpec = spec) } },
                testTag = "govt_spec_dropdown"
            )
            FilePickerField(
                label = "Source Image",
                pickedFile = state.primaryFile,
                buttonLabel = stringResource(R.string.select_image),
                testTag = "govt_file_picker",
                onPick = onLaunchImagePicker
            )
            ToggleOptionRow(
                title = "Enforce Portal File Size Cap",
                subtitle = "Automatically keep output under a maximum KB size",
                checked = state.govtEnforceMaxKb,
                onCheckedChange = { checked -> onUpdateForm { it.copy(govtEnforceMaxKb = checked) } },
                testTag = "govt_cap_toggle"
            )
            AnimatedVisibility(visible = state.govtEnforceMaxKb) {
                LabeledTextInput(
                    label = "Max Size (KB)",
                    value = state.govtMaxKbText,
                    onValueChange = { txt -> onUpdateForm { it.copy(govtMaxKbText = txt.filter(Char::isDigit).take(4)) } },
                    placeholder = "e.g. 50",
                    keyboardType = KeyboardType.Number,
                    testTag = "govt_max_kb_input"
                )
            }
        }

        ToolId.PASSPORT_PHOTO -> {
            FilePickerField(
                label = "Portrait Photo",
                pickedFile = state.primaryFile,
                buttonLabel = stringResource(R.string.select_image),
                testTag = "passport_file_picker",
                onPick = onLaunchImagePicker
            )
            ChoiceChipRow(
                label = "Output Layout",
                options = PassportSheetLayout.entries,
                selected = state.passportLayout,
                itemLabel = { it.label },
                onSelect = { layout -> onUpdateForm { it.copy(passportLayout = layout) } }
            )
            ToggleOptionRow(
                title = "Studio White Backdrop",
                subtitle = "Automatically isolate the person and replace the background with clean white",
                checked = state.passportWhiteBackdrop,
                onCheckedChange = { v -> onUpdateForm { it.copy(passportWhiteBackdrop = v) } },
                testTag = "passport_white_bg_toggle"
            )
        }

        ToolId.AADHAAR_MERGE -> {
            FilePickerField(
                label = "Front Side Image",
                pickedFile = state.primaryFile,
                buttonLabel = stringResource(R.string.select_image),
                testTag = "id_front_picker",
                onPick = onLaunchImagePicker
            )
            FilePickerField(
                label = "Back Side Image",
                pickedFile = state.secondaryFile,
                buttonLabel = stringResource(R.string.select_image),
                testTag = "id_back_picker",
                onPick = onLaunchSecondaryImagePicker
            )
            ChoiceChipRow(
                label = "Card Arrangement",
                options = IdMergeLayout.entries,
                selected = state.idMergeLayout,
                itemLabel = { it.label },
                onSelect = { layout -> onUpdateForm { it.copy(idMergeLayout = layout) } }
            )
        }

        ToolId.DOP_STAMP -> {
            FilePickerField(
                label = "Portrait Photo",
                pickedFile = state.primaryFile,
                buttonLabel = stringResource(R.string.select_image),
                testTag = "dop_file_picker",
                onPick = onLaunchImagePicker
            )
            LabeledTextInput(
                label = "Applicant Name",
                value = state.dopName,
                onValueChange = { txt -> onUpdateForm { it.copy(dopName = txt) } },
                placeholder = "e.g. AARAV SHARMA",
                testTag = "dop_name_input"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LabeledTextInput(
                    label = "Date of Photo",
                    value = state.dopDate,
                    onValueChange = { txt -> onUpdateForm { it.copy(dopDate = txt) } },
                    placeholder = "YYYY-MM-DD",
                    testTag = "dop_date_input",
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = {
                        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        onUpdateForm { it.copy(dopDate = today) }
                    },
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    Text("Today", style = MaterialTheme.typography.labelLarge)
                }
            }
            ToggleOptionRow(
                title = "Top Hairline Divider",
                subtitle = "Adds a crisp separator above the white caption strip",
                checked = state.dopDividerLine,
                onCheckedChange = { v -> onUpdateForm { it.copy(dopDividerLine = v) } },
                testTag = "dop_divider_toggle"
            )
        }

        ToolId.SIGNATURE_CLEAN -> {
            FilePickerField(
                label = "Handwritten Signature Photo",
                pickedFile = state.primaryFile,
                buttonLabel = stringResource(R.string.select_image),
                testTag = "sig_file_picker",
                onPick = onLaunchImagePicker
            )
            LabeledSlider(
                label = "Ink Threshold",
                valueText = state.sigThreshold.roundToInt().toString(),
                value = state.sigThreshold,
                valueRange = 50f..220f,
                onValueChange = { v -> onUpdateForm { it.copy(sigThreshold = v) } },
                testTag = "sig_threshold_slider"
            )
            ToggleOptionRow(
                title = "Transparent Background (PNG)",
                subtitle = "Keep only dark ink strokes so you can place over forms",
                checked = state.sigTransparentPng,
                onCheckedChange = { v -> onUpdateForm { it.copy(sigTransparentPng = v) } },
                testTag = "sig_transparent_toggle"
            )
        }

        ToolId.COMPRESS_KB -> {
            FilePickerField(
                label = "Source Image",
                pickedFile = state.primaryFile,
                buttonLabel = stringResource(R.string.select_image),
                testTag = "compress_file_picker",
                onPick = onLaunchImagePicker
            )
            LabeledTextInput(
                label = "Target Size (KB)",
                value = state.compressTargetKbText,
                onValueChange = { txt -> onUpdateForm { it.copy(compressTargetKbText = txt.filter(Char::isDigit).take(4)) } },
                placeholder = "e.g. 50",
                keyboardType = KeyboardType.Number,
                testTag = "compress_kb_input"
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("20", "50", "100", "200").forEach { preset ->
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = if (state.compressTargetKbText == preset) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, ext.borderSubtle),
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { onUpdateForm { it.copy(compressTargetKbText = preset) } }
                    ) {
                        Text(
                            text = "${preset} KB",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        ToolId.RESIZE_EXACT -> {
            FilePickerField(
                label = "Source Image",
                pickedFile = state.primaryFile,
                buttonLabel = stringResource(R.string.select_image),
                testTag = "resize_file_picker",
                onPick = onLaunchImagePicker
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LabeledTextInput(
                    label = "Width (px)",
                    value = state.resizeWidthText,
                    onValueChange = onUpdateResizeWidth,
                    keyboardType = KeyboardType.Number,
                    testTag = "resize_width_input",
                    modifier = Modifier.weight(1f)
                )
                LabeledTextInput(
                    label = "Height (px)",
                    value = state.resizeHeightText,
                    onValueChange = onUpdateResizeHeight,
                    keyboardType = KeyboardType.Number,
                    testTag = "resize_height_input",
                    modifier = Modifier.weight(1f)
                )
            }
            ToggleOptionRow(
                title = "Lock Aspect Ratio",
                subtitle = "Keep original image proportions automatically",
                checked = state.resizeLockAspect,
                onCheckedChange = { v -> onUpdateForm { it.copy(resizeLockAspect = v) } },
                testTag = "resize_lock_toggle"
            )
        }

        ToolId.CROP_IMAGE -> {
            FilePickerField(
                label = "Source Image",
                pickedFile = state.primaryFile,
                buttonLabel = stringResource(R.string.select_image),
                testTag = "crop_file_picker",
                onPick = onLaunchImagePicker
            )
            ChoiceChipRow(
                label = "Aspect Ratio",
                options = AspectRatioOption.entries,
                selected = state.cropRatio,
                itemLabel = { it.label },
                onSelect = { ratio -> onUpdateForm { it.copy(cropRatio = ratio) } }
            )
        }

        ToolId.ROTATE_IMAGE -> {
            FilePickerField(
                label = "Source Image",
                pickedFile = state.primaryFile,
                buttonLabel = stringResource(R.string.select_image),
                testTag = "rotate_file_picker",
                onPick = onLaunchImagePicker
            )
            ChoiceChipRow(
                label = "Orientation",
                options = RotationOption.entries,
                selected = state.imageRotation,
                itemLabel = { it.label },
                onSelect = { opt -> onUpdateForm { it.copy(imageRotation = opt) } }
            )
        }

        ToolId.PHOTO_ENHANCER -> {
            FilePickerField(
                label = "Source Photo",
                pickedFile = state.primaryFile,
                buttonLabel = stringResource(R.string.select_image),
                testTag = "enhance_file_picker",
                onPick = onLaunchImagePicker
            )
            LabeledSlider(
                label = "Brightness",
                valueText = "${(state.enhanceBrightness * 100).roundToInt()}%",
                value = state.enhanceBrightness,
                valueRange = 0.70f..1.45f,
                onValueChange = { v -> onUpdateForm { it.copy(enhanceBrightness = v) } },
                testTag = "enhance_brightness_slider"
            )
            LabeledSlider(
                label = "Contrast",
                valueText = "${(state.enhanceContrast * 100).roundToInt()}%",
                value = state.enhanceContrast,
                valueRange = 0.75f..1.55f,
                onValueChange = { v -> onUpdateForm { it.copy(enhanceContrast = v) } },
                testTag = "enhance_contrast_slider"
            )
            LabeledSlider(
                label = "Saturation",
                valueText = "${(state.enhanceSaturation * 100).roundToInt()}%",
                value = state.enhanceSaturation,
                valueRange = 0.50f..1.55f,
                onValueChange = { v -> onUpdateForm { it.copy(enhanceSaturation = v) } },
                testTag = "enhance_saturation_slider"
            )
            TextButton(
                onClick = {
                    onUpdateForm {
                        it.copy(
                            enhanceBrightness = 1.10f,
                            enhanceContrast = 1.15f,
                            enhanceSaturation = 1.10f
                        )
                    }
                }
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Reset to Balanced Preset", style = MaterialTheme.typography.labelMedium)
            }
        }

        ToolId.DOC_SCAN -> {
            FilePickerField(
                label = "Document Photo",
                pickedFile = state.primaryFile,
                buttonLabel = stringResource(R.string.select_image),
                testTag = "doc_scan_file_picker",
                onPick = onLaunchImagePicker
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FieldLabel(text = "Scan Profile")
                DocScanMode.entries.forEach { mode ->
                    val active = mode == state.docScanMode
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background,
                        border = BorderStroke(
                            width = if (active) 1.5.dp else 1.dp,
                            color = if (active) MaterialTheme.colorScheme.primary else ext.borderStrong
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onUpdateForm { it.copy(docScanMode = mode) } }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = mode.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            LabeledSlider(
                label = "Contrast Boost",
                valueText = String.format(Locale.US, "%.2fx", state.docScanContrast),
                value = state.docScanContrast,
                valueRange = 1.0f..2.1f,
                onValueChange = { v -> onUpdateForm { it.copy(docScanContrast = v) } },
                testTag = "doc_scan_contrast_slider"
            )
        }

        ToolId.WATERMARK_IMAGE -> {
            FilePickerField(
                label = "Source Image",
                pickedFile = state.primaryFile,
                buttonLabel = stringResource(R.string.select_image),
                testTag = "watermark_file_picker",
                onPick = onLaunchImagePicker
            )
            LabeledTextInput(
                label = "Watermark Text",
                value = state.watermarkText,
                onValueChange = { txt -> onUpdateForm { it.copy(watermarkText = txt) } },
                placeholder = "e.g. SELF ATTESTED",
                testTag = "watermark_text_input"
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("CONFIDENTIAL", "SELF ATTESTED", "FOR KYC ONLY", "COPY").forEach { preset ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, ext.borderSubtle),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onUpdateForm { it.copy(watermarkText = preset) } }
                    ) {
                        Text(
                            text = preset,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            ChoiceChipRow(
                label = "Placement",
                options = WatermarkPlacement.entries,
                selected = state.watermarkPlacement,
                itemLabel = { it.label },
                onSelect = { p -> onUpdateForm { it.copy(watermarkPlacement = p) } }
            )
            ChoiceChipRow(
                label = "Ink Color",
                options = WatermarkColorOption.entries,
                selected = state.watermarkColor,
                itemLabel = { it.label },
                onSelect = { c -> onUpdateForm { it.copy(watermarkColor = c) } }
            )
            LabeledSlider(
                label = "Opacity",
                valueText = "${state.watermarkOpacity.roundToInt()}%",
                value = state.watermarkOpacity,
                valueRange = 15f..85f,
                onValueChange = { v -> onUpdateForm { it.copy(watermarkOpacity = v) } },
                testTag = "watermark_opacity_slider"
            )
        }

        ToolId.FORMAT_CONVERT -> {
            FilePickerField(
                label = "Source Image",
                pickedFile = state.primaryFile,
                buttonLabel = stringResource(R.string.select_image),
                testTag = "format_file_picker",
                onPick = onLaunchImagePicker
            )
            ChoiceChipRow(
                label = "Convert To",
                options = ImageFormatOption.entries,
                selected = state.targetFormat,
                itemLabel = { it.label },
                onSelect = { fmt -> onUpdateForm { it.copy(targetFormat = fmt) } }
            )
        }

        ToolId.CONVERT_DPI -> {
            FilePickerField(
                label = "Source Image",
                pickedFile = state.primaryFile,
                buttonLabel = stringResource(R.string.select_image),
                testTag = "dpi_file_picker",
                onPick = onLaunchImagePicker
            )
            ChoiceChipRow(
                label = "Target Print Resolution",
                options = DpiOption.entries,
                selected = state.targetDpi,
                itemLabel = { it.label },
                onSelect = { dpi -> onUpdateForm { it.copy(targetDpi = dpi) } }
            )
        }

        ToolId.PDF_COMPRESS -> {
            CompressionLevelSelector(
                selected = state.pdfCompressionLevel,
                onSelect = { level -> onUpdateForm { it.copy(pdfCompressionLevel = level) } }
            )
            FilePickerField(
                label = "Source PDF",
                pickedFile = state.primaryFile,
                buttonLabel = stringResource(R.string.select_pdf),
                isPdf = true,
                testTag = "pdf_compress_file_picker",
                onPick = onLaunchPdfPicker
            )
        }

        ToolId.PDF_MERGE -> {
            MultiFilePickerList(
                label = "PDF Files to Combine",
                files = state.multiFiles,
                addButtonText = if (state.multiFiles.isEmpty()) stringResource(R.string.select_pdfs) else "Add More PDFs",
                isPdf = true,
                testTag = "pdf_merge_picker",
                onAddFiles = onLaunchMultiPdfPicker,
                onMove = onMoveMultiFile,
                onRemove = onRemoveMultiFile
            )
        }

        ToolId.PDF_SPLIT -> {
            FilePickerField(
                label = "Source PDF",
                pickedFile = state.primaryFile,
                buttonLabel = stringResource(R.string.select_pdf),
                isPdf = true,
                testTag = "pdf_split_picker",
                onPick = onLaunchPdfPicker
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LabeledTextInput(
                    label = "Start Page",
                    value = state.pdfSplitStartText,
                    onValueChange = { txt -> onUpdateForm { it.copy(pdfSplitStartText = txt.filter(Char::isDigit).take(4)) } },
                    keyboardType = KeyboardType.Number,
                    testTag = "pdf_split_start_input",
                    modifier = Modifier.weight(1f)
                )
                LabeledTextInput(
                    label = "End Page",
                    value = state.pdfSplitEndText,
                    onValueChange = { txt -> onUpdateForm { it.copy(pdfSplitEndText = txt.filter(Char::isDigit).take(4)) } },
                    keyboardType = KeyboardType.Number,
                    testTag = "pdf_split_end_input",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        ToolId.IMG_TO_PDF -> {
            MultiFilePickerList(
                label = "Images in Page Order",
                files = state.multiFiles,
                addButtonText = if (state.multiFiles.isEmpty()) stringResource(R.string.select_images) else "Add More Images",
                isPdf = false,
                testTag = "img_to_pdf_picker",
                onAddFiles = onLaunchMultiImagePicker,
                onMove = onMoveMultiFile,
                onRemove = onRemoveMultiFile
            )
            ChoiceChipRow(
                label = "Page Size",
                options = PdfPageSizeOption.entries,
                selected = state.pdfPageSize,
                itemLabel = { it.label },
                onSelect = { ps -> onUpdateForm { it.copy(pdfPageSize = ps) } }
            )
            AnimatedVisibility(visible = state.pdfPageSize != PdfPageSizeOption.FIT_IMAGE) {
                ToggleOptionRow(
                    title = "Add Page Margins",
                    subtitle = "Clean 24pt white border around each image",
                    checked = state.pdfWithMargins,
                    onCheckedChange = { v -> onUpdateForm { it.copy(pdfWithMargins = v) } },
                    testTag = "img_to_pdf_margin_toggle"
                )
            }
        }

        ToolId.PDF_TO_IMG -> {
            FilePickerField(
                label = "Source PDF",
                pickedFile = state.primaryFile,
                buttonLabel = stringResource(R.string.select_pdf),
                isPdf = true,
                testTag = "pdf_to_img_picker",
                onPick = onLaunchPdfPicker
            )
            LabeledTextInput(
                label = if (state.detectedPdfPages != null) "Page Number (1–${state.detectedPdfPages})" else "Page Number",
                value = state.pdfToImgPageText,
                onValueChange = { txt -> onUpdateForm { it.copy(pdfToImgPageText = txt.filter(Char::isDigit).take(4)) } },
                keyboardType = KeyboardType.Number,
                testTag = "pdf_to_img_page_input"
            )
            ChoiceChipRow(
                label = "Render Quality",
                options = PdfToImageDpi.entries,
                selected = state.pdfToImgDpi,
                itemLabel = { it.label },
                onSelect = { dpi -> onUpdateForm { it.copy(pdfToImgDpi = dpi) } }
            )
            ChoiceChipRow(
                label = "Image Format",
                options = listOf(ImageFormatOption.JPG, ImageFormatOption.PNG),
                selected = state.pdfToImgFormat,
                itemLabel = { it.label },
                onSelect = { fmt -> onUpdateForm { it.copy(pdfToImgFormat = fmt) } }
            )
        }

        ToolId.PDF_ROTATE -> {
            FilePickerField(
                label = "Source PDF",
                pickedFile = state.primaryFile,
                buttonLabel = stringResource(R.string.select_pdf),
                isPdf = true,
                testTag = "pdf_rotate_picker",
                onPick = onLaunchPdfPicker
            )
            ChoiceChipRow(
                label = "Rotation Angle",
                options = PdfRotationOption.entries,
                selected = state.pdfRotation,
                itemLabel = { it.label },
                onSelect = { r -> onUpdateForm { it.copy(pdfRotation = r) } }
            )
        }

        ToolId.PDF_REMOVE -> {
            FilePickerField(
                label = "Source PDF",
                pickedFile = state.primaryFile,
                buttonLabel = stringResource(R.string.select_pdf),
                isPdf = true,
                testTag = "pdf_remove_picker",
                onPick = onLaunchPdfPicker
            )
            LabeledTextInput(
                label = if (state.detectedPdfPages != null) "Page Number to Delete (1–${state.detectedPdfPages})" else "Page Number to Delete",
                value = state.pdfRemovePageText,
                onValueChange = { txt -> onUpdateForm { it.copy(pdfRemovePageText = txt.filter(Char::isDigit).take(4)) } },
                keyboardType = KeyboardType.Number,
                testTag = "pdf_remove_page_input"
            )
        }
    }
}

private fun actionLabelFor(toolId: ToolId): String = when (toolId) {
    ToolId.BG_REMOVE -> "Remove Background"
    ToolId.UNIVERSAL_RESIZER -> "Format Document"
    ToolId.PASSPORT_PHOTO -> "Generate Passport Photo"
    ToolId.AADHAAR_MERGE -> "Merge ID Cards"
    ToolId.DOP_STAMP -> "Stamp Photo"
    ToolId.SIGNATURE_CLEAN -> "Clean Signature"
    ToolId.COMPRESS_KB -> "Compress Image"
    ToolId.RESIZE_EXACT -> "Resize Image"
    ToolId.CROP_IMAGE -> "Crop Image"
    ToolId.ROTATE_IMAGE -> "Apply Orientation"
    ToolId.PHOTO_ENHANCER -> "Enhance Photo"
    ToolId.DOC_SCAN -> "Scan Document"
    ToolId.WATERMARK_IMAGE -> "Apply Watermark"
    ToolId.FORMAT_CONVERT -> "Convert Format"
    ToolId.CONVERT_DPI -> "Write DPI Metadata"
    ToolId.PDF_COMPRESS -> "Compress PDF"
    ToolId.PDF_MERGE -> "Merge PDFs"
    ToolId.PDF_SPLIT -> "Extract Pages"
    ToolId.IMG_TO_PDF -> "Create PDF"
    ToolId.PDF_TO_IMG -> "Export Page as Image"
    ToolId.PDF_ROTATE -> "Rotate PDF"
    ToolId.PDF_REMOVE -> "Remove Page"
}
