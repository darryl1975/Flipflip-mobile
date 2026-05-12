package sg.edu.nus.iss.ui.facilitator

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private enum class ActivePicker { NONE, START_DATE, START_TIME, END_DATE, END_TIME }

private val apiFormatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateSessionScreen(
    email: String,
    onBack: () -> Unit
) {
    val activity = LocalContext.current as ComponentActivity
    val viewModel: BrainstormViewModel = viewModel(viewModelStoreOwner = activity)

    val createState by viewModel.createState.collectAsState()
    val isLoading = createState is CreateSessionState.Loading
    val snackbarHostState = remember { SnackbarHostState() }

    var title by rememberSaveable { mutableStateOf("") }

    val now = System.currentTimeMillis()
    var startDateMillis by rememberSaveable { mutableLongStateOf(now) }
    var startHour by rememberSaveable { mutableIntStateOf(9) }
    var startMinute by rememberSaveable { mutableIntStateOf(0) }
    var endDateMillis by rememberSaveable { mutableLongStateOf(now + 86_400_000L) }
    var endHour by rememberSaveable { mutableIntStateOf(17) }
    var endMinute by rememberSaveable { mutableIntStateOf(0) }

    var activePicker by remember { mutableStateOf(ActivePicker.NONE) }

    val startDatePickerState = rememberDatePickerState(initialSelectedDateMillis = startDateMillis)
    val startTimePickerState = rememberTimePickerState(initialHour = startHour, initialMinute = startMinute)
    val endDatePickerState = rememberDatePickerState(initialSelectedDateMillis = endDateMillis)
    val endTimePickerState = rememberTimePickerState(initialHour = endHour, initialMinute = endMinute)

    fun buildDateTime(epochMillis: Long, hour: Int, minute: Int): LocalDateTime {
        val date: LocalDate = Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault()).toLocalDate()
        return LocalDateTime.of(date, LocalTime.of(hour, minute))
    }

    LaunchedEffect(createState) {
        when (val state = createState) {
            is CreateSessionState.Success -> onBack()
            is CreateSessionState.Error -> {
                snackbarHostState.showSnackbar(state.message)
                viewModel.resetCreateState()
            }
            else -> Unit
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("New Session") },
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = !isLoading) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Title
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 200) title = it },
                label = { Text("Session title") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                enabled = !isLoading,
                supportingText = { Text("${title.length} / 200") },
                modifier = Modifier.fillMaxWidth()
            )

            // Start date/time
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Start", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { activePicker = ActivePicker.START_DATE },
                        enabled = !isLoading,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.DateRange, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(buildDateTime(startDateMillis, startHour, startMinute)
                            .format(DateTimeFormatter.ofPattern("dd MMM yyyy")))
                    }
                    OutlinedButton(
                        onClick = { activePicker = ActivePicker.START_TIME },
                        enabled = !isLoading,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Schedule, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(buildDateTime(startDateMillis, startHour, startMinute)
                            .format(DateTimeFormatter.ofPattern("HH:mm")))
                    }
                }
            }

            // End date/time
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("End", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { activePicker = ActivePicker.END_DATE },
                        enabled = !isLoading,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.DateRange, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(buildDateTime(endDateMillis, endHour, endMinute)
                            .format(DateTimeFormatter.ofPattern("dd MMM yyyy")))
                    }
                    OutlinedButton(
                        onClick = { activePicker = ActivePicker.END_TIME },
                        enabled = !isLoading,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Schedule, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(buildDateTime(endDateMillis, endHour, endMinute)
                            .format(DateTimeFormatter.ofPattern("HH:mm")))
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = {
                    viewModel.createSession(
                        email = email,
                        title = title.trim(),
                        startDate = buildDateTime(startDateMillis, startHour, startMinute)
                            .format(apiFormatter),
                        endDate = buildDateTime(endDateMillis, endHour, endMinute)
                            .format(apiFormatter)
                    )
                },
                enabled = title.isNotBlank() && !isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Create Session")
                }
            }
        }
    }

    // Date/time picker dialogs
    when (activePicker) {
        ActivePicker.START_DATE -> DatePickerDialog(
            onDismissRequest = { activePicker = ActivePicker.NONE },
            confirmButton = {
                TextButton(onClick = {
                    startDatePickerState.selectedDateMillis?.let { startDateMillis = it }
                    activePicker = ActivePicker.NONE
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { activePicker = ActivePicker.NONE }) { Text("Cancel") }
            }
        ) { DatePicker(state = startDatePickerState) }

        ActivePicker.START_TIME -> Dialog(onDismissRequest = { activePicker = ActivePicker.NONE }) {
            Surface(shape = MaterialTheme.shapes.extraLarge, tonalElevation = 6.dp) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text("Select start time", style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(bottom = 20.dp))
                    TimePicker(state = startTimePickerState)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { activePicker = ActivePicker.NONE }) { Text("Cancel") }
                        TextButton(onClick = {
                            startHour = startTimePickerState.hour
                            startMinute = startTimePickerState.minute
                            activePicker = ActivePicker.NONE
                        }) { Text("OK") }
                    }
                }
            }
        }

        ActivePicker.END_DATE -> DatePickerDialog(
            onDismissRequest = { activePicker = ActivePicker.NONE },
            confirmButton = {
                TextButton(onClick = {
                    endDatePickerState.selectedDateMillis?.let { endDateMillis = it }
                    activePicker = ActivePicker.NONE
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { activePicker = ActivePicker.NONE }) { Text("Cancel") }
            }
        ) { DatePicker(state = endDatePickerState) }

        ActivePicker.END_TIME -> Dialog(onDismissRequest = { activePicker = ActivePicker.NONE }) {
            Surface(shape = MaterialTheme.shapes.extraLarge, tonalElevation = 6.dp) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text("Select end time", style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(bottom = 20.dp))
                    TimePicker(state = endTimePickerState)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { activePicker = ActivePicker.NONE }) { Text("Cancel") }
                        TextButton(onClick = {
                            endHour = endTimePickerState.hour
                            endMinute = endTimePickerState.minute
                            activePicker = ActivePicker.NONE
                        }) { Text("OK") }
                    }
                }
            }
        }

        ActivePicker.NONE -> Unit
    }
}
