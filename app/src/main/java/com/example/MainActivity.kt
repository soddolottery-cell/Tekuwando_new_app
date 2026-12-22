package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.auth.AuthState
import com.example.core.i18n.AcademyLanguage
import com.example.core.i18n.AcademyThemeMode
import com.example.core.i18n.LocalAcademyText
import com.example.ui.components.AcademyLogoBadge
import com.example.ui.components.AppUpdateDialog
import com.example.ui.navigation.AuthenticatedShell
import com.example.ui.screens.login.LoginScreen
import com.example.ui.screens.login.LoginViewModel
import com.example.ui.screens.onboarding.OnboardingScreen
import com.example.ui.screens.onboarding.PasswordRecoveryScreen
import com.example.ui.screens.onboarding.PasswordRecoveryViewModel
import com.example.ui.screens.onboarding.StudentSelfRegisterScreen
import com.example.ui.screens.onboarding.StudentSelfRegisterViewModel
import com.example.ui.theme.BirukTaekwondoTheme
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite

private enum class UnauthScreen {
    ONBOARDING,
    LOGIN,
    SELF_REGISTER,
    PASSWORD_RECOVERY
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(NavyDeep.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(NavyDeep.toArgb())
        )
        val appContainer = (application as BirukTaekwondoApp).container

