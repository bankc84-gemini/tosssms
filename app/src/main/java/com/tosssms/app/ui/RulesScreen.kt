package com.tosssms.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tosssms.app.data.local.ForwardRuleEntity
import com.tosssms.app.data.model.KeywordMatchMode
import com.tosssms.app.data.model.SenderMatchType
import com.tosssms.app.domain.FilterEngine
import com.tosssms.app.ui.theme.BentoColors
import com.tosssms.app.ui.theme.StatusColors
import com.tosssms.app.util.SimSlotInfo

@Composable
fun RulesScreen(
    rules: List<ForwardRuleEntity>,
    activeSims: List<SimSlotInfo>,
    onSaveRule: (ForwardRuleEntity) -> Unit,
    onToggleRule: (Long, Boolean) -> Unit,
    onDuplicateRule: (ForwardRuleEntity) -> Unit,
    onDeleteRule: (ForwardRuleEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingRule by remember { mutableStateOf<ForwardRuleEntity?>(null) }
    var showTestDialog by remember { mutableStateOf(false) }
    var deletingRule by remember { mutableStateOf<ForwardRuleEntity?>(null) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                onClick = {
                    editingRule = ForwardRuleEntity(
                        name = "",
                        targetNumbers = ""
                    )
                }
            ) {
                Icon(Icons.Default.Add, contentDescription = "규칙 추가")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "필터 규칙 (${rules.size}개)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(
                    onClick = { showTestDialog = true },
                    enabled = rules.isNotEmpty(),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                ) {
                    Icon(
                        imageVector = Icons.Default.BugReport,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("규칙 테스트", fontWeight = FontWeight.Bold)
                }
            }

            if (rules.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Rule,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "등록된 전달 규칙이 없습니다.",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "우측 하단 + 버튼을 눌러 전달할 번호, 필터 조건, 수신/발신 SIM을 설정하세요.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            editingRule = ForwardRuleEntity(name = "", targetNumbers = "")
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("첫 규칙 만들기")
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(rules, key = { it.id }) { rule ->
                        RuleCard(
                            rule = rule,
                            activeSims = activeSims,
                            onToggle = { onToggleRule(rule.id, it) },
                            onEdit = { editingRule = rule },
                            onDuplicate = { onDuplicateRule(rule) },
                            onDelete = { deletingRule = rule }
                        )
                    }
                }
            }
        }
    }

    editingRule?.let { targetRule ->
        RuleEditorDialog(
            initialRule = targetRule,
            activeSims = activeSims,
            onDismiss = { editingRule = null },
            onConfirm = { saved ->
                onSaveRule(saved)
                editingRule = null
            }
        )
    }

    if (showTestDialog) {
        RuleTestDialog(
            rules = rules,
            activeSims = activeSims,
            onDismiss = { showTestDialog = false }
        )
    }

    deletingRule?.let { rule ->
        AlertDialog(
            onDismissRequest = { deletingRule = null },
            title = { Text("규칙 삭제") },
            text = { Text("'${rule.name}' 규칙을 삭제할까요? 기존 전달 내역은 유지됩니다.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteRule(rule)
                        deletingRule = null
                    }
                ) {
                    Text("삭제", color = StatusColors.Failed)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingRule = null }) {
                    Text("취소")
                }
            }
        )
    }
}

