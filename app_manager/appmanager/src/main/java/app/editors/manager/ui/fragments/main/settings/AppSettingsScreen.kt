package app.editors.manager.ui.fragments.main.settings

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import app.editors.manager.ui.compose.compact.*
import app.editors.manager.ui.views.custom.CompactColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import app.editors.manager.R
import app.editors.manager.app.App
import app.editors.manager.ui.compose.locale.AppLocalePickerScreen
import app.editors.manager.ui.compose.passcode.PasscodeMainScreen
import app.editors.manager.viewModels.main.AppSettingsState
import app.editors.manager.viewModels.main.AppSettingsViewModel
import app.editors.manager.viewModels.main.PasscodeViewModel
import lib.compose.ui.screens.HelpAndFeedbackScreen
import lib.compose.ui.theme.ManagerTheme
import lib.compose.ui.views.AppArrowItem
import lib.compose.ui.views.AppHeaderItem
import lib.compose.ui.views.AppScaffold
import lib.compose.ui.views.AppSwitchItem
import lib.toolkit.base.managers.utils.ActivitiesUtils
import lib.toolkit.base.managers.utils.StringUtils
import lib.toolkit.base.managers.utils.UiUtils
import lib.toolkit.base.managers.utils.capitalize


sealed class AppSettingsScreen(val route: String) {
    data object Main : AppSettingsScreen("main")
    data object Theme : AppSettingsScreen("theme")
    data object Passcode : AppSettingsScreen("passcode")
    data object LocalePicker : AppSettingsScreen("locale")
    data object Fonts : AppSettingsScreen("fonts")
    data object HelpAndFeedback : AppSettingsScreen("help-and-feedback")
    data object About : AppSettingsScreen("about")
}

private data class ClearCacheMessage(
    val title: String?,
    val message: String
) {

    companion object {

        fun get(context: Context): ClearCacheMessage {
            val string = context.getString(R.string.dialog_clear_cache)
            return try {
                val (title, message) = string.split("\n")
                ClearCacheMessage(title, message)
            } catch (_: Exception) {
                ClearCacheMessage(null, string)
            }
        }
    }
}

private fun getThemeString(mode: Int) = when (mode) {
    AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM -> R.string.app_settings_follow_the_system
    AppCompatDelegate.MODE_NIGHT_NO -> R.string.app_settings_light_theme
    AppCompatDelegate.MODE_NIGHT_YES -> R.string.app_settings_dark_theme
    else -> null
}

@Composable
fun AppSettingsScreenHost(
    modifier: Modifier = Modifier,
    viewModel: AppSettingsViewModel,
    navController: NavHostController,
    passcodeViewModel: PasscodeViewModel,
    onShowClearMenuItem: (Boolean) -> Unit,
    onShowWhatsNew: () -> Unit
) {
    val settingsState = viewModel.settingsState.collectAsState()
    val context = LocalContext.current

    AppScaffold {
        NavHost(navController = navController, startDestination = AppSettingsScreen.Main.route) {
            composable(AppSettingsScreen.Main.route) {
                AppSettingsScreen(
                    settingsState = settingsState.value,
                    onWifiState = viewModel::setWifiState,
                    onScreenOnState = viewModel::setScreenOnState,
                    onCacheClear = viewModel::clearCache,
                    onThemeClick = { navController.navigate(AppSettingsScreen.Theme.route) },
                    onPasscodeClick = { navController.navigate(AppSettingsScreen.Passcode.route) },
                    onLocaleClick = { navController.navigate(AppSettingsScreen.LocalePicker.route) },
                    onFontsClick = { navController.navigate(AppSettingsScreen.Fonts.route) },
                    onAboutClick = { navController.navigate(AppSettingsScreen.About.route) },
                    onHelpAndFeedbackClick = { navController.navigate(AppSettingsScreen.HelpAndFeedback.route) }
                )
            }
            composable(AppSettingsScreen.Theme.route) {
                AppSettingsThemeScreen(
                    currentTheme = settingsState.value.themeMode,
                    onSetTheme = viewModel::setThemeMode
                )
            }
            composable(AppSettingsScreen.Passcode.route) {
                PasscodeMainScreen(
                    viewModel = passcodeViewModel,
                    enterPasscodeKey = false,
                    onBackClick = navController::popBackStack,
                    onSuccess = navController::popBackStack
                )
            }
            composable(AppSettingsScreen.LocalePicker.route) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    with(App.getApp().appComponent.appLocaleHelper) {
                        AppLocalePickerScreen(
                            locales = locales,
                            current = currentLocale,
                            onBackListener = navController::popBackStack,
                            onChangeLocale = ::changeLocale
                        )
                    }
                }
            }
            composable(AppSettingsScreen.Fonts.route) {
                LaunchedEffect(settingsState.value.fonts.size) {
                    onShowClearMenuItem(settingsState.value.fonts.isNotEmpty())
                }

                AppSettingsFontsScreen(
                    fonts = settingsState.value.fonts,
                ) { font ->
                    UiUtils.showQuestionDialog(
                        context = context,
                        title = context.getString(R.string.dialogs_question_delete_font),
                        description = context.resources.getQuantityString(
                            R.plurals.dialogs_question_message_delete,
                            1
                        ),
                        acceptListener = { viewModel.deleteFont(font) }
                    )
                }
            }
            composable(AppSettingsScreen.About.route) {
                AboutScreen(
                    onShowBrowser = { url ->
                        ActivitiesUtils.showBrowser(
                            context = context,
                            url = context.getString(url)
                        )
                    },
                    onDeveloperModeTrigger = {
                        viewModel.toggleDeveloperMode()
                    },
                    viewModel = viewModel
                )
            }
            composable(AppSettingsScreen.HelpAndFeedback.route) {
                HelpAndFeedbackScreen {
                    AppArrowItem(
                        title = R.string.whats_new_title,
                        dividerVisible = false,
                        onClick = onShowWhatsNew
                    )
                }
            }
        }
    }
}

