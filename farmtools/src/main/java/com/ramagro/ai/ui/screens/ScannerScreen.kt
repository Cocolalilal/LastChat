package com.ramagro.ai.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil3.compose.AsyncImage
import com.ramagro.ai.data.seed.AgriData
import com.ramagro.ai.FarmHostSetup
import com.ramagro.ai.FarmPermissionAction
import com.ramagro.ai.farmPermissionAction
import com.ramagro.ai.ui.components.*
import com.ramagro.ai.ui.theme.AgroTheme
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Suppress("UNUSED_PARAMETER") // Compatibility only: a saved chat key does not enable image diagnosis.
@Composable
fun ScannerScreen(
    lang: String,
    initialMode: String = "disease",
    initialImagePath: String = "",
    nimKeySet: Boolean,
    onClose: () -> Unit,
    onAnalyze: suspend (mode: String, crop: String, part: String, imagePath: String) -> Unit,
    onShowToast: (String) -> Unit,
    onOpenReports: (() -> Unit)? = null,
    onVisionDraft: ((File, String) -> Boolean)? = null,
    permissionsInHostSettings: Boolean = false,
) {
    val c = AgroTheme.colors
    val ctx = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val en = lang == "en"
    fun t(hi: String, english: String) = if (en) english else hi
    val guideModes = listOf(
        Triple("disease", t("रोग", "Disease"), Icons.Rounded.Eco),
        Triple("pest", t("कीट", "Pests"), Icons.Rounded.BugReport),
        Triple("nutrient", t("पोषण", "Nutrients"), Icons.Rounded.WaterDrop),
        Triple("weed", t("खरपतवार", "Weeds"), Icons.Rounded.Spa),
        Triple("plant", t("पौधा", "Plant"), Icons.Rounded.Search)
    )
    var mode by rememberSaveable(initialMode) { mutableStateOf(guideMode(initialMode)) }
    var crop by rememberSaveable { mutableStateOf(AgriData.SCAN_CROPS.first()) }
    var part by rememberSaveable { mutableStateOf("leaf") }
    // Older routes could pass "sample"; never show it as this farmer's own photograph.
    var photo by rememberSaveable(initialImagePath) { mutableStateOf(initialImagePath.takeUnless { it == "sample" }.orEmpty()) }
    var review by rememberSaveable(initialImagePath) { mutableStateOf(initialImagePath.isNotBlank()) }
    var checked by rememberSaveable(mode, crop, part, photo, review) { mutableStateOf(false) }
    var showTips by rememberSaveable { mutableStateOf(false) }
    var useFront by rememberSaveable { mutableStateOf(false) }
    var hasCamera by remember { mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    var asked by rememberSaveable { mutableStateOf(false) }
    var loadFailed by remember { mutableStateOf(false) }
    var bindAttempt by remember { mutableIntStateOf(0) }
    var capturing by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var offlineExpanded by rememberSaveable { mutableStateOf(onVisionDraft == null) }
    var visionBusy by remember { mutableStateOf(false) }
    var visionDispatched by remember { mutableStateOf(false) }
    var visionError by remember { mutableStateOf(false) }
    // This authorization is deliberately NOT saveable. A restarted activity cannot replay an upload.
    var pendingAiGallery by remember { mutableStateOf(false) }
    var ocrOnly by remember { mutableStateOf(false) }
    var transferFailed by rememberSaveable(photo) { mutableStateOf(false) }
    var bound by remember { mutableStateOf<Camera?>(null) }
    var capture by remember { mutableStateOf<ImageCapture?>(null) }
    var maySwitch by remember { mutableStateOf(false) }
    var torchOn by remember { mutableStateOf(false) }

    fun sendSelectedPhoto(selected: String, ocr: Boolean) {
        val dispatch = onVisionDraft ?: return
        if (visionBusy || visionDispatched || !scope.isActive) return
        if (com.ramagro.ai.resolveLocalFarmPhoto(ctx, selected) == null) {
            visionError = true
            return
        }
        // Only the dedicated AI-labelled action or its successful capture/picker result reaches here.
        visionBusy = true; visionError = false
        scope.launch {
            var staged: File? = null
            try {
                val prepared = withContext(Dispatchers.IO) { com.ramagro.ai.prepareFarmVisionPhoto(ctx, selected) }
                staged = prepared
                val request = com.ramagro.ai.FarmVisionContract.visibleRequest(ocr, en, publicReference = !ocr)
                if (dispatch(prepared, request)) { staged = null; visionDispatched = true }
                else visionError = true
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { visionError = true }
            finally { staged?.delete(); visionBusy = false }
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasCamera = it }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
        val send = pendingAiGallery
        pendingAiGallery = false
        if (it != null) {
            photo = it.toString(); review = true
            if (send && onVisionDraft != null) {
                offlineExpanded = false
                sendSelectedPhoto(photo, ocrOnly)
            }
        }
    }
    fun choosePhoto(send: Boolean) {
        pendingAiGallery = send
        runCatching { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            .onFailure {
                pendingAiGallery = false
                onShowToast(t("गैलरी उपलब्ध नहीं", "Gallery unavailable"))
            }
    }
    DisposableEffect(owner, ctx) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasCamera = ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val scroll = rememberScrollState()
    Column(
        modifier = Modifier.fillMaxSize().background(c.bg).verticalScroll(scroll)
            .navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FarmChromeButton(Icons.AutoMirrored.Rounded.ArrowBack, t("वापस", "Back"), onClose,
                modifier = Modifier.testTag("scanner_back_button"))
            Text(t("फ़सल स्कैनर", "Crop Scanner"), color = c.text, style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f).semantics { heading() })
            FarmChromeButton(Icons.Rounded.HelpOutline, t("फ़ोटो लेने के सुझाव", "Photo tips"), { showTips = true })
        }

        // Automatic vision is the main scanner path. Manual categories belong only to the optional offline guide.
        if (offlineExpanded || onVisionDraft == null) Column(Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(t("क्या देख रहे हैं?", "What are you inspecting?"), style = MaterialTheme.typography.titleMedium, color = c.text)
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)) {
                guideModes.forEach { (id, label, icon) ->
                    FilterChipPill(text = label, selected = id == mode, onClick = { mode = id },
                        icon = icon, modifier = Modifier.testTag("scanner_mode_$id"))
                }
            }
        }

        // One large live viewfinder. Below it all controls can scroll at large font sizes.
        Box(Modifier.fillMaxWidth().heightIn(min = 248.dp, max = 420.dp).aspectRatio(1.16f)
            .clip(RoundedCornerShape(24.dp)).background(c.surface)
            .border(1.dp, c.border, RoundedCornerShape(24.dp))) {
            when {
                review && photo.isNotEmpty() -> AsyncImage(
                    model = com.ramagro.ai.localFarmPhoto(photo), contentDescription = t("आपकी चुनी हुई फ़ोटो", "Your selected field photo"),
                    contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize()
                )
                !review && hasCamera -> {
                    val view = remember(ctx) {
                        PreviewView(ctx).apply {
                            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                        }
                    }
                    AndroidView(factory = { view }, modifier = Modifier.fillMaxSize())
                    DisposableEffect(view, owner, useFront, bindAttempt) {
                        // Bind once per lens / lifecycle. A chip tap, caption or shutter state change must never rebind.
                        var alive = true
                        var provider: ProcessCameraProvider? = null
                        val preview = Preview.Builder().build().also { it.setSurfaceProvider(view.surfaceProvider) }
                        val cap = ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
                        val executor = ContextCompat.getMainExecutor(ctx)
                        loadFailed = false
                        val future = ProcessCameraProvider.getInstance(ctx)
                        future.addListener({
                            if (alive) {
                                try {
                                    val p = future.get()
                                    provider = p
                                    val front = CameraSelector.DEFAULT_FRONT_CAMERA
                                    val back = CameraSelector.DEFAULT_BACK_CAMERA
                                    val hasFront = p.hasCamera(front)
                                    val hasBack = p.hasCamera(back)
                                    val lens = when {
                                        useFront && hasFront -> front
                                        hasBack -> back
                                        hasFront -> front
                                        else -> null
                                    }
                                    if (lens == null) loadFailed = true
                                    else {
                                        bound = p.bindToLifecycle(owner, lens, preview, cap)
                                        capture = cap; maySwitch = hasFront && hasBack
                                    }
                                } catch (_: Exception) { loadFailed = true }
                            }
                        }, executor)
                        onDispose {
                            alive = false
                            // Release only these use cases, never the host application's other camera use cases.
                            provider?.unbind(preview, cap)
                            bound = null; capture = null; maySwitch = false; torchOn = false
                        }
                    }
                    if (loadFailed) PreviewNotice(t("कैमरा उपलब्ध नहीं", "Camera unavailable"),
                        t("गैलरी से फ़ोटो चुनें या बिना फ़ोटो जारी रखें।", "Choose a photo or continue without one."))
                    else if (bound != null) {
                        ViewfinderCorners(Modifier.align(Alignment.Center).fillMaxSize(.64f))
                    } else PreviewNotice(t("कैमरा शुरू हो रहा है", "Starting camera"), "")
                }
                else -> PreviewNotice(
                    if (review) t("बिना फ़ोटो के गाइड", "Photo-free guide") else t("अपनी फ़सल को फ़्रेम में लाएँ", "Frame your crop"),
                    if (review) t("AI से फ़ोटो जाँचें या ऑफ़लाइन गाइड खोलें।", "Analyze with AI or open the offline guide.")
                    else t("कैमरा खोलें या गैलरी से एक फ़ोटो चुनें।", "Open the camera or choose a gallery photo.")
                )
            }
            Surface(color = if (review && photo.isNotBlank() || !review && bound != null) Color(0xD91A1A1A)
                else MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = if (review && photo.isNotBlank() || !review && bound != null) Color.White else c.text2,
                shape = RoundedCornerShape(50), modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                border = BorderStroke(1.dp, c.border)) {
                Text(if (review && photo.isNotBlank()) t("आपकी फ़ोटो", "Your photo")
                    else if (!review && hasCamera && bound != null) t("लाइव कैमरा", "Live camera")
                    else t("फ़ील्ड नोट", "Field note"),
                    style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
            }
            if (!review && bound != null) {
                Row(Modifier.align(Alignment.BottomEnd).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val camera = bound
                    if (camera?.cameraInfo?.hasFlashUnit() == true) {
                        IconButton(onClick = {
                            val desired = !torchOn
                            val result = camera.cameraControl.enableTorch(desired)
                            result.addListener({
                                runCatching { result.get() }
                                    .onSuccess { if (bound === camera) torchOn = desired }
                                    .onFailure { onShowToast(t("फ़्लैश उपलब्ध नहीं है", "Flash unavailable")) }
                            }, ContextCompat.getMainExecutor(ctx))
                        }, modifier = Modifier.size(48.dp).background(Color(0xD9202020), CircleShape)) {
                            Icon(if (torchOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                t("फ़्लैश चालू या बंद करें", "Toggle flash"), tint = if (torchOn) Color(0xFFFFD67B) else Color.White)
                        }
                    }
                    if (maySwitch) IconButton(onClick = { useFront = !useFront }, enabled = !capturing,
                        modifier = Modifier.size(48.dp).background(Color(0xD9202020), CircleShape)) {
                        Icon(Icons.Rounded.Cameraswitch, t("कैमरा बदलें", "Switch camera"), tint = Color.White)
                    }
                }
            }
        }

        if (!review) {
            val aiPhoto = onVisionDraft != null && !offlineExpanded
            if (aiPhoto) DirectFarmVisionNotice(en, ocrOnly, !capturing && !visionBusy && !visionDispatched) { ocrOnly = it }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton(text = if (aiPhoto) t("AI गैलरी", "AI gallery") else t("गैलरी", "Gallery"), icon = Icons.Rounded.PhotoLibrary,
                    variant = ButtonVariant.OUTLINE, enabled = !capturing && !visionBusy && !visionDispatched, modifier = Modifier.weight(1f),
                    onClick = { choosePhoto(aiPhoto) })
                val actionLabel = when {
                    capturing -> t("सेव हो रहा है", "Saving photo")
                    !hasCamera && farmPermissionAction(false, permissionsInHostSettings, asked) == FarmPermissionAction.OPEN_SETTINGS -> t("कैमरा सेटिंग", "Camera settings")
                    !hasCamera -> t("कैमरा खोलें", "Open camera")
                    loadFailed -> t("फिर कोशिश करें", "Retry camera")
                    else -> if (aiPhoto) t("AI स्कैन", "Scan with AI") else t("फ़ोटो लें", "Take photo")
                }
                PrimaryButton(text = actionLabel, icon = Icons.Rounded.PhotoCamera,
                    enabled = !capturing && !visionBusy && !visionDispatched && (!hasCamera || loadFailed || capture != null),
                    modifier = Modifier.weight(1f).testTag("scanner_capture_button"), onClick = {
                        when {
                            !hasCamera -> {
                                when (farmPermissionAction(false, permissionsInHostSettings, asked)) {
                                    FarmPermissionAction.OPEN_SETTINGS -> {
                                        if (!FarmHostSetup.openAppPermissionSettings(ctx))
                                            onShowToast(t("Android सेटिंग में कैमरे की अनुमति दें।", "Open camera permissions in Android Settings."))
                                    }
                                    FarmPermissionAction.REQUEST_RUNTIME -> { asked = true; permission.launch(Manifest.permission.CAMERA) }
                                    FarmPermissionAction.USE_GRANTED -> Unit
                                }
                            }
                            loadFailed -> bindAttempt++
                            else -> {
                                val cap = capture ?: return@PrimaryButton
                                val sendAfterCapture = aiPhoto
                                val captureOcr = ocrOnly
                                val result = runCatching {
                                    val dir = File(ctx.cacheDir, "farm-scan-staging").apply { mkdirs() }
                                    val file = File.createTempFile("field-", ".jpg", dir)
                                    capturing = true
                                    cap.takePicture(ImageCapture.OutputFileOptions.Builder(file).build(),
                                        ContextCompat.getMainExecutor(ctx), object : ImageCapture.OnImageSavedCallback {
                                            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                                if (!scope.isActive) { file.delete(); return }
                                                capturing = false
                                                photo = Uri.fromFile(file).toString(); review = true
                                                if (sendAfterCapture && onVisionDraft != null) {
                                                    offlineExpanded = false
                                                    sendSelectedPhoto(photo, captureOcr)
                                                }
                                            }
                                            override fun onError(exception: ImageCaptureException) {
                                                file.delete(); capturing = false
                                                onShowToast(t("फ़ोटो नहीं ली गई। फिर कोशिश करें।", "Photo not taken. Please retry."))
                                            }
                                        })
                                }
                                result.onFailure { capturing = false; onShowToast(t("फ़ोटो सेव नहीं हुई", "Could not save photo")) }
                            }
                        }
                    })
            }
            if (onVisionDraft != null) TextButton(onClick = { offlineExpanded = !offlineExpanded },
                enabled = !capturing && !visionBusy && !visionDispatched) {
                Text(if (offlineExpanded) t("AI स्कैन पर लौटें", "Back to AI scan")
                    else t("केवल स्थानीय फ़ोटो / ऑफ़लाइन गाइड", "Local photo / offline guide"))
            }
            Surface(onClick = { photo = ""; review = true; offlineExpanded = true }, enabled = !capturing && !visionBusy && !visionDispatched,
                color = c.surface2, shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("scanner_no_photo")) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.MenuBook, null, tint = c.text2, modifier = Modifier.size(24.dp))
                    Text(t("बिना फ़ोटो के लक्षण गाइड खोलें", "Use the symptom guide without a photo"),
                        style = MaterialTheme.typography.titleMedium, color = c.text, modifier = Modifier.weight(1f))
                    Icon(Icons.Rounded.ChevronRight, null, tint = c.text2, modifier = Modifier.size(24.dp))
                }
            }
        } else {
            TextButton(onClick = { photo = ""; review = false; offlineExpanded = onVisionDraft == null }, enabled = !saving && !visionBusy && !visionDispatched) {
                Icon(Icons.Rounded.Replay, null); Spacer(Modifier.width(6.dp))
                Text(t("दूसरी फ़ोटो लें या चुनें", "Take or choose another photo"), color = c.primary)
            }
        }

        if (review && onVisionDraft != null && photo.isNotBlank() && com.ramagro.ai.localFarmPhoto(photo) != null) {
            RaCard {
                Text(t("Automatic · NVIDIA", "Automatic · NVIDIA"), color = c.primary, style = MaterialTheme.typography.titleMedium)
                DirectFarmVisionNotice(en, ocrOnly, !saving && !visionBusy && !visionDispatched) { ocrOnly = it }
                PrimaryButton(text = if (visionBusy) t("तैयार हो रहा है…", "Preparing…") else t("AI से जाँच करें", "Analyze with AI"),
                    icon = Icons.Rounded.Search, enabled = !saving && !visionBusy && !visionDispatched,
                    modifier = Modifier.testTag("scanner_direct_ai_send"),
                    onClick = { sendSelectedPhoto(photo, ocrOnly) })
                if (visionError) Text(t("फ़ोटो भेज नहीं सके। फिर कोशिश करें।", "Could not send the photo. Try again."),
                    color = c.error)
                TextButton(onClick = { offlineExpanded = !offlineExpanded }, enabled = !saving && !visionBusy && !visionDispatched) {
                    Text(if (offlineExpanded) t("ऑफ़लाइन गाइड छिपाएँ", "Hide offline guide") else t("ऑफ़लाइन गाइड (वैकल्पिक)", "Offline guide (optional)"))
                }
            }
        }
        if (offlineExpanded || onVisionDraft == null || (review && photo.isBlank())) RaCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.MenuBook, null, tint = c.text2, modifier = Modifier.size(24.dp))
                Text(t("ऑफ़लाइन लक्षण गाइड", "Offline symptom guide"), style = MaterialTheme.typography.titleMedium,
                    color = c.text, modifier = Modifier.semantics { heading() })
            }
            Spacer(Modifier.height(6.dp))
            Text(t("यह आपकी चुनी फ़सल और हिस्से के आधार पर संदर्भ दिखाता है। फ़ोटो खेत की डायरी के लिए है, रोग की पहचान के लिए नहीं।",
                "The guide uses the crop and part you choose. A photo records what you saw; it is not analyzed for disease."),
                color = c.text2, style = MaterialTheme.typography.bodyMedium)

            if (review) {
                Spacer(Modifier.height(14.dp))
                Text(t("फ़सल", "Crop"), color = c.text, style = MaterialTheme.typography.labelLarge)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AgriData.SCAN_CROPS.forEach { name ->
                        FilterChipPill(text = if (en) cropEnglish(name) else name, selected = crop == name, onClick = { crop = name })
                    }
                }
                Text(t("कौन सा हिस्सा?", "Which plant part?"), color = c.text, style = MaterialTheme.typography.labelLarge)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("leaf" to t("पत्ती", "Leaf"), "stem" to t("तना", "Stem"),
                        "fruit" to t("फल / बाली", "Fruit / ear"), "root" to t("जड़", "Root")).forEach { (id,label) ->
                        FilterChipPill(text = label, selected = part == id, onClick = { part = id })
                    }
                }
                HorizontalDivider(color = c.divider)
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = checked, enabled = !saving,
                    role = Role.Checkbox, onValueChange = { checked = it }).testTag("scanner_confirm_symptoms"),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Checkbox(checked = checked, onCheckedChange = null)
                    Text(t("मैंने पौधे का हिस्सा और दिख रहे लक्षण देख लिए हैं।", "I have checked the plant part and visible symptoms."),
                        color = c.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                }
                if (transferFailed) {
                    Text(t("अवलोकन सेव नहीं हुआ। फिर कोशिश करें या फ़ोटो हटाएँ।",
                        "Could not save this observation. Retry, or remove the photo."),
                        color = c.error, style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { photo = "" }) { Text(t("फ़ोटो हटाएँ", "Continue without photo")) }
                }
                Spacer(Modifier.height(8.dp))
                PrimaryButton(text = if (saving) t("खुल रहा है…", "Opening…") else t("लक्षण गाइड खोलें", "Open symptom guide"),
                    icon = Icons.Rounded.MenuBook, enabled = canOpenCropGuide(mode, crop, part, checked, saving),
                    modifier = Modifier.testTag("scanner_analyze_button"), onClick = {
                        if (saving) return@PrimaryButton
                        val selectedMode = mode; val selectedCrop = crop; val selectedPart = part; val chosen = photo
                        saving = true; transferFailed = false
                        scope.launch {
                            try {
                                val retained = withContext(Dispatchers.IO) { retainFieldPhoto(ctx, chosen) }
                                onAnalyze(selectedMode, selectedCrop, selectedPart, retained)
                            } catch (cancelled: CancellationException) { throw cancelled }
                            catch (_: Exception) { transferFailed = true }
                            finally { saving = false }
                        }
                    })
            }
        }
        if (onOpenReports != null) RaCard(onClick = onOpenReports, containerColor = c.surface2) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.History, null, tint = c.text2, modifier = Modifier.size(24.dp))
                Text(t("खेत की पिछली रिपोर्ट", "Recent field reports"), modifier = Modifier.weight(1f), color = c.text, style = MaterialTheme.typography.titleMedium)
                Icon(Icons.Rounded.ChevronRight, null, tint = c.textMuted)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    if (showTips) ModalBottomSheet(onDismissRequest = { showTips = false }, containerColor = c.surface) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(t("फ़ोटो लेने के सुझाव", "Field photo tips"), style = MaterialTheme.typography.titleLarge, color = c.text)
            TipRow(Icons.Rounded.WbSunny, t("पौधे को कुदरती रोशनी में रखें।", "Use daylight; avoid shadows on the plant."))
            TipRow(Icons.Rounded.CenterFocusStrong, t("प्रभावित हिस्से को पास से फ़्रेम करें।", "Frame the part you want to document, and hold steady."))
            TipRow(Icons.Rounded.MenuBook, t("गाइड संकेत समझाता है। पुष्टि के लिए स्थानीय कृषि विशेषज्ञ से बात करें।", "The guide describes signs. A local agricultural expert can help confirm the cause."))
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun PreviewNotice(title: String, detail: String) {
    val c = AgroTheme.colors
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(72.dp).clip(CircleShape).background(c.surface2)
            .border(1.dp, c.border, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.CenterFocusStrong, null, tint = c.text, modifier = Modifier.size(36.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(title, color = c.text, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge)
        if (detail.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(detail, color = c.text2, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ViewfinderCorners(modifier: Modifier) {
    Canvas(modifier) {
        val edge = 20.dp.toPx().coerceAtMost(minOf(size.width, size.height)/4)
        val thick = 2.dp.toPx()
        for (x in listOf(0f, size.width)) for (y in listOf(0f, size.height)) {
            val sx = if (x == 0f) 1 else -1; val sy = if (y == 0f) 1 else -1
            drawLine(Color.White, Offset(x, y), Offset(x + sx*edge, y), thick, StrokeCap.Round)
            drawLine(Color.White, Offset(x, y), Offset(x, y + sy*edge), thick, StrokeCap.Round)
        }
    }
}

@Composable
private fun TipRow(icon: ImageVector, label: String) {
    val c = AgroTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, null, tint = c.text2, modifier = Modifier.size(24.dp))
        Text(label, color = c.text2, style = MaterialTheme.typography.bodyMedium)
    }
}