@Composable
private fun RuleCard(
    rule: ForwardRuleEntity,
    activeSims: List<SimSlotInfo>,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val targets = remember(rule.targetNumbers) { FilterEngine.parseTargetNumbers(rule.targetNumbers) }
    val simRoutingText = remember(rule.incomingSubscriptionId, rule.subscriptionId, activeSims) {
        val inLabel = if (rule.incomingSubscriptionId == ForwardRuleEntity.SUBSCRIPTION_AUTO) {
            "전체 SIM 수신"
        } else {
            val found = activeSims.firstOrNull { it.subscriptionId == rule.incomingSubscriptionId }
            (found?.displayName ?: "SIM(${rule.incomingSubscriptionId})") + " 수신"
        }
        val outLabel = if (rule.subscriptionId == ForwardRuleEntity.SUBSCRIPTION_AUTO) {
            "수신 SIM 발신"
        } else {
            val found = activeSims.firstOrNull { it.subscriptionId == rule.subscriptionId }
            (found?.displayName ?: "SIM(${rule.subscriptionId})") + " 발신"
        }
        "$inLabel → $outLabel"
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (rule.enabled) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = rule.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "전달 대상: ${targets.joinToString(", ").ifEmpty { "(미지정)" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusColors.Success,
                        fontWeight = FontWeight.Medium
                    )
                }
                Switch(
                    checked = rule.enabled,
                    onCheckedChange = onToggle
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SimCard,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = simRoutingText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val senderSummary = when (rule.senderMatchType) {
                    SenderMatchType.ALL -> "발신자: 전체"
                    else -> "발신자(${rule.senderMatchType.label}): ${rule.senderPattern}"
                }
                Text(senderSummary, style = MaterialTheme.typography.bodySmall)

                if (rule.includeKeywords.isNotBlank()) {
                    Text(
                        text = "포함 키워드(${rule.keywordMatchMode.name}): ${rule.includeKeywords}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (rule.excludeKeywords.isNotBlank()) {
                    Text(
                        text = "제외 키워드: ${rule.excludeKeywords}",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusColors.Failed
                    )
                }
                if (rule.regexPattern.isNotBlank()) {
                    Text(
                        text = "정규식: ${rule.regexPattern}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "수정")
                }
                IconButton(onClick = onDuplicate) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "복사")
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "삭제",
                        tint = StatusColors.Failed
                    )
                }
            }
        }
    }
}