@Composable
private fun AppSettingsScreen(
    settingsState: AppSettingsState,
    onThemeClick: () -> Unit,
    onPasscodeClick: () -> Unit,
    onLocaleClick: () -> Unit,
    onWifiState: (Boolean) -> Unit,
    onScreenOnState: (Boolean) -> Unit,
    onCacheClear: () -> Unit,
    onFontsClick: () -> Unit,
    onHelpAndFeedbackClick: () -> Unit,
    onAboutClick: () -> Unit,
) = CompactMaterial {
    val context = LocalContext.current

    val theme = when (settingsState.themeMode) {
        AppCompatDelegate.MODE_NIGHT_NO -> R.string.compact_theme_light
        AppCompatDelegate.MODE_NIGHT_YES -> R.string.compact_theme_dark
        else -> R.string.compact_theme_system
    }
    val language = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val selected = context.getSystemService(LocaleManager::class.java).applicationLocales.get(0)
        selected?.displayLanguage?.replaceFirstChar { it.uppercase() } ?: stringResource(R.string.compact_indonesian)
    } else stringResource(R.string.compact_indonesian)
    Surface(color = colorResource(R.color.compact_background), modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp)) {
            CompactHeading(R.string.compact_settings, R.string.compact_settings_desc)
            CompactGroup(R.string.compact_appearance) {
                CompactRow(R.drawable.ic_compact_sun, R.string.compact_theme, stringResource(theme), onClick = onThemeClick)
                CompactDivider()
                CompactRow(R.drawable.ic_compact_palette, R.string.compact_dynamic,
                    stringResource(CompactColors.label(context)), onClick = { CompactColors.choose(context) })
                CompactDivider()
                CompactRow(R.drawable.ic_compact_globe, R.string.compact_language, language,
                    onClick = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) onLocaleClick else null)
            }
            CompactGroup(R.string.compact_preferences) {
                CompactRow(R.drawable.ic_compact_phone, R.string.compact_keep_screen, stringResource(R.string.compact_keep_screen_desc),
                    trailing = { Switch(checked = settingsState.keepScreenOn, onCheckedChange = onScreenOnState,
                        colors = SwitchDefaults.colors(checkedTrackColor = compactAccent(), uncheckedBorderColor = colorResource(R.color.compact_secondary_text))) })
                CompactDivider()
                CompactRow(R.drawable.ic_compact_document, R.string.compact_font, stringResource(R.string.compact_font_desc), onClick = onFontsClick)
                CompactDivider()
                CompactRow(R.drawable.ic_compact_trash, R.string.compact_clear_cache,
                    StringUtils.getFormattedSize(context, settingsState.cache),
                    onClick = if (settingsState.cache > 0) ({
                        with(ClearCacheMessage.get(context)) {
                            UiUtils.showQuestionDialog(context, title = title.orEmpty(), description = message, acceptListener = onCacheClear)
                        }
                    }) else null)
            }
            CompactGroup(R.string.compact_security) {
                CompactRow(R.drawable.ic_compact_lock, R.string.compact_passcode, stringResource(R.string.compact_passcode_desc), onClick = onPasscodeClick)
            }
            CompactGroup(R.string.compact_application) {
                CompactRow(R.drawable.ic_compact_help, R.string.compact_help, onClick = onHelpAndFeedbackClick)
                CompactDivider()
                CompactRow(R.drawable.ic_compact_info, R.string.compact_about, stringResource(R.string.compact_about_desc), onClick = onAboutClick)
            }
        }
    }
}

@Preview
@Composable
private fun AppSettingsScreenPreview() {
    ManagerTheme {
        AppSettingsScreen(
            settingsState = AppSettingsState(
                cache = 100000L,
                themeMode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
                wifi = true,
                passcodeEnabled = true
            ),
            onThemeClick = {},
            onWifiState = {},
            onScreenOnState = {},
            onPasscodeClick = {},
            onLocaleClick = {},
            onHelpAndFeedbackClick = {},
            onAboutClick = {},
            onCacheClear = {},
            onFontsClick = {}
        )
    }
}