        setContent {
            val languageCode by appContainer.sessionManager.languageCode.collectAsStateWithLifecycle()
            val themeModeCode by appContainer.sessionManager.themeMode.collectAsStateWithLifecycle()
            val onboardingCompleted by appContainer.sessionManager.onboardingCompleted.collectAsStateWithLifecycle()
            val language = AcademyLanguage.fromCode(languageCode)
            val isDark = when (AcademyThemeMode.fromCode(themeModeCode)) {
                AcademyThemeMode.SYSTEM -> isSystemInDarkTheme()
                AcademyThemeMode.LIGHT -> false
                AcademyThemeMode.DARK -> true
            }
            val scope = rememberCoroutineScope()

            BirukTaekwondoTheme(language = language, darkTheme = isDark) {
                androidx.compose.runtime.SideEffect {
                    val transparent = android.graphics.Color.TRANSPARENT
                    val barStyle = if (isDark) {
                        SystemBarStyle.dark(transparent)
                    } else {
                        SystemBarStyle.light(transparent, transparent)
                    }
                    enableEdgeToEdge(
                        statusBarStyle = barStyle,
                        navigationBarStyle = barStyle
                    )
                }
                val authState by appContainer.sessionManager.authState.collectAsStateWithLifecycle()

                AnimatedContent(
                    targetState = authState,
                    contentKey = { state ->
                        when (state) {
                            is AuthState.Restoring -> "restoring"
                            is AuthState.Unauthenticated -> "unauth"
                            is AuthState.Authenticated -> "auth_${state.session.studentId}_${state.session.resolvedRole()}"
                        }
                    },
                    transitionSpec = {
                        (fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                            scaleIn(initialScale = 0.98f, animationSpec = tween(260, easing = FastOutSlowInEasing)))
                            .togetherWith(fadeOut(tween(180, easing = FastOutSlowInEasing)))
                    },
                    label = "auth_state_transition"
                ) { state ->
                    when (state) {
                        is AuthState.Restoring -> {
                            BrandedSplashScreen()
                        }

                        is AuthState.Unauthenticated -> {
                            var currentScreen by remember(onboardingCompleted) {
                                mutableStateOf(
                                    if (onboardingCompleted) UnauthScreen.LOGIN else UnauthScreen.ONBOARDING
                                )
                            }
                            AnimatedContent(
                                targetState = currentScreen,
                                transitionSpec = {
                                    val isForward = targetState.ordinal >= initialState.ordinal
                                    if (isForward) {
                                        (fadeIn(tween(250, easing = FastOutSlowInEasing)) +
                                            slideInHorizontally(tween(250, easing = FastOutSlowInEasing)) { it / 16 })
                                            .togetherWith(
                                                fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                                                    slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -it / 24 }
                                            )
                                    } else {
                                        (fadeIn(tween(250, easing = FastOutSlowInEasing)) +
                                            slideInHorizontally(tween(250, easing = FastOutSlowInEasing)) { -it / 16 })
                                            .togetherWith(
                                                fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                                                    slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { it / 24 }
                                            )
                                    }
                                },
                                label = "unauth_screen_transition"
                            ) { screen ->
                                when (screen) {
                                    UnauthScreen.ONBOARDING -> {
                                        OnboardingScreen(
                                            onCompleteToLogin = {
                                                scope.launch { appContainer.sessionManager.setOnboardingCompleted(true) }
                                                currentScreen = UnauthScreen.LOGIN
                                            },
                                            onOpenSelfRegister = {
                                                scope.launch { appContainer.sessionManager.setOnboardingCompleted(true) }
                                                currentScreen = UnauthScreen.SELF_REGISTER
                                            },
                                            onToggleLanguage = {
                                                scope.launch { appContainer.sessionManager.setLanguageCode(language.next().code) }
                                            },
                                        )
                                    }

                                    UnauthScreen.LOGIN -> {
                                        val loginViewModel: LoginViewModel = viewModel(
                                            factory = LoginViewModel.Factory(appContainer.repository)
                                        )
                                        LoginScreen(
                                            viewModel = loginViewModel,
                                            sessionBannerMessage = state.bannerMessage,
                                            onClearSessionBanner = { appContainer.sessionManager.clearBannerMessage() },
                                            onOpenOnboarding = { currentScreen = UnauthScreen.ONBOARDING },
                                            onOpenSelfRegister = { currentScreen = UnauthScreen.SELF_REGISTER },
                                            onOpenPasswordRecovery = { currentScreen = UnauthScreen.PASSWORD_RECOVERY },
                                            onToggleLanguage = {
                                                scope.launch { appContainer.sessionManager.setLanguageCode(language.next().code) }
                                            },
                                            onSelectLanguage = { selected ->
                                                scope.launch { appContainer.sessionManager.setLanguageCode(selected.code) }
                                            }
                                        )
                                    }

                                    UnauthScreen.SELF_REGISTER -> {
                                        val vm: StudentSelfRegisterViewModel = viewModel(
                                            factory = StudentSelfRegisterViewModel.Factory(appContainer.repository)
                                        )
                                        StudentSelfRegisterScreen(
                                            viewModel = vm,
                                            onBack = { currentScreen = UnauthScreen.LOGIN }
                                        )
                                    }

                                    UnauthScreen.PASSWORD_RECOVERY -> {
                                        val vm: PasswordRecoveryViewModel = viewModel(
                                            factory = PasswordRecoveryViewModel.Factory(appContainer.repository)
                                        )
                                        PasswordRecoveryScreen(
                                            viewModel = vm,
                                            onBack = { currentScreen = UnauthScreen.LOGIN }
                                        )
                                    }
                                }
                            }
                        }

                        is AuthState.Authenticated -> {
                            AuthenticatedShell(
                                appContainer = appContainer,
                                session = state.session
                            )
                        }
                    }
                }
                AppUpdateDialog()
            }
        }
    }
}

@Composable
fun BrandedSplashScreen(modifier: Modifier = Modifier) {
    val logoScale = remember { Animatable(0.86f) }
    val contentAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch {
            contentAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
            )
        }
    }

    val text = LocalAcademyText.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NavyDeep)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(GoldPrimary.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.44f),
                        radius = size.minDimension * 0.55f
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.44f),
                    radius = size.minDimension * 0.55f
                )
            }
            .testTag("branded_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 32.dp, vertical = 24.dp)
                .alpha(contentAlpha.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = NavyDeep,
                border = BorderStroke(1.5.dp, GoldPrimary.copy(alpha = 0.55f)),
                modifier = Modifier
                    .size(112.dp)
                    .graphicsLayer {
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AcademyLogoBadge(size = 94.dp)
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = text.academyTitle,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                ),
                color = PureWhite,
                textAlign = TextAlign.Center
            )
            Text(
                text = text.tagline,
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 0.8.sp),
                color = GoldBright,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            CircularProgressIndicator(
                color = GoldPrimary,
                trackColor = GoldPrimary.copy(alpha = 0.18f),
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}
