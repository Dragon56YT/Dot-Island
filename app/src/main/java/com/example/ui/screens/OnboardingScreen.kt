package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.Lifecycle
import com.example.R
import com.example.core.system.PermissionStatusSnapshot
import com.example.core.system.PermissionsChecker
import com.example.ui.components.NothingCard
import com.example.ui.island.DotIslandMotion
import com.example.ui.island.DotMatrixGridBackdrop
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.LocalIslandAccent
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingCharcoal
import com.example.ui.theme.NothingEmerald
import com.example.ui.theme.NothingGray
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingRed
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite

@Composable
fun OnboardingScreen(
    permissions: PermissionStatusSnapshot,
    onRefreshPermissions: () -> Unit,
    onComplete: (enableImmediately: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val accent = LocalIslandAccent.current
    val reducedMotion = DotIslandMotion.rememberReducedMotion()
    var step by remember { mutableIntStateOf(0) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        onRefreshPermissions()
    }

    val postNotifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { onRefreshPermissions() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NothingObsidian),
        contentAlignment = Alignment.TopCenter,
    ) {
        DotMatrixGridBackdrop(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "DOT ISLAND // OS 5.0",
                        style = MaterialTheme.typography.labelLarge.copy(color = accent),
                    )
                    Text(
                        text = "0${step + 1}/02",
                        style = MaterialTheme.typography.labelLarge.copy(color = NothingGrayLight),
                    )
                }

                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        if (reducedMotion) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            androidx.compose.animation.fadeIn() togetherWith androidx.compose.animation.fadeOut()
                        }
                    },
                    label = "onboarding_step",
                ) { currentStep ->
                    if (currentStep == 0) {
                        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                border = BorderStroke(1.dp, NothingBorder),
                                color = NothingCharcoal,
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_onboarding_hero),
                                    contentDescription = stringResource(R.string.cd_onboarding_hero),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(210.dp),
                                    contentScale = ContentScale.Crop,
                                )
                            }

                            Text(
                                text = "DOT ISLAND",
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontFamily = DotoFontFamily,
                                    color = NothingWhite,
                                    fontSize = 38.sp,
                                ),
                            )
                            Text(
                                text = "Una cápsula dinámica diseñada para integrarse con la cámara frontal de Nothing Phone (3a) y sincronizarse con los LEDs Glyph. Música, llamadas, Live Activities, temporizadores y avisos con precisión dot-matrix.",
                                style = MaterialTheme.typography.bodyLarge.copy(color = NothingGrayLight),
                            )

                            NothingCard {
                                FeatureBullet("01", "Integración nativa", "Lee sesiones multimedia, notificaciones, batería y Bluetooth en tiempo real y 100% local.")
                                FeatureBullet("02", "4 estados continuos", "Compacta, expansión automática, controles táctiles y panel completo mediante física spring.")
                                FeatureBullet("03", "Sin servidores ni cuentas", "Toda la telemetría se procesa en tu teléfono con almacenamiento local DataStore.")
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text(
                                text = "PERMISOS DEL SISTEMA",
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontFamily = DotoFontFamily,
                                    color = NothingWhite,
                                ),
                            )
                            Text(
                                text = "Para flotar sobre tus aplicaciones y detectar música o avisos automáticamente, concede estos accesos en Android.",
                                style = MaterialTheme.typography.bodyMedium.copy(color = NothingGrayLight),
                            )

                            NothingCard(
                                containerColor = NothingSurfaceElevated,
                                borderColor = accent.copy(alpha = 0.6f),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = accent)
                                    Text(
                                        text = "¿Bloqueo de permisos restringidos?",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = NothingWhite,
                                    )
                                }
                                Text(
                                    text = "Si instalas por APK y Android bloquea Accesibilidad o Notificaciones:\n1. En el cajón de apps, mantén pulsado Dot Island.\n2. Pulsa Info (ⓘ) → tres puntos (⋮) arriba a la derecha.\n3. Selecciona «Permitir ajustes restringidos».",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NothingGrayLight,
                                )
                                OutlinedButton(
                                    onClick = { context.startActivity(PermissionsChecker.appDetailsSettingsIntent(context)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                                ) {
                                    Text("Abrir Info de la app (ⓘ)", color = NothingWhite)
                                }
                            }

                            OnboardingPermissionTile(
                                title = "Sobre barra de estado (Recomendado)",
                                description = "Permite tocar la cápsula sobre la cámara frontal sin que la barra de estado intercepte los gestos. No lee la pantalla.",
                                granted = permissions.accessibilityGranted,
                                icon = Icons.Rounded.AccessibilityNew,
                                onClick = { context.startActivity(PermissionsChecker.accessibilitySettingsIntent()) },
                            )

                            OnboardingPermissionTile(
                                title = "Superposición estándar (alternativa)",
                                description = "Alternativa clásica si prefieres situar la isla debajo de la barra de estado.",
                                granted = permissions.overlayGranted,
                                icon = Icons.Rounded.Layers,
                                onClick = { context.startActivity(PermissionsChecker.overlaySettingsIntent(context)) },
                            )

                            OnboardingPermissionTile(
                                title = "Acceso a notificaciones",
                                description = "Permite leer avisos, llamadas, navegación y sesiones multimedia.",
                                granted = permissions.notificationListenerGranted,
                                icon = Icons.Rounded.NotificationsActive,
                                onClick = { context.startActivity(PermissionsChecker.notificationListenerSettingsIntent()) },
                            )

                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                OnboardingPermissionTile(
                                    title = "Notificación del servicio",
                                    description = "Mantiene el servicio de Dot Island estable en segundo plano.",
                                    granted = permissions.postNotificationsGranted,
                                    icon = Icons.Rounded.NotificationsActive,
                                    onClick = { postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(top = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (step == 0) {
                    Button(
                        onClick = { step = 1 },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("onboarding_next_button"),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = if (accent == NothingWhite) NothingObsidian else NothingWhite,
                        ),
                    ) {
                        Text("Configurar Dot Island", fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.size(8.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                    }
                } else {
                    Button(
                        onClick = { onComplete(permissions.anyOverlayReady) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("onboarding_finish_button"),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (permissions.corePermissionsReady) accent else NothingWhite,
                            contentColor = if (permissions.corePermissionsReady && accent != NothingWhite) NothingWhite else NothingObsidian,
                        ),
                    ) {
                        Text(
                            text = if (permissions.anyOverlayReady) "Activar e iniciar" else "Continuar al panel",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    TextButton(
                        onClick = { onComplete(false) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Configurar permisos más tarde", color = NothingGrayLight)
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureBullet(index: String, title: String, body: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = index,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = DotoFontFamily,
                color = NothingRed,
            ),
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = NothingWhite)
            Text(body, style = MaterialTheme.typography.bodySmall, color = NothingGrayLight)
        }
    }
}

@Composable
private fun OnboardingPermissionTile(
    title: String,
    description: String,
    granted: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    NothingCard(
        containerColor = if (granted) NothingCharcoal else NothingSurfaceElevated,
        borderColor = if (granted) NothingEmerald.copy(alpha = 0.6f) else NothingBorder,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (granted) NothingEmerald.copy(alpha = 0.16f) else NothingCharcoal),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (granted) NothingEmerald else NothingWhite,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                Text(description, style = MaterialTheme.typography.bodySmall, color = NothingGrayLight)
            }
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (granted) "Concedido" else "Pendiente",
                tint = if (granted) NothingEmerald else NothingGray,
            )
        }
        if (!granted) {
            OutlinedButton(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, NothingWhite.copy(alpha = 0.35f)),
            ) {
                Text("Conceder acceso", color = NothingWhite)
            }
        }
    }
}