/**
 * 시안 A: 화이트 섹션 카드 + 고대비 선택 칩 + 하단 고정 저장/취소 바.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RuleEditorDialog(
    initialRule: ForwardRuleEntity,
    activeSims: List<SimSlotInfo>,
    onDismiss: () -> Unit,
    onConfirm: (ForwardRuleEntity) -> Unit
) {
    var name by remember { mutableStateOf(initialRule.name) }
    var targetNumbers by remember { mutableStateOf(initialRule.targetNumbers) }
    var senderMatchType by remember { mutableStateOf(initialRule.senderMatchType) }
    var senderPattern by remember { mutableStateOf(initialRule.senderPattern) }
    var includeKeywords by remember { mutableStateOf(initialRule.includeKeywords) }
    var keywordMatchMode by remember { mutableStateOf(initialRule.keywordMatchMode) }
    var excludeKeywords by remember { mutableStateOf(initialRule.excludeKeywords) }
    var regexPattern by remember { mutableStateOf(initialRule.regexPattern) }
    var ignoreCase by remember { mutableStateOf(initialRule.ignoreCase) }
    var preventLoop by remember { mutableStateOf(initialRule.preventLoop) }
    var template by remember { mutableStateOf(initialRule.messageTemplate) }
    var incomingSubscriptionId by remember { mutableIntStateOf(initialRule.incomingSubscriptionId) }
    var outgoingSubscriptionId by remember { mutableIntStateOf(initialRule.subscriptionId) }

    val parsedTargets = FilterEngine.parseTargetNumbers(targetNumbers)
    val regexValid = FilterEngine.isValidRegex(regexPattern)
    val senderPatternValid = senderMatchType == SenderMatchType.ALL || senderPattern.isNotBlank()
    val canSave = name.isNotBlank() && parsedTargets.isNotEmpty() && regexValid && senderPatternValid

    val strongOutline = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = strongOutline,
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 18.dp)
                .heightIn(max = 760.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // 상단 헤더
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (initialRule.id == 0L) "새 필터 규칙 추가" else "필터 규칙 수정",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "닫기")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                // 스크롤 가능한 4개 섹션 카드
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. 기본 정보 카드
                    EditorSectionCard(title = "1. 기본 정보") {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("규칙 이름 *") },
                            placeholder = { Text("예: SIM1 수신 → SIM2 전달") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = targetNumbers,
                            onValueChange = { targetNumbers = it },
                            label = { Text("전달받을 전화번호 * (쉼표로 여러 개 입력)") },
                            placeholder = { Text("예: 010-1234-5678, 010-9876-5432") },
                            isError = targetNumbers.isNotBlank() && parsedTargets.isEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // 2. 듀얼 SIM 라우팅 카드
                    EditorSectionCard(title = "2. 듀얼 SIM 라우팅") {
                        Text(
                            text = "수신 SIM 필터 (어느 번호로 들어온 문자를 받을지)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (activeSims.isEmpty()) {
                            Text(
                                text = "활성 SIM이 감지되지 않았습니다. 홈 > 필수 권한 요청(전화/SIM 상태)을 허용하면 SIM 1 / SIM 2를 고를 수 있습니다.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HighContrastChip(
                                    label = "모든 SIM 수신",
                                    selected = incomingSubscriptionId == ForwardRuleEntity.SUBSCRIPTION_AUTO,
                                    onClick = { incomingSubscriptionId = ForwardRuleEntity.SUBSCRIPTION_AUTO }
                                )
                                activeSims.forEach { sim ->
                                    val carrierSuffix = sim.carrierName.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                                    HighContrastChip(
                                        label = "${sim.displayName}$carrierSuffix",
                                        selected = incomingSubscriptionId == sim.subscriptionId,
                                        onClick = { incomingSubscriptionId = sim.subscriptionId }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "발신 SIM 선택 (어느 SIM으로 전달 문자를 보낼지)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HighContrastChip(
                                    label = "수신된 SIM 따라가기",
                                    selected = outgoingSubscriptionId == ForwardRuleEntity.SUBSCRIPTION_AUTO,
                                    selectedContainerColor = StatusColors.Success,
                                    onClick = { outgoingSubscriptionId = ForwardRuleEntity.SUBSCRIPTION_AUTO }
                                )
                                activeSims.forEach { sim ->
                                    val carrierSuffix = sim.carrierName.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                                    HighContrastChip(
                                        label = "${sim.displayName}$carrierSuffix",
                                        selected = outgoingSubscriptionId == sim.subscriptionId,
                                        selectedContainerColor = StatusColors.Success,
                                        onClick = { outgoingSubscriptionId = sim.subscriptionId }
                                    )
                                }
                            }
                        }
                    }

                    // 3. 발신자 · 키워드 조건 카드
                    EditorSectionCard(title = "3. 발신자 · 키워드 조건") {
                        Text(
                            text = "발신자 번호 조건",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SenderMatchType.entries.forEach { type ->
                                HighContrastChip(
                                    label = type.label,
                                    selected = senderMatchType == type,
                                    onClick = { senderMatchType = type }
                                )
                            }
                        }

                        if (senderMatchType != SenderMatchType.ALL) {
                            OutlinedTextField(
                                value = senderPattern,
                                onValueChange = { senderPattern = it },
                                label = { Text("발신자 번호/문자열 *") },
                                placeholder = { Text("예: 1588, 01012345678, KB국민") },
                                isError = senderPattern.isBlank(),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        OutlinedTextField(
                            value = includeKeywords,
                            onValueChange = { includeKeywords = it },
                            label = { Text("본문 포함 키워드 (쉼표 구분, 비우면 전체)") },
                            placeholder = { Text("예: 인증번호, 승인, 입금") },
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (includeKeywords.isNotBlank()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                KeywordMatchMode.entries.forEach { mode ->
                                    HighContrastChip(
                                        label = mode.label,
                                        selected = keywordMatchMode == mode,
                                        onClick = { keywordMatchMode = mode }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = excludeKeywords,
                            onValueChange = { excludeKeywords = it },
                            label = { Text("제외 키워드 (쉼표 구분)") },
                            placeholder = { Text("예: [광고], 무료거부, 스팸") },
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = regexPattern,
                            onValueChange = { regexPattern = it },
                            label = { Text("정규표현식 패턴 (선택)") },
                            placeholder = { Text("예: \\b\\d{6}\\b") },
                            isError = !regexValid,
                            supportingText = if (!regexValid) {
                                { Text("정규표현식 문법 오류가 있습니다.") }
                            } else null,
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // 4. 옵션 및 전달 형식 카드
                    EditorSectionCard(title = "4. 옵션 및 전달 형식") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("영문 대소문자 구분 안 함", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Switch(checked = ignoreCase, onCheckedChange = { ignoreCase = it })
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("무한 루프 방지", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    text = "전달 대상 번호에서 온 문자나 이미 전달된 문자는 제외",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = preventLoop, onCheckedChange = { preventLoop = it })
                        }

                        OutlinedTextField(
                            value = template,
                            onValueChange = { template = it },
                            label = { Text("전달 메시지 형식") },
                            minLines = 2,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("{sender}" to "발신번호", "{body}" to "본문", "{rule}" to "규칙명").forEach { (token, desc) ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.5.dp, strongOutline),
                                    modifier = Modifier.clickable { template += token }
                                ) {
                                    Text(
                                        text = "+$desc ($token)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 하단 고정 고대비 액션 바
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, strongOutline),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = "취소",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Button(
                        enabled = canSave,
                        onClick = {
                            onConfirm(
                                initialRule.copy(
                                    name = name.trim(),
                                    targetNumbers = targetNumbers.trim(),
                                    senderMatchType = senderMatchType,
                                    senderPattern = senderPattern.trim(),
                                    includeKeywords = includeKeywords.trim(),
                                    keywordMatchMode = keywordMatchMode,
                                    excludeKeywords = excludeKeywords.trim(),
                                    regexPattern = regexPattern.trim(),
                                    ignoreCase = ignoreCase,
                                    preventLoop = preventLoop,
                                    messageTemplate = template.ifBlank { ForwardRuleEntity.DEFAULT_TEMPLATE },
                                    incomingSubscriptionId = incomingSubscriptionId,
                                    subscriptionId = outgoingSubscriptionId
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StatusColors.Success,
                            contentColor = Color.White,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (canSave) "규칙 저장하기" else "규칙 이름·대상번호를 입력하세요",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            content()
        }
    }
}

@Composable
private fun HighContrastChip(
    label: String,
    selected: Boolean,
    selectedContainerColor: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    val unselectedBorder = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    val selectedContent = if (selectedContainerColor == MaterialTheme.colorScheme.primary) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        Color.White
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) selectedContainerColor else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.5.dp,
            color = if (selected) selectedContainerColor else unselectedBorder
        ),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = if (selected) "✓ $label" else label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (selected) selectedContent else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RuleTestDialog(
    rules: List<ForwardRuleEntity>,
    activeSims: List<SimSlotInfo>,
    onDismiss: () -> Unit
) {
    var testSender by remember { mutableStateOf("1588-1688") }
    var testBody by remember { mutableStateOf("[Web발신] 인증번호는 [482910] 입니다.") }
    var testIncomingSubId by remember {
        mutableIntStateOf(activeSims.firstOrNull()?.subscriptionId ?: ForwardRuleEntity.SUBSCRIPTION_AUTO)
    }

    val results = remember(rules, testSender, testBody, testIncomingSubId) {
        rules.map { rule ->
            FilterEngine.evaluateSingleRule(rule, testSender, testBody, testIncomingSubId)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("필터 규칙 시뮬레이터", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (activeSims.isNotEmpty()) {
                    Text("가상 수신 SIM", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HighContrastChip(
                            label = "미지정",
                            selected = testIncomingSubId == ForwardRuleEntity.SUBSCRIPTION_AUTO,
                            onClick = { testIncomingSubId = ForwardRuleEntity.SUBSCRIPTION_AUTO }
                        )
                        activeSims.forEach { sim ->
                            HighContrastChip(
                                label = sim.displayName,
                                selected = testIncomingSubId == sim.subscriptionId,
                                onClick = { testIncomingSubId = sim.subscriptionId }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = testSender,
                    onValueChange = { testSender = it },
                    label = { Text("가상 발신번호") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = testBody,
                    onValueChange = { testBody = it },
                    label = { Text("가상 문자 내용") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider()
                results.forEach { detail ->
                    val statusText = when {
                        !detail.rule.enabled -> "비활성화됨"
                        detail.matched -> "전달 일치"
                        else -> "제외됨"
                    }
                    val color = when {
                        !detail.rule.enabled -> MaterialTheme.colorScheme.onSurfaceVariant
                        detail.matched -> StatusColors.Success
                        else -> StatusColors.Failed
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${detail.rule.name} · $statusText",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = color
                        )
                        Text(
                            text = if (detail.rule.enabled) detail.reason else "규칙 스위치가 꺼져 있습니다.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (detail.rule.enabled && detail.matched && detail.formattedMessage != null) {
                            Text(
                                text = "전달 예시:\n${detail.formattedMessage}",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusColors.Success
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("닫기")
            }
        }
    )
}
