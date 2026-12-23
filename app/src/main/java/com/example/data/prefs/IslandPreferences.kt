package com.example.data.prefs

import com.example.domain.model.IslandEventCategory
import com.example.ui.i18n.AppLanguage

enum class AnimationProfile(
    val label: String,
    val subtitle: String,
    val dampingRatio: Float,
    val stiffness: Float,
) {
    BALANCED(
        label = "Balanced",
        subtitle = "Fast, crisp spring physics tuned for Nothing OS",
        dampingRatio = 0.78f,
        stiffness = 460f,
    ),
    SMOOTH(
        label = "Smooth",
        subtitle = "Gentle organic glide with minimal bounce",
        dampingRatio = 0.88f,
        stiffness = 320f,
    ),
    ULTRA(
        label = "Ultra",
        subtitle = "Expressive elastic springs, dot-matrix halos, and liquid drop",
        dampingRatio = 0.68f,
        stiffness = 390f,
    );

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            BALANCED -> "Equilibrado"
            SMOOTH -> "Suave"
            ULTRA -> "Ultra"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            BALANCED -> "Equilibrado"
            SMOOTH -> "Suave"
            ULTRA -> "Ultra"
        }
        AppLanguage.FRENCH -> when (this) {
            BALANCED -> "Équilibré"
            SMOOTH -> "Fluide"
            ULTRA -> "Ultra"
        }
        AppLanguage.GERMAN -> when (this) {
            BALANCED -> "Ausgewogen"
            SMOOTH -> "Sanft"
            ULTRA -> "Ultra"
        }
        AppLanguage.ITALIAN -> when (this) {
            BALANCED -> "Bilanciato"
            SMOOTH -> "Fluido"
            ULTRA -> "Ultra"
        }
    }

    fun subtitle(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> subtitle
        AppLanguage.SPANISH -> when (this) {
            BALANCED -> "Respuesta rápida y precisa estilo Nothing OS"
            SMOOTH -> "Desplazamiento orgánico suave sin rebote marcado"
            ULTRA -> "Física elástica avanzada, halos dot-matrix y gota líquida"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            BALANCED -> "Física de mola rápida e precisa estilo Nothing OS"
            SMOOTH -> "Deslizamento orgânico suave com mínimo repique"
            ULTRA -> "Física elástica expressiva, halos dot-matrix e gota líquida"
        }
        AppLanguage.FRENCH -> when (this) {
            BALANCED -> "Physique à ressort rapide et nette pour Nothing OS"
            SMOOTH -> "Glissement organique doux avec rebond minimal"
            ULTRA -> "Ressorts élastiques expressifs, halos dot-matrix et goutte liquide"
        }
        AppLanguage.GERMAN -> when (this) {
            BALANCED -> "Schnelle, präzise Federphysik für Nothing OS"
            SMOOTH -> "Sanftes organisches Gleiten mit minimalem Nachfedern"
            ULTRA -> "Ausdrucksstarke Elastik-Physik, Dot-Matrix-Halos & Flüssigkeit"
        }
        AppLanguage.ITALIAN -> when (this) {
            BALANCED -> "Fisica elastica rapida e precisa per Nothing OS"
            SMOOTH -> "Scorrimento organico fluido con rimbalzo minimo"
            ULTRA -> "Molle elastiche espressive, aloni dot-matrix e goccia fluida"
        }
    }
}

enum class CapsuleDensity(
    val label: String,
    val scaleFactor: Float,
) {
    MINI("Mini", 0.86f),
    STANDARD("Standard", 1.0f),
    XL("XL", 1.15f);

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            MINI -> "Mini"
            STANDARD -> "Estándar"
            XL -> "XL"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            MINI -> "Mini"
            STANDARD -> "Padrão"
            XL -> "XL"
        }
        AppLanguage.FRENCH -> when (this) {
            MINI -> "Mini"
            STANDARD -> "Standard"
            XL -> "XL"
        }
        AppLanguage.GERMAN -> when (this) {
            MINI -> "Mini"
            STANDARD -> "Standard"
            XL -> "XL"
        }
        AppLanguage.ITALIAN -> when (this) {
            MINI -> "Mini"
            STANDARD -> "Standard"
            XL -> "XL"
        }
    }
}

enum class VisualizerStyle(
    val label: String,
    val description: String,
) {
    CLASSIC_FFT(
        "Classic Bars",
        "Sharp vertical equalizer bars reacting to live playback energy",
    ),
    DOT_MATRIX_EQ(
        "Dot Matrix EQ",
        "Pixelated Nothing-style LED dot grid visualizer",
    ),
    CAPSULE_PULSE_GLOW(
        "Contour Pulse",
        "Minimal spectrum paired with a luminous capsule perimeter glow",
    );

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            CLASSIC_FFT -> "Barras clásicas"
            DOT_MATRIX_EQ -> "Matriz de puntos"
            CAPSULE_PULSE_GLOW -> "Pulso en contorno"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            CLASSIC_FFT -> "Barras clássicas"
            DOT_MATRIX_EQ -> "Matriz de pontos"
            CAPSULE_PULSE_GLOW -> "Pulso no contorno"
        }
        AppLanguage.FRENCH -> when (this) {
            CLASSIC_FFT -> "Barres classiques"
            DOT_MATRIX_EQ -> "Matrice à points"
            CAPSULE_PULSE_GLOW -> "Halo de contour"
        }
        AppLanguage.GERMAN -> when (this) {
            CLASSIC_FFT -> "Klassische Balken"
            DOT_MATRIX_EQ -> "Punktmatrix-EQ"
            CAPSULE_PULSE_GLOW -> "Kontur-Puls"
        }
        AppLanguage.ITALIAN -> when (this) {
            CLASSIC_FFT -> "Barre classiche"
            DOT_MATRIX_EQ -> "Matrice a punti"
            CAPSULE_PULSE_GLOW -> "Impulso contorno"
        }
    }

    fun description(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> description
        AppLanguage.SPANISH -> when (this) {
            CLASSIC_FFT -> "Barras verticales nítidas sincronizadas con el ritmo real"
            DOT_MATRIX_EQ -> "Cuadrícula de píxeles LED estilo Nothing para el ecualizador"
            CAPSULE_PULSE_GLOW -> "Espectro minimalista con pulso luminoso alrededor del borde"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            CLASSIC_FFT -> "Barras verticais nítidas sincronizadas com o áudio"
            DOT_MATRIX_EQ -> "Grade de pixels LED estilo Nothing para o equalizador"
            CAPSULE_PULSE_GLOW -> "Espectro minimalista com pulso luminoso na borda"
        }
        AppLanguage.FRENCH -> when (this) {
            CLASSIC_FFT -> "Barres verticales nettes synchronisées sur l'énergie audio"
            DOT_MATRIX_EQ -> "Grille de pixels LED style Nothing pour l'égaliseur"
            CAPSULE_PULSE_GLOW -> "Spectre minimaliste avec halo lumineux sur le contour"
        }
        AppLanguage.GERMAN -> when (this) {
            CLASSIC_FFT -> "Klare vertikale Balken passend zur Musikenergie"
            DOT_MATRIX_EQ -> "Pixeliges Nothing-LED-Punktraster für den Equalizer"
            CAPSULE_PULSE_GLOW -> "Minimalistisches Spektrum mit sanftem Randleuchten"
        }
        AppLanguage.ITALIAN -> when (this) {
            CLASSIC_FFT -> "Barre verticali nitide sincronizzate col ritmo musicale"
            DOT_MATRIX_EQ -> "Griglia pixel LED stile Nothing per l'equalizzatore"
            CAPSULE_PULSE_GLOW -> "Spettro minimale con impulso luminoso sul bordo"
        }
    }
}

enum class LandscapeBehavior(
    val label: String,
    val description: String,
) {
    HIDE(
        "Hide",
        "Automatically hides the capsule in landscape mode",
    ),
    MOVE_SIDE_CUTOUT(
        "Side Cutout",
        "Moves the island beside the left or right camera cutout",
    ),
    STAY_TOP(
        "Stay on Top",
        "Keeps the island centered at the top even in landscape",
    );

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            HIDE -> "Ocultar"
            MOVE_SIDE_CUTOUT -> "Junto a cámara"
            STAY_TOP -> "Mantener arriba"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            HIDE -> "Ocultar"
            MOVE_SIDE_CUTOUT -> "Ao lado da câmera"
            STAY_TOP -> "Manter no topo"
        }
        AppLanguage.FRENCH -> when (this) {
            HIDE -> "Masquer"
            MOVE_SIDE_CUTOUT -> "Près de la caméra"
            STAY_TOP -> "Rester en haut"
        }
        AppLanguage.GERMAN -> when (this) {
            HIDE -> "Ausblenden"
            MOVE_SIDE_CUTOUT -> "Neben Kamera"
            STAY_TOP -> "Oben bleiben"
        }
        AppLanguage.ITALIAN -> when (this) {
            HIDE -> "Nascondi"
            MOVE_SIDE_CUTOUT -> "Accanto fotocamera"
            STAY_TOP -> "Resta in alto"
        }
    }

    fun description(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> description
        AppLanguage.SPANISH -> when (this) {
            HIDE -> "Oculta la cápsula automáticamente al girar a horizontal"
            MOVE_SIDE_CUTOUT -> "Mueve la isla al lateral izquierdo/derecho junto al recorte de cámara"
            STAY_TOP -> "Mantiene la isla centrada en la parte superior también en horizontal"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            HIDE -> "Oculta a cápsula automaticamente no modo paisagem"
            MOVE_SIDE_CUTOUT -> "Move a ilha para a lateral ao lado do recorte da câmera"
            STAY_TOP -> "Mantém a ilha centralizada no topo mesmo na horizontal"
        }
        AppLanguage.FRENCH -> when (this) {
            HIDE -> "Masque automatiquement la capsule en mode paysage"
            MOVE_SIDE_CUTOUT -> "Déplace l'île sur le côté près du poinçon caméra"
            STAY_TOP -> "Garde l'île centrée en haut même en mode paysage"
        }
        AppLanguage.GERMAN -> when (this) {
            HIDE -> "Blendet die Kapsel im Querformat automatisch aus"
            MOVE_SIDE_CUTOUT -> "Verschiebt die Insel seitlich neben das Kamera-Loch"
            STAY_TOP -> "Hält die Insel auch im Querformat oben zentriert"
        }
        AppLanguage.ITALIAN -> when (this) {
            HIDE -> "Nasconde automaticamente la capsula in modalità orizzontale"
            MOVE_SIDE_CUTOUT -> "Sposta l'isola lateralmente vicino al foro fotocamera"
            STAY_TOP -> "Mantiene l'isola centrata in alto anche in orizzontale"
        }
    }
}

enum class DismissSwipeBehavior(
    val label: String,
    val description: String,
) {
    DISMISS_BOTH(
        "Island + System",
        "Swiping away from the island also clears the Android notification",
    ),
    ISLAND_ONLY(
        "Island Only",
        "Dismisses the card inside Dot Island while keeping the system notification",
    ),
    SNOOZE_10M(
        "Snooze 10 min",
        "Snoozes the alert for 10 minutes so it returns later",
    );

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            DISMISS_BOTH -> "Isla + Sistema"
            ISLAND_ONLY -> "Solo Isla"
            SNOOZE_10M -> "Posponer 10 min"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            DISMISS_BOTH -> "Ilha + Sistema"
            ISLAND_ONLY -> "Apenas Ilha"
            SNOOZE_10M -> "Adiar 10 min"
        }
        AppLanguage.FRENCH -> when (this) {
            DISMISS_BOTH -> "Île + Système"
            ISLAND_ONLY -> "Île uniquement"
            SNOOZE_10M -> "Rappel 10 min"
        }
        AppLanguage.GERMAN -> when (this) {
            DISMISS_BOTH -> "Insel + System"
            ISLAND_ONLY -> "Nur Insel"
            SNOOZE_10M -> "10 Min. schlummern"
        }
        AppLanguage.ITALIAN -> when (this) {
            DISMISS_BOTH -> "Isola + Sistema"
            ISLAND_ONLY -> "Solo Isola"
            SNOOZE_10M -> "Posticipa 10 min"
        }
    }

    fun description(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> description
        AppLanguage.SPANISH -> when (this) {
            DISMISS_BOTH -> "Descartar desde la isla también limpia el aviso de Android"
            ISLAND_ONLY -> "Cierra la tarjeta en Dot Island manteniendo el aviso del sistema"
            SNOOZE_10M -> "Pospone el aviso 10 minutos para retomarlo más tarde"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            DISMISS_BOTH -> "Descartar da ilha também limpa a notificação do Android"
            ISLAND_ONLY -> "Fecha o cartão na Dot Island mantendo a notificação do sistema"
            SNOOZE_10M -> "Adia o alerta por 10 minutos para exibir novamente depois"
        }
        AppLanguage.FRENCH -> when (this) {
            DISMISS_BOTH -> "Ignorer depuis l'île efface aussi la notification Android"
            ISLAND_ONLY -> "Ferme la carte dans Dot Island en gardant la notification système"
            SNOOZE_10M -> "Met l'alerte en pause pendant 10 minutes"
        }
        AppLanguage.GERMAN -> when (this) {
            DISMISS_BOTH -> "Wischen entfernt auch die Android-Systembenachrichtigung"
            ISLAND_ONLY -> "Schließt die Karte in Dot Island, Systemmeldung bleibt erhalten"
            SNOOZE_10M -> "Erinnert in 10 Minuten erneut an diese Meldung"
        }
        AppLanguage.ITALIAN -> when (this) {
            DISMISS_BOTH -> "Chiudere dall'isola rimuove anche la notifica Android"
            ISLAND_ONLY -> "Chiude la scheda in Dot Island mantenendo la notifica di sistema"
            SNOOZE_10M -> "Posticipa l'avviso di 10 minuti"
        }
    }
}

enum class NothingThemePreset(
    val id: String,
    val label: String,
    val description: String,
    val accentColorId: String,
    val transparencyAlpha: Float,
    val cornerRadiusDp: Float,
    val density: CapsuleDensity,
    val showCameraCutoutHole: Boolean,
    val enableLiquidMetaball: Boolean,
) {
    NOTHING_PURE(
        id = "nothing_pure",
        label = "Phone (3a) Pure",
        description = "Pure OLED black, Nothing Red accent, and exact punch-hole cutout",
        accentColorId = "nothing_red",
        transparencyAlpha = 0.94f,
        cornerRadiusDp = 24f,
        density = CapsuleDensity.STANDARD,
        showCameraCutoutHole = true,
        enableLiquidMetaball = true,
    ),
    MONOCHROME_PAPER(
        id = "stealth",
        label = "Monochrome Paper",
        description = "Compact high-contrast monochrome minimalism",
        accentColorId = "pure_white",
        transparencyAlpha = 0.98f,
        cornerRadiusDp = 22f,
        density = CapsuleDensity.MINI,
        showCameraCutoutHole = false,
        enableLiquidMetaball = false,
    ),
    FROSTED_GLASS(
        id = "glass",
        label = "Frosted Glass",
        description = "Translucent XL capsule with native blur and liquid fusion",
        accentColorId = "nothing_red",
        transparencyAlpha = 0.80f,
        cornerRadiusDp = 26f,
        density = CapsuleDensity.XL,
        showCameraCutoutHole = true,
        enableLiquidMetaball = true,
    ),
    MATRIX_CYBER(
        id = "cyber",
        label = "Matrix Cyber",
        description = "Electric cyan aesthetic with sharp technical corners",
        accentColorId = "matrix_cyan",
        transparencyAlpha = 0.90f,
        cornerRadiusDp = 18f,
        density = CapsuleDensity.STANDARD,
        showCameraCutoutHole = true,
        enableLiquidMetaball = true,
    ),
    AMBER_OLED(
        id = "amber",
        label = "Amber OLED",
        description = "Warm night-friendly Glyph amber with crisp legibility",
        accentColorId = "signal_amber",
        transparencyAlpha = 0.93f,
        cornerRadiusDp = 24f,
        density = CapsuleDensity.STANDARD,
        showCameraCutoutHole = true,
        enableLiquidMetaball = true,
    );

    fun description(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> description
        AppLanguage.SPANISH -> when (this) {
            NOTHING_PURE -> "Negro OLED puro, acento Nothing Red y recorte físico exacto"
            MONOCHROME_PAPER -> "Minimalismo monocromo compacto de alto contraste"
            FROSTED_GLASS -> "Cápsula XL translúcida con blur nativo y fusión líquida"
            MATRIX_CYBER -> "Estética cian eléctrica con esquinas técnicas marcadas"
            AMBER_OLED -> "Ámbar cálido estilo Glyph nocturno con alta legibilidad"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            NOTHING_PURE -> "Preto OLED puro, destaque Nothing Red e recorte físico exato"
            MONOCHROME_PAPER -> "Minimalismo monocromático compacto de alto contraste"
            FROSTED_GLASS -> "Cápsula XL translúcida com desfoque nativo e fusão líquida"
            MATRIX_CYBER -> "Estética ciano elétrica com cantos técnicos marcados"
            AMBER_OLED -> "Âmbar quente noturno estilo Glyph com ótima legibilidade"
        }
        AppLanguage.FRENCH -> when (this) {
            NOTHING_PURE -> "Noir OLED pur, accent Nothing Red et découpe caméra exacte"
            MONOCHROME_PAPER -> "Minimalisme monochrome compact à fort contraste"
            FROSTED_GLASS -> "Capsule XL translucide avec flou natif et fusion liquide"
            MATRIX_CYBER -> "Esthétique cyan électrique aux angles techniques marqués"
            AMBER_OLED -> "Ambre chaud style Glyph nocturne très lisible"
        }
        AppLanguage.GERMAN -> when (this) {
            NOTHING_PURE -> "Reines OLED-Schwarz, Nothing Red und exakter Kamera-Ausschnitt"
            MONOCHROME_PAPER -> "Kompakter kontraststarker Monochrom-Minimalismus"
            FROSTED_GLASS -> "Transluzente XL-Kapsel mit nativem Blur & Liquid-Brücke"
            MATRIX_CYBER -> "Elektrisierende Cyan-Optik mit markanten technischen Ecken"
            AMBER_OLED -> "Warmes Glyph-Bernstein für beste Nacht-Lesbarkeit"
        }
        AppLanguage.ITALIAN -> when (this) {
            NOTHING_PURE -> "Nero OLED puro, accento Nothing Red e foro fotocamera preciso"
            MONOCHROME_PAPER -> "Minimalismo monocromatico compatto ad alto contrasto"
            FROSTED_GLASS -> "Capsula XL traslucida con sfocatura nativa e fusione liquida"
            MATRIX_CYBER -> "Estetica ciano elettrica con angoli tecnici definiti"
            AMBER_OLED -> "Ambra calda notturna in stile Glyph ad alta leggibilità"
        }
    }

    companion object {
        fun fromId(id: String): NothingThemePreset =
            entries.firstOrNull { it.id == id } ?: NOTHING_PURE
    }
}

enum class AppearanceQuickBundle(
    val id: String,
    val badge: String,
) {
    AMOLED_MINIMAL("amoled_minimal", "OLED"),
    NOTHING_GLASS("nothing_glass", "GLASS"),
    COMPACT_PRO("compact_pro", "PRO");

    fun title(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> when (this) {
            AMOLED_MINIMAL -> "AMOLED Minimal"
            NOTHING_GLASS -> "Nothing Glass"
            COMPACT_PRO -> "Compact Pro"
        }
        AppLanguage.SPANISH -> when (this) {
            AMOLED_MINIMAL -> "AMOLED Minimal"
            NOTHING_GLASS -> "Nothing Glass"
            COMPACT_PRO -> "Compact Pro"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            AMOLED_MINIMAL -> "AMOLED Minimal"
            NOTHING_GLASS -> "Nothing Glass"
            COMPACT_PRO -> "Compact Pro"
        }
        AppLanguage.FRENCH -> when (this) {
            AMOLED_MINIMAL -> "AMOLED Minimal"
            NOTHING_GLASS -> "Nothing Glass"
            COMPACT_PRO -> "Compact Pro"
        }
        AppLanguage.GERMAN -> when (this) {
            AMOLED_MINIMAL -> "AMOLED Minimal"
            NOTHING_GLASS -> "Nothing Glass"
            COMPACT_PRO -> "Compact Pro"
        }
        AppLanguage.ITALIAN -> when (this) {
            AMOLED_MINIMAL -> "AMOLED Minimal"
            NOTHING_GLASS -> "Nothing Glass"
            COMPACT_PRO -> "Compact Pro"
        }
    }

    fun description(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> when (this) {
            AMOLED_MINIMAL -> "True pitch black, monochrome white ring, AOD minimal & pixel shift"
            NOTHING_GLASS -> "Frosted XL translucent pill, Nothing Red, metaball & EQ dot-matrix"
            COMPACT_PRO -> "Tight 128dp Mini pill, sharp Matrix Cyan, marquee & cutout lock"
        }
        AppLanguage.SPANISH -> when (this) {
            AMOLED_MINIMAL -> "Negro OLED real, blanco monocromo, AOD minimal y anti-quemado"
            NOTHING_GLASS -> "Cristal XL esmerilado, Nothing Red, metaball y matriz LED"
            COMPACT_PRO -> "Píldora Mini 128dp, Matrix Cyan, marquesina y recorte exacto"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            AMOLED_MINIMAL -> "Preto OLED puro, anel branco monocromático e modo AOD"
            NOTHING_GLASS -> "Cristal XL translúcido, Nothing Red, metaball e equalizador"
            COMPACT_PRO -> "Pílula Mini de 128dp, Matrix Ciano e texto deslizante"
        }
        AppLanguage.FRENCH -> when (this) {
            AMOLED_MINIMAL -> "Noir OLED absolu, blanc monochrome, AOD minimal et anti-brûlure"
            NOTHING_GLASS -> "Verre XL translucide, Nothing Red, metaballe et matrice LED"
            COMPACT_PRO -> "Pilule Mini 128dp, Matrix Cyan, texte défilant et poinçon"
        }
        AppLanguage.GERMAN -> when (this) {
            AMOLED_MINIMAL -> "Echtes OLED-Schwarz, Monochrom-Weiß, AOD-Modus & Pixel-Shift"
            NOTHING_GLASS -> "XL-Milchglas, Nothing Red, Metaball-Brücke & LED-Equalizer"
            COMPACT_PRO -> "Kompakte 128dp-Mini-Pille, Matrix Cyan & Lauftext"
        }
        AppLanguage.ITALIAN -> when (this) {
            AMOLED_MINIMAL -> "Nero OLED puro, bianco monocromo, modalità AOD e anti-burn-in"
            NOTHING_GLASS -> "Vetro XL traslucido, Nothing Red, metaball ed equalizzatore"
            COMPACT_PRO -> "Capsula Mini 128dp, Matrix Ciano, testo scorrevole e foro"
        }
    }
}

enum class IslandTapAction(val label: String) {
    EXPAND_INTERACTIVE("Expand controls"),
    OPEN_FULL_PANEL("Open full dashboard"),
    OPEN_SOURCE_APP("Open source app");

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            EXPAND_INTERACTIVE -> "Expandir controles"
            OPEN_FULL_PANEL -> "Abrir panel completo"
            OPEN_SOURCE_APP -> "Abrir aplicación origen"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            EXPAND_INTERACTIVE -> "Expandir controles"
            OPEN_FULL_PANEL -> "Abrir painel completo"
            OPEN_SOURCE_APP -> "Abrir app de origem"
        }
        AppLanguage.FRENCH -> when (this) {
            EXPAND_INTERACTIVE -> "Déplier les contrôles"
            OPEN_FULL_PANEL -> "Ouvrir le panneau complet"
            OPEN_SOURCE_APP -> "Ouvrir l'application source"
        }
        AppLanguage.GERMAN -> when (this) {
            EXPAND_INTERACTIVE -> "Steuerung ausklappen"
            OPEN_FULL_PANEL -> "Vollständiges Panel öffnen"
            OPEN_SOURCE_APP -> "Quell-App öffnen"
        }
        AppLanguage.ITALIAN -> when (this) {
            EXPAND_INTERACTIVE -> "Espandi controlli"
            OPEN_FULL_PANEL -> "Apri pannello completo"
            OPEN_SOURCE_APP -> "Apri app di origine"
        }
    }
}

enum class IslandLongPressAction(val label: String) {
    OPEN_FULL_PANEL("Open full dashboard"),
    DISMISS_EVENT("Dismiss current event"),
    OPEN_DOT_ISLAND_APP("Open Dot Island settings");

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            OPEN_FULL_PANEL -> "Abrir panel completo"
            DISMISS_EVENT -> "Descartar evento actual"
            OPEN_DOT_ISLAND_APP -> "Abrir ajustes de Dot Island"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            OPEN_FULL_PANEL -> "Abrir painel completo"
            DISMISS_EVENT -> "Descartar evento atual"
            OPEN_DOT_ISLAND_APP -> "Abrir ajustes da Dot Island"
        }
        AppLanguage.FRENCH -> when (this) {
            OPEN_FULL_PANEL -> "Ouvrir le panneau complet"
            DISMISS_EVENT -> "Ignorer l'événement actuel"
            OPEN_DOT_ISLAND_APP -> "Ouvrir les réglages Dot Island"
        }
        AppLanguage.GERMAN -> when (this) {
            OPEN_FULL_PANEL -> "Vollständiges Panel öffnen"
            DISMISS_EVENT -> "Aktuelles Ereignis schließen"
            OPEN_DOT_ISLAND_APP -> "Dot Island-Einstellungen öffnen"
        }
        AppLanguage.ITALIAN -> when (this) {
            OPEN_FULL_PANEL -> "Apri pannello completo"
            DISMISS_EVENT -> "Chiudi evento corrente"
            OPEN_DOT_ISLAND_APP -> "Apri impostazioni Dot Island"
        }
    }
}

enum class MultiEventMode(val label: String, val description: String) {
    PRIORITY_STACK(
        "Priority Stack",
        "Always highlights the highest-ranked event and lets you switch in the panel",
    ),
    SHOW_COUNT_BADGE(
        "Multi-Event Badge",
        "Shows the primary event with a +N counter badge for queued items",
    ),
    CYCLE_CAROUSEL(
        "Swipe Carousel",
        "Cycles cleanly between active events when swiping horizontally",
    );

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            PRIORITY_STACK -> "Pila por prioridad"
            SHOW_COUNT_BADGE -> "Indicador múltiple"
            CYCLE_CAROUSEL -> "Rotación contextual"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            PRIORITY_STACK -> "Pilha de prioridade"
            SHOW_COUNT_BADGE -> "Selo +N múltiplos"
            CYCLE_CAROUSEL -> "Carrossel por gesto"
        }
        AppLanguage.FRENCH -> when (this) {
            PRIORITY_STACK -> "Pile prioritaire"
            SHOW_COUNT_BADGE -> "Badge multi-événements"
            CYCLE_CAROUSEL -> "Carrousel latéral"
        }
        AppLanguage.GERMAN -> when (this) {
            PRIORITY_STACK -> "Prioritätsstapel"
            SHOW_COUNT_BADGE -> "Multi-Ereignis-Zähler"
            CYCLE_CAROUSEL -> "Wisch-Karussell"
        }
        AppLanguage.ITALIAN -> when (this) {
            PRIORITY_STACK -> "Pila priorità"
            SHOW_COUNT_BADGE -> "Badge multi-evento"
            CYCLE_CAROUSEL -> "Carosello a scorrimento"
        }
    }

    fun description(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> description
        AppLanguage.SPANISH -> when (this) {
            PRIORITY_STACK -> "Muestra siempre el evento de mayor rango y permite cambiar en el panel"
            SHOW_COUNT_BADGE -> "Muestra el evento principal con insignia +N de eventos en espera"
            CYCLE_CAROUSEL -> "Alterna entre eventos secundarios al deslizar la cápsula"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            PRIORITY_STACK -> "Destaca o evento mais importante e permite alternar no painel"
            SHOW_COUNT_BADGE -> "Mostra o evento principal com um contador +N em espera"
            CYCLE_CAROUSEL -> "Alterna entre eventos ativos ao deslizar horizontalmente"
        }
        AppLanguage.FRENCH -> when (this) {
            PRIORITY_STACK -> "Met en avant l'événement prioritaire et permet de basculer"
            SHOW_COUNT_BADGE -> "Affiche l'événement principal avec un badge +N"
            CYCLE_CAROUSEL -> "Fait défiler les événements actifs d'un glissement latéral"
        }
        AppLanguage.GERMAN -> when (this) {
            PRIORITY_STACK -> "Hebt das wichtigste Ereignis hervor mit Wechsel im Panel"
            SHOW_COUNT_BADGE -> "Zeigt das Hauptereignis samt +N-Warteschlangen-Badge"
            CYCLE_CAROUSEL -> "Wechselt per Wischgeste zwischen aktiven Ereignissen"
        }
        AppLanguage.ITALIAN -> when (this) {
            PRIORITY_STACK -> "Evidenzia sempre l'evento prioritario con cambio nel pannello"
            SHOW_COUNT_BADGE -> "Mostra l'evento principale con badge +N in coda"
            CYCLE_CAROUSEL -> "Alterna gli eventi attivi scorrendo orizzontalmente"
        }
    }
}

enum class OverlayRenderMode(val label: String, val description: String) {
    AUTO_HYBRID(
        "Smart Hybrid",
        "Uses Accessibility above the status bar when active; otherwise standard overlay",
    ),
    ACCESSIBILITY_TOP(
        "Above Status Bar (Accessibility)",
        "Draws over system status icons and accepts taps directly over the camera",
    ),
    BELOW_STATUS_BAR(
        "Below Status Bar (Standard)",
        "Places the capsule just under the status bar to avoid intercepting status icons",
    );

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            AUTO_HYBRID -> "Híbrido inteligente"
            ACCESSIBILITY_TOP -> "Sobre barra (Accesibilidad)"
            BELOW_STATUS_BAR -> "Bajo barra (Sin Accesibilidad)"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            AUTO_HYBRID -> "Híbrido inteligente"
            ACCESSIBILITY_TOP -> "Acima da barra (Acessibilidade)"
            BELOW_STATUS_BAR -> "Abaixo da barra (Padrão)"
        }
        AppLanguage.FRENCH -> when (this) {
            AUTO_HYBRID -> "Hybride intelligent"
            ACCESSIBILITY_TOP -> "Sur la barre (Accessibilité)"
            BELOW_STATUS_BAR -> "Sous la barre (Standard)"
        }
        AppLanguage.GERMAN -> when (this) {
            AUTO_HYBRID -> "Smart Hybrid"
            ACCESSIBILITY_TOP -> "Über Statusleiste (Bedienhilfe)"
            BELOW_STATUS_BAR -> "Unter Statusleiste (Standard)"
        }
        AppLanguage.ITALIAN -> when (this) {
            AUTO_HYBRID -> "Ibrido intelligente"
            ACCESSIBILITY_TOP -> "Sopra barra (Accessibilità)"
            BELOW_STATUS_BAR -> "Sotto barra (Standard)"
        }
    }

    fun description(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> description
        AppLanguage.SPANISH -> when (this) {
            AUTO_HYBRID -> "Usa Accesibilidad encima de la barra si está activa; si no, superposición estándar"
            ACCESSIBILITY_TOP -> "Dibuja sobre los iconos del sistema y recibe toques directamente sobre la cámara"
            BELOW_STATUS_BAR -> "Sitúa la cápsula justo debajo de la barra de estado para evitar que intercepte toques"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            AUTO_HYBRID -> "Usa Acessibilidade acima da barra quando ativa; caso contrário, sobreposição padrão"
            ACCESSIBILITY_TOP -> "Desenha sobre os ícones do sistema e aceita toques sobre a câmera"
            BELOW_STATUS_BAR -> "Posiciona a cápsula logo abaixo da barra de status"
        }
        AppLanguage.FRENCH -> when (this) {
            AUTO_HYBRID -> "Utilise l'accessibilité au-dessus de la barre si active, sinon superposition standard"
            ACCESSIBILITY_TOP -> "S'affiche sur les icônes système et gère le toucher sur la caméra"
            BELOW_STATUS_BAR -> "Place la capsule juste sous la barre d'état"
        }
        AppLanguage.GERMAN -> when (this) {
            AUTO_HYBRID -> "Nutzt Bedienungshilfe über der Leiste wenn aktiv, sonst Standard-Overlay"
            ACCESSIBILITY_TOP -> "Zeichnet über Systemsymbolen und reagiert direkt über der Kamera"
            BELOW_STATUS_BAR -> "Platziert die Kapsel direkt unterhalb der Statusleiste"
        }
        AppLanguage.ITALIAN -> when (this) {
            AUTO_HYBRID -> "Usa Accessibilità sopra la barra se attiva; altrimenti overlay standard"
            ACCESSIBILITY_TOP -> "Disegna sulle icone di sistema e accetta tocchi sulla fotocamera"
            BELOW_STATUS_BAR -> "Posiziona la capsula subito sotto la barra di stato"
        }
    }
}

enum class NotificationSuppressionMode(val label: String, val description: String) {
    HEADS_UP_ONLY(
        "Solo Island (Heads-up)",
        "Intercepts pop-up banners while unlocked so they don't overlap Dot Island; keeps calls, GPS, and music intact",
    ),
    ALL_STANDARD(
        "Solo Island (All Alerts)",
        "Intercepts all dismissible standard notifications when unlocked and keeps them in island history",
    ),
    OFF(
        "System + Island",
        "Keeps native Android notification banners alongside Dot Island",
    );

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            HEADS_UP_ONLY -> "Solo Isla (Emergentes)"
            ALL_STANDARD -> "Solo Isla (Todas)"
            OFF -> "Sistema + Isla"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            HEADS_UP_ONLY -> "Só Ilha (Pop-ups)"
            ALL_STANDARD -> "Só Ilha (Todas)"
            OFF -> "Sistema + Ilha"
        }
        AppLanguage.FRENCH -> when (this) {
            HEADS_UP_ONLY -> "Île seule (Bannières)"
            ALL_STANDARD -> "Île seule (Toutes)"
            OFF -> "Système + Île"
        }
        AppLanguage.GERMAN -> when (this) {
            HEADS_UP_ONLY -> "Nur Insel (Heads-up)"
            ALL_STANDARD -> "Nur Insel (Alle)"
            OFF -> "System + Insel"
        }
        AppLanguage.ITALIAN -> when (this) {
            HEADS_UP_ONLY -> "Solo Isola (Banner)"
            ALL_STANDARD -> "Solo Isola (Tutte)"
            OFF -> "Sistema + Isola"
        }
    }

    fun description(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> description
        AppLanguage.SPANISH -> when (this) {
            HEADS_UP_ONLY -> "Intercepta avisos emergentes con el móvil desbloqueado para que no salten a la vez que Dot Island; mantiene llamadas, GPS y música intactos"
            ALL_STANDARD -> "Intercepta todas las notificaciones estándar descartables en pantalla desbloqueada y las guarda en el historial de la isla"
            OFF -> "Mantiene las notificaciones nativas de Android además de mostrar Dot Island"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            HEADS_UP_ONLY -> "Intercepta banners pop-up desbloqueados para evitar sobreposição; mantém chamadas, GPS e música"
            ALL_STANDARD -> "Intercepta todas as notificações padrão quando desbloqueado e guarda no histórico da ilha"
            OFF -> "Mantém os banners nativos do Android junto com a Dot Island"
        }
        AppLanguage.FRENCH -> when (this) {
            HEADS_UP_ONLY -> "Intercepte les bannières contextuelles déverrouillées sans toucher aux appels, GPS ni musique"
            ALL_STANDARD -> "Intercepte toutes les notifications standard déverrouillées dans l'historique de l'île"
            OFF -> "Conserve les notifications natives Android en plus de Dot Island"
        }
        AppLanguage.GERMAN -> when (this) {
            HEADS_UP_ONLY -> "Fängt entsperrte Pop-up-Banner ab; Anrufe, Navi und Musik bleiben unberührt"
            ALL_STANDARD -> "Fängt alle normalen Benachrichtigungen im entsperrten Zustand für den Insel-Verlauf ab"
            OFF -> "Behält native Android-Banner zusätzlich zur Dot Island bei"
        }
        AppLanguage.ITALIAN -> when (this) {
            HEADS_UP_ONLY -> "Intercetta i banner a comparsa a schermo sbloccato mantenendo chiamate, GPS e musica"
            ALL_STANDARD -> "Intercetta tutte le notifiche standard a schermo sbloccato salvandole nella cronologia"
            OFF -> "Mantiene i banner nativi Android insieme a Dot Island"
        }
    }
}

enum class AppNotificationRule(
    val label: String,
    val shortLabel: String,
    val description: String,
) {
    FOLLOW_GLOBAL(
        "Global Rule",
        "Global",
        "Follows the Solo Island mode configured in Behavior",
    ),
    ISLAND_ONLY(
        "Island Only (Hide Banner)",
        "Island",
        "Always hides the native system banner and shows alerts exclusively in Dot Island",
    ),
    SYSTEM_AND_ISLAND(
        "System + Island",
        "Sys+Isl",
        "Keeps the native Android banner in addition to Dot Island",
    ),
    BLOCKED(
        "Muted",
        "Muted",
        "Do not show notifications from this app in Dot Island",
    );

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            FOLLOW_GLOBAL -> "Regla global"
            ISLAND_ONLY -> "Solo Isla (Ocultar banner)"
            SYSTEM_AND_ISLAND -> "Sistema + Isla"
            BLOCKED -> "Silenciada"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            FOLLOW_GLOBAL -> "Regra global"
            ISLAND_ONLY -> "Só Ilha (Ocultar banner)"
            SYSTEM_AND_ISLAND -> "Sistema + Ilha"
            BLOCKED -> "Silenciada"
        }
        AppLanguage.FRENCH -> when (this) {
            FOLLOW_GLOBAL -> "Règle globale"
            ISLAND_ONLY -> "Île seule (Masquer bannière)"
            SYSTEM_AND_ISLAND -> "Système + Île"
            BLOCKED -> "Muette"
        }
        AppLanguage.GERMAN -> when (this) {
            FOLLOW_GLOBAL -> "Globale Regel"
            ISLAND_ONLY -> "Nur Insel (Banner ausblenden)"
            SYSTEM_AND_ISLAND -> "System + Insel"
            BLOCKED -> "Stumm"
        }
        AppLanguage.ITALIAN -> when (this) {
            FOLLOW_GLOBAL -> "Regola globale"
            ISLAND_ONLY -> "Solo Isola (Nascondi banner)"
            SYSTEM_AND_ISLAND -> "Sistema + Isola"
            BLOCKED -> "Silenziata"
        }
    }

    fun shortLabel(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> shortLabel
        AppLanguage.SPANISH -> when (this) {
            FOLLOW_GLOBAL -> "Global"
            ISLAND_ONLY -> "Solo Isla"
            SYSTEM_AND_ISLAND -> "Sis+Isla"
            BLOCKED -> "Silencio"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            FOLLOW_GLOBAL -> "Global"
            ISLAND_ONLY -> "Só Ilha"
            SYSTEM_AND_ISLAND -> "Sis+Ilha"
            BLOCKED -> "Mudo"
        }
        AppLanguage.FRENCH -> when (this) {
            FOLLOW_GLOBAL -> "Global"
            ISLAND_ONLY -> "Île"
            SYSTEM_AND_ISLAND -> "Sys+Île"
            BLOCKED -> "Muet"
        }
        AppLanguage.GERMAN -> when (this) {
            FOLLOW_GLOBAL -> "Global"
            ISLAND_ONLY -> "Insel"
            SYSTEM_AND_ISLAND -> "Sys+Ins"
            BLOCKED -> "Stumm"
        }
        AppLanguage.ITALIAN -> when (this) {
            FOLLOW_GLOBAL -> "Globale"
            ISLAND_ONLY -> "Solo Isola"
            SYSTEM_AND_ISLAND -> "Sis+Iso"
            BLOCKED -> "Muto"
        }
    }

    fun description(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> description
        AppLanguage.SPANISH -> when (this) {
            FOLLOW_GLOBAL -> "Aplica el modo de Solo Isla configurado en Reglas"
            ISLAND_ONLY -> "Oculta siempre el aviso nativo del sistema y muéstralo únicamente en Dot Island"
            SYSTEM_AND_ISLAND -> "Mantiene el banner nativo de Android además de mostrarlo en la isla"
            BLOCKED -> "No mostrar notificaciones de esta aplicación en Dot Island"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            FOLLOW_GLOBAL -> "Segue o modo Só Ilha configurado em Regras"
            ISLAND_ONLY -> "Sempre oculta o banner nativo e mostra apenas na Dot Island"
            SYSTEM_AND_ISLAND -> "Mantém o banner do Android junto com a Dot Island"
            BLOCKED -> "Não exibir notificações deste app na Dot Island"
        }
        AppLanguage.FRENCH -> when (this) {
            FOLLOW_GLOBAL -> "Suit le mode Île seule défini dans Règles"
            ISLAND_ONLY -> "Masque la bannière système et affiche uniquement dans Dot Island"
            SYSTEM_AND_ISLAND -> "Conserve la bannière Android en plus de Dot Island"
            BLOCKED -> "Ne pas afficher les notifications de cette app"
        }
        AppLanguage.GERMAN -> when (this) {
            FOLLOW_GLOBAL -> "Folgt dem globalen Modus in den Regeln"
            ISLAND_ONLY -> "Blendet native Systembanner aus und zeigt nur die Dot Island"
            SYSTEM_AND_ISLAND -> "Behält native Android-Banner zusätzlich zur Dot Island"
            BLOCKED -> "Benachrichtigungen dieser App in Dot Island ausblenden"
        }
        AppLanguage.ITALIAN -> when (this) {
            FOLLOW_GLOBAL -> "Segue la modalità Solo Isola configurata in Regole"
            ISLAND_ONLY -> "Nasconde sempre il banner nativo mostrando solo su Dot Island"
            SYSTEM_AND_ISLAND -> "Mantiene il banner Android insieme a Dot Island"
            BLOCKED -> "Non mostrare notifiche di questa app su Dot Island"
        }
    }
}

enum class QueueBehaviorMode(
    val label: String,
    val description: String,
) {
    LATEST_FIRST(
        "Latest Event First",
        "Calls stay pinned at the top; every incoming alert or state takes focus right away",
    ),
    PIN_PERSISTENT(
        "Pin Music / Navigation",
        "Keeps active music or GPS pinned unless an incoming call or manual tool arrives",
    ),
    CUSTOM_FALLBACK(
        "Strict Priority Order",
        "Uses your custom category hierarchy to rank and switch between events",
    );

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            LATEST_FIRST -> "Siempre lo más reciente"
            PIN_PERSISTENT -> "Fijar Música / Navegación"
            CUSTOM_FALLBACK -> "Orden personalizado"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            LATEST_FIRST -> "Sempre o mais recente"
            PIN_PERSISTENT -> "Fixar Música / Navegação"
            CUSTOM_FALLBACK -> "Ordem estrita"
        }
        AppLanguage.FRENCH -> when (this) {
            LATEST_FIRST -> "Plus récent d'abord"
            PIN_PERSISTENT -> "Épingler Musique / GPS"
            CUSTOM_FALLBACK -> "Ordre strict"
        }
        AppLanguage.GERMAN -> when (this) {
            LATEST_FIRST -> "Neuestes zuerst"
            PIN_PERSISTENT -> "Musik / Navi anpinnen"
            CUSTOM_FALLBACK -> "Strikte Reihenfolge"
        }
        AppLanguage.ITALIAN -> when (this) {
            LATEST_FIRST -> "Sempre il più recente"
            PIN_PERSISTENT -> "Fissa Musica / Navigazione"
            CUSTOM_FALLBACK -> "Ordine rigoroso"
        }
    }

    fun description(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> description
        AppLanguage.SPANISH -> when (this) {
            LATEST_FIRST -> "Llamadas siempre protegidas arriba; cada nuevo aviso o estado toma el primer plano al instante"
            PIN_PERSISTENT -> "Mantiene Música o GPS fijados en la isla principal salvo llamadas entrantes o eventos manuales"
            CUSTOM_FALLBACK -> "Usa tu orden estricto de categorías para mostrar y alternar entre eventos"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            LATEST_FIRST -> "Chamadas fixas no topo; novos alertas assumem o foco na hora"
            PIN_PERSISTENT -> "Mantém Música ou GPS fixos, salvo chamadas ou ferramentas manuais"
            CUSTOM_FALLBACK -> "Usa sua hierarquia personalizada de categorias para priorizar"
        }
        AppLanguage.FRENCH -> when (this) {
            LATEST_FIRST -> "Les appels restent en tête ; chaque nouvelle alerte prend le focus"
            PIN_PERSISTENT -> "Garde Musique ou GPS épinglés sauf appel entrant ou outil manuel"
            CUSTOM_FALLBACK -> "Utilise votre hiérarchie personnalisée de catégories"
        }
        AppLanguage.GERMAN -> when (this) {
            LATEST_FIRST -> "Anrufe bleiben oben geschützt; jede neue Meldung übernimmt sofort"
            PIN_PERSISTENT -> "Hält Musik oder Navigation angepinnt außer bei Anrufen"
            CUSTOM_FALLBACK -> "Nutzt Ihre eigene Kategorie-Reihenfolge zur Sortierung"
        }
        AppLanguage.ITALIAN -> when (this) {
            LATEST_FIRST -> "Chiamate protette in cima; ogni nuovo avviso prende subito il focus"
            PIN_PERSISTENT -> "Mantiene Musica o GPS fissati tranne chiamate o strumenti manuali"
            CUSTOM_FALLBACK -> "Usa la tua gerarchia personalizzata delle categorie"
        }
    }
}

enum class EdgeSwipeControlMode(
    val label: String,
    val description: String,
) {
    OFF(
        "Disabled",
        "Vertical swipes only expand or collapse the island",
    ),
    VOLUME_ONLY(
        "Volume Only",
        "Swipe vertically on the side edges of the island to adjust media volume",
    ),
    VOL_LEFT_BRIGHT_RIGHT(
        "Volume (Left) • Brightness (Right)",
        "Left edge adjusts media volume; right edge adjusts screen brightness",
    );

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            OFF -> "Desactivado"
            VOLUME_ONLY -> "Solo Volumen"
            VOL_LEFT_BRIGHT_RIGHT -> "Volumen (Izq) • Brillo (Der)"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            OFF -> "Desativado"
            VOLUME_ONLY -> "Apenas Volume"
            VOL_LEFT_BRIGHT_RIGHT -> "Volume (Esq) • Brilho (Dir)"
        }
        AppLanguage.FRENCH -> when (this) {
            OFF -> "Désactivé"
            VOLUME_ONLY -> "Volume seul"
            VOL_LEFT_BRIGHT_RIGHT -> "Volume (Gauche) • Luminosité (Droite)"
        }
        AppLanguage.GERMAN -> when (this) {
            OFF -> "Deaktiviert"
            VOLUME_ONLY -> "Nur Lautstärke"
            VOL_LEFT_BRIGHT_RIGHT -> "Lautstärke (Links) • Helligkeit (Rechts)"
        }
        AppLanguage.ITALIAN -> when (this) {
            OFF -> "Disattivato"
            VOLUME_ONLY -> "Solo Volume"
            VOL_LEFT_BRIGHT_RIGHT -> "Volume (Sin) • Luminosità (Des)"
        }
    }

    fun description(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> description
        AppLanguage.SPANISH -> when (this) {
            OFF -> "Los deslizamientos verticales solo expanden o contraen la isla"
            VOLUME_ONLY -> "Desliza verticalmente en los bordes laterales de la isla para subir o bajar el volumen multimedia"
            VOL_LEFT_BRIGHT_RIGHT -> "Borde izquierdo ajusta volumen multimedia; borde derecho ajusta el brillo de pantalla"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            OFF -> "Deslizes verticais apenas expandem ou recolhem a ilha"
            VOLUME_ONLY -> "Deslize verticalmente nas laterais da ilha para ajustar o volume"
            VOL_LEFT_BRIGHT_RIGHT -> "Borda esquerda ajusta volume de mídia; borda direita ajusta brilho"
        }
        AppLanguage.FRENCH -> when (this) {
            OFF -> "Les glissements verticaux ne font qu'ouvrir ou fermer l'île"
            VOLUME_ONLY -> "Glissez verticalement sur les bords de l'île pour régler le volume"
            VOL_LEFT_BRIGHT_RIGHT -> "Bord gauche pour le volume ; bord droit pour la luminosité"
        }
        AppLanguage.GERMAN -> when (this) {
            OFF -> "Vertikales Wischen klappt die Insel nur auf oder zu"
            VOLUME_ONLY -> "An den Seitenrändern wischen, um Medienlautstärke zu regeln"
            VOL_LEFT_BRIGHT_RIGHT -> "Linker Rand regelt Lautstärke; rechter Rand regelt Helligkeit"
        }
        AppLanguage.ITALIAN -> when (this) {
            OFF -> "Gli scorrimenti verticali espandono o riducono soltanto l'isola"
            VOLUME_ONLY -> "Scorri verticalmente sui bordi laterali per regolare il volume"
            VOL_LEFT_BRIGHT_RIGHT -> "Bordo sinistro regola il volume; bordo destro la luminosità"
        }
    }
}

enum class AppCapsuleProfile(
    val label: String,
    val shortLabel: String,
    val description: String,
) {
    FOLLOW_GLOBAL(
        "Follow Global",
        "Auto",
        "Uses your default global capsule density and visibility rules",
    ),
    HIDE_IN_APP(
        "Auto-Hide in App",
        "Hide",
        "Automatically hides the floating capsule while this app is active (calls stay visible)",
    ),
    MINI_CAPSULE(
        "Force Mini Pill",
        "Mini",
        "Shrinks the capsule to compact Mini mode inside this app",
    ),
    FULL_VISUALIZER(
        "Music Visualizer",
        "FX+",
        "Boosts expanded media EQ and status visuals while using this app",
    );

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            FOLLOW_GLOBAL -> "Seguir global"
            HIDE_IN_APP -> "Ocultar en app"
            MINI_CAPSULE -> "Modo Mini"
            FULL_VISUALIZER -> "Visualizador FX"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            FOLLOW_GLOBAL -> "Seguir global"
            HIDE_IN_APP -> "Ocultar no app"
            MINI_CAPSULE -> "Pílula Mini"
            FULL_VISUALIZER -> "Visualizador FX"
        }
        AppLanguage.FRENCH -> when (this) {
            FOLLOW_GLOBAL -> "Suivre global"
            HIDE_IN_APP -> "Masquer dans l'app"
            MINI_CAPSULE -> "Mode Mini"
            FULL_VISUALIZER -> "Visualiseur FX"
        }
        AppLanguage.GERMAN -> when (this) {
            FOLLOW_GLOBAL -> "Global folgen"
            HIDE_IN_APP -> "In App ausblenden"
            MINI_CAPSULE -> "Mini-Pille"
            FULL_VISUALIZER -> "Musik-Visualizer"
        }
        AppLanguage.ITALIAN -> when (this) {
            FOLLOW_GLOBAL -> "Segui globale"
            HIDE_IN_APP -> "Nascondi nell'app"
            MINI_CAPSULE -> "Modalità Mini"
            FULL_VISUALIZER -> "Visualizzatore FX"
        }
    }

    fun shortLabel(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> shortLabel
        AppLanguage.SPANISH -> when (this) {
            FOLLOW_GLOBAL -> "Auto"
            HIDE_IN_APP -> "Ocultar"
            MINI_CAPSULE -> "Mini"
            FULL_VISUALIZER -> "FX+"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            FOLLOW_GLOBAL -> "Auto"
            HIDE_IN_APP -> "Ocultar"
            MINI_CAPSULE -> "Mini"
            FULL_VISUALIZER -> "FX+"
        }
        AppLanguage.FRENCH -> when (this) {
            FOLLOW_GLOBAL -> "Auto"
            HIDE_IN_APP -> "Masquer"
            MINI_CAPSULE -> "Mini"
            FULL_VISUALIZER -> "FX+"
        }
        AppLanguage.GERMAN -> when (this) {
            FOLLOW_GLOBAL -> "Auto"
            HIDE_IN_APP -> "Ausbl."
            MINI_CAPSULE -> "Mini"
            FULL_VISUALIZER -> "FX+"
        }
        AppLanguage.ITALIAN -> when (this) {
            FOLLOW_GLOBAL -> "Auto"
            HIDE_IN_APP -> "Nascondi"
            MINI_CAPSULE -> "Mini"
            FULL_VISUALIZER -> "FX+"
        }
    }

    fun description(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> description
        AppLanguage.SPANISH -> when (this) {
            FOLLOW_GLOBAL -> "Aplica la densidad y visibilidad globales por defecto"
            HIDE_IN_APP -> "Oculta automáticamente la cápsula mientras usas esta app (mantiene llamadas)"
            MINI_CAPSULE -> "Reduce la cápsula a densidad Mini dentro de esta aplicación"
            FULL_VISUALIZER -> "Amplía visualizador multimedia y detalles al abrir esta app"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            FOLLOW_GLOBAL -> "Usa a densidade e visibilidade globais padrão"
            HIDE_IN_APP -> "Oculta a cápsula automaticamente ao usar este app (mantém chamadas)"
            MINI_CAPSULE -> "Reduz a cápsula para o modo Mini dentro deste app"
            FULL_VISUALIZER -> "Destaca equalizador de mídia e visuais ao abrir este app"
        }
        AppLanguage.FRENCH -> when (this) {
            FOLLOW_GLOBAL -> "Utilise la densité et visibilité globales par défaut"
            HIDE_IN_APP -> "Masque la capsule automatiquement dans cette app (appels conservés)"
            MINI_CAPSULE -> "Réduit la capsule au format Mini dans cette app"
            FULL_VISUALIZER -> "Amplifie le visualiseur audio et les effets dans cette app"
        }
        AppLanguage.GERMAN -> when (this) {
            FOLLOW_GLOBAL -> "Nutzt Ihre globalen Standard-Regeln für Dichte und Sichtbarkeit"
            HIDE_IN_APP -> "Blendet die Kapsel in dieser App aus (Anrufe bleiben sichtbar)"
            MINI_CAPSULE -> "Verkleinert die Kapsel in dieser App auf Mini-Format"
            FULL_VISUALIZER -> "Verstärkt den Musik-Equalizer während diese App aktiv ist"
        }
        AppLanguage.ITALIAN -> when (this) {
            FOLLOW_GLOBAL -> "Usa le impostazioni globali predefinite"
            HIDE_IN_APP -> "Nasconde la capsula in questa app (mantiene le chiamate)"
            MINI_CAPSULE -> "Riduce la capsula in formato Mini dentro questa app"
            FULL_VISUALIZER -> "Potenzia l'equalizzatore musicale e i dettagli in questa app"
        }
    }
}

enum class CompactDoubleTapAction(val label: String) {
    OFF("Off"),
    MEDIA_PLAY_PAUSE("Play / Pause Media"),
    TOGGLE_FLASHLIGHT("Flashlight"),
    LAUNCH_CAMERA("Open Camera"),
    COPY_LATEST_OTP("Copy Latest OTP"),
    OPEN_FULL_PANEL("Open Full Panel");

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            OFF -> "Desactivado"
            MEDIA_PLAY_PAUSE -> "Play / Pausa música"
            TOGGLE_FLASHLIGHT -> "Linterna"
            LAUNCH_CAMERA -> "Abrir cámara"
            COPY_LATEST_OTP -> "Copiar último OTP"
            OPEN_FULL_PANEL -> "Abrir Panel Completo"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            OFF -> "Desativado"
            MEDIA_PLAY_PAUSE -> "Play / Pausar mídia"
            TOGGLE_FLASHLIGHT -> "Lanterna"
            LAUNCH_CAMERA -> "Abrir câmera"
            COPY_LATEST_OTP -> "Copiar último OTP"
            OPEN_FULL_PANEL -> "Abrir Painel Completo"
        }
        AppLanguage.FRENCH -> when (this) {
            OFF -> "Désactivé"
            MEDIA_PLAY_PAUSE -> "Lecture / Pause média"
            TOGGLE_FLASHLIGHT -> "Lampe torche"
            LAUNCH_CAMERA -> "Ouvrir caméra"
            COPY_LATEST_OTP -> "Copier dernier OTP"
            OPEN_FULL_PANEL -> "Ouvrir panneau complet"
        }
        AppLanguage.GERMAN -> when (this) {
            OFF -> "Aus"
            MEDIA_PLAY_PAUSE -> "Medien Start / Pause"
            TOGGLE_FLASHLIGHT -> "Taschenlampe"
            LAUNCH_CAMERA -> "Kamera öffnen"
            COPY_LATEST_OTP -> "Letztes OTP kopieren"
            OPEN_FULL_PANEL -> "Vollpanel öffnen"
        }
        AppLanguage.ITALIAN -> when (this) {
            OFF -> "Disattivato"
            MEDIA_PLAY_PAUSE -> "Play / Pausa media"
            TOGGLE_FLASHLIGHT -> "Torcia"
            LAUNCH_CAMERA -> "Apri fotocamera"
            COPY_LATEST_OTP -> "Copia ultimo OTP"
            OPEN_FULL_PANEL -> "Apri Pannello Completo"
        }
    }
}

enum class CompactSwipeAction(
    val label: String,
    val description: String,
) {
    AUTO_CYCLE_OR_MEDIA(
        "Smart (Events / Track)",
        "Cycles multiple active events; if music is primary or solo, skips track",
    ),
    MEDIA_TRACK_ONLY(
        "Skip Track Only",
        "Horizontal swipe on compact capsule always skips previous/next song",
    ),
    CYCLE_EVENTS_ONLY(
        "Cycle Events Only",
        "Horizontal swipe switches only between concurrent events",
    ),
    OFF(
        "Off",
        "Disables horizontal swipe gestures on the compact capsule",
    );

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            AUTO_CYCLE_OR_MEDIA -> "Inteligente (Eventos / Pista)"
            MEDIA_TRACK_ONLY -> "Solo cambiar canción"
            CYCLE_EVENTS_ONLY -> "Solo alternar eventos"
            OFF -> "Desactivado"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            AUTO_CYCLE_OR_MEDIA -> "Inteligente (Eventos / Faixa)"
            MEDIA_TRACK_ONLY -> "Apenas mudar faixa"
            CYCLE_EVENTS_ONLY -> "Apenas alternar eventos"
            OFF -> "Desativado"
        }
        AppLanguage.FRENCH -> when (this) {
            AUTO_CYCLE_OR_MEDIA -> "Intelligent (Événements / Piste)"
            MEDIA_TRACK_ONLY -> "Changer de piste uniquement"
            CYCLE_EVENTS_ONLY -> "Alterner événements uniquement"
            OFF -> "Désactivé"
        }
        AppLanguage.GERMAN -> when (this) {
            AUTO_CYCLE_OR_MEDIA -> "Smart (Ereignisse / Titel)"
            MEDIA_TRACK_ONLY -> "Nur Titel wechseln"
            CYCLE_EVENTS_ONLY -> "Nur Ereignisse wechseln"
            OFF -> "Aus"
        }
        AppLanguage.ITALIAN -> when (this) {
            AUTO_CYCLE_OR_MEDIA -> "Smart (Eventi / Brano)"
            MEDIA_TRACK_ONLY -> "Cambia solo brano"
            CYCLE_EVENTS_ONLY -> "Alterna solo eventi"
            OFF -> "Disattivato"
        }
    }

    fun description(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> description
        AppLanguage.SPANISH -> when (this) {
            AUTO_CYCLE_OR_MEDIA -> "Alterna eventos activos y, si música es principal o única, pasa de canción"
            MEDIA_TRACK_ONLY -> "Deslizar horizontalmente en la cápsula compacta siempre pasa de canción"
            CYCLE_EVENTS_ONLY -> "Solo alterna entre eventos activos simultáneos"
            OFF -> "Desactiva el deslizamiento horizontal en la cápsula compacta"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            AUTO_CYCLE_OR_MEDIA -> "Alterna eventos ativos; se música for principal, muda de faixa"
            MEDIA_TRACK_ONLY -> "Deslizar na pílula compacta sempre avança ou volta a faixa"
            CYCLE_EVENTS_ONLY -> "Alterna apenas entre eventos simultâneos"
            OFF -> "Desativa gestos horizontais na cápsula compacta"
        }
        AppLanguage.FRENCH -> when (this) {
            AUTO_CYCLE_OR_MEDIA -> "Alterne les événements ou passe la piste musicale"
            MEDIA_TRACK_ONLY -> "Le balayage horizontal change toujours de piste"
            CYCLE_EVENTS_ONLY -> "Bascule uniquement entre événements simultanés"
            OFF -> "Désactive le balayage horizontal sur la capsule"
        }
        AppLanguage.GERMAN -> when (this) {
            AUTO_CYCLE_OR_MEDIA -> "Wechselt Ereignisse oder springt bei Musik zum nächsten Titel"
            MEDIA_TRACK_ONLY -> "Horizontales Wischen wechselt immer den Musiktitel"
            CYCLE_EVENTS_ONLY -> "Wechselt nur zwischen gleichzeitigen Ereignissen"
            OFF -> "Deaktiviert horizontale Wischgesten in der Kompaktansicht"
        }
        AppLanguage.ITALIAN -> when (this) {
            AUTO_CYCLE_OR_MEDIA -> "Alterna eventi attivi o cambia traccia se la musica è principale"
            MEDIA_TRACK_ONLY -> "Scorrere orizzontalmente sulla pillola cambia sempre brano"
            CYCLE_EVENTS_ONLY -> "Alterna solo tra eventi simultanei attivi"
            OFF -> "Disattiva lo scorrimento orizzontale sulla capsula"
        }
    }
}

enum class GlyphPatternStyle(
    val label: String,
    val description: String,
) {
    PULSE(
        "Single Pulse",
        "Crisp single beat across main Glyph arc",
    ),
    DOUBLE_BLINK(
        "Double Blink",
        "Distinct two-tap rear flash for priority alerts",
    ),
    WAVE(
        "Sequential Wave",
        "Smooth ripple moving across channels A, B, and C",
    ),
    BREATHING(
        "Soft Breath",
        "Low-glare gentle fade for discreet updates",
    ),
    STROBE(
        "Urgent Strobe",
        "High-contrast rapid pulse for incoming calls",
    );

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            PULSE -> "Pulso simple"
            DOUBLE_BLINK -> "Doble destello"
            WAVE -> "Ola secuencial"
            BREATHING -> "Respiración"
            STROBE -> "Estrobo urgente"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            PULSE -> "Pulso simples"
            DOUBLE_BLINK -> "Pisca dupla"
            WAVE -> "Onda sequencial"
            BREATHING -> "Respiração"
            STROBE -> "Estrobo urgente"
        }
        AppLanguage.FRENCH -> when (this) {
            PULSE -> "Impulsion"
            DOUBLE_BLINK -> "Double flash"
            WAVE -> "Onde séquentielle"
            BREATHING -> "Respiration"
            STROBE -> "Strobe urgent"
        }
        AppLanguage.GERMAN -> when (this) {
            PULSE -> "Einzelpuls"
            DOUBLE_BLINK -> "Doppelblinken"
            WAVE -> "Welle"
            BREATHING -> "Atmen"
            STROBE -> "Dringend-Blitz"
        }
        AppLanguage.ITALIAN -> when (this) {
            PULSE -> "Impulso singolo"
            DOUBLE_BLINK -> "Doppio lampo"
            WAVE -> "Onda sequenziale"
            BREATHING -> "Respiro"
            STROBE -> "Strobo urgente"
        }
    }

    fun description(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> description
        AppLanguage.SPANISH -> when (this) {
            PULSE -> "Pulso limpio único en el arco principal"
            DOUBLE_BLINK -> "Doble destello marcado para avisos prioritarios"
            WAVE -> "Onda progresiva entre canales A, B y C"
            BREATHING -> "Brillo suave discreto para seguimiento en curso"
            STROBE -> "Secuencia rápida de alta visibilidad"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            PULSE -> "Pulso único limpo no arco principal"
            DOUBLE_BLINK -> "Dois brilhos rápidos para alertas prioritários"
            WAVE -> "Onda sequencial entre os canais A, B e C"
            BREATHING -> "Brilho suave discreto para acompanhamento contínuo"
            STROBE -> "Sequência rápida de alta visibilidade"
        }
        AppLanguage.FRENCH -> when (this) {
            PULSE -> "Battement net unique sur l'arc principal"
            DOUBLE_BLINK -> "Double clignotement distinct pour alertes VIP"
            WAVE -> "Onde fluide traversant les canaux A, B et C"
            BREATHING -> "Lueur douce discrète pour suivis en direct"
            STROBE -> "Séquence rapide haute visibilité"
        }
        AppLanguage.GERMAN -> when (this) {
            PULSE -> "Klarer Einzelimpuls auf dem Hauptbogen"
            DOUBLE_BLINK -> "Doppeltes Aufleuchten für VIP-Hinweise"
            WAVE -> "Fließende Welle über die Kanäle A, B und C"
            BREATHING -> "Sanftes Pulsieren für laufende Updates"
            STROBE -> "Schnelles Blitzmuster für dringende Anrufe"
        }
        AppLanguage.ITALIAN -> when (this) {
            PULSE -> "Singolo impulso nitido sull'arco principale"
            DOUBLE_BLINK -> "Doppio lampeggio per avvisi prioritari"
            WAVE -> "Onda sequenziale tra i canali A, B e C"
            BREATHING -> "Bagliore morbido per aggiornamenti in corso"
            STROBE -> "Sequenza rapida ad alta visibilità"
        }
    }
}

enum class OnboardingSetupPreset(val id: String) {
    MINIMAL("minimal"),
    MEDIA_AND_CALLS("media_calls"),
    FULL_EXPERIENCE("full_experience");

    fun title(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> when (this) {
            MINIMAL -> "Minimal"
            MEDIA_AND_CALLS -> "Media & Calls"
            FULL_EXPERIENCE -> "Full Experience"
        }
        AppLanguage.SPANISH -> when (this) {
            MINIMAL -> "Minimalista"
            MEDIA_AND_CALLS -> "Multimedia + Llamadas"
            FULL_EXPERIENCE -> "Completo"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            MINIMAL -> "Minimalista"
            MEDIA_AND_CALLS -> "Mídia + Chamadas"
            FULL_EXPERIENCE -> "Completo"
        }
        AppLanguage.FRENCH -> when (this) {
            MINIMAL -> "Minimaliste"
            MEDIA_AND_CALLS -> "Média + Appels"
            FULL_EXPERIENCE -> "Expérience complète"
        }
        AppLanguage.GERMAN -> when (this) {
            MINIMAL -> "Minimal"
            MEDIA_AND_CALLS -> "Medien & Anrufe"
            FULL_EXPERIENCE -> "Vollständig"
        }
        AppLanguage.ITALIAN -> when (this) {
            MINIMAL -> "Minimalista"
            MEDIA_AND_CALLS -> "Media + Chiamate"
            FULL_EXPERIENCE -> "Completo"
        }
    }

    fun badge(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> when (this) {
            MINIMAL -> "ULTRA LIGHT"
            MEDIA_AND_CALLS -> "RECOMMENDED"
            FULL_EXPERIENCE -> "ALL FEATURES"
        }
        AppLanguage.SPANISH -> when (this) {
            MINIMAL -> "ULTRA LIGERO"
            MEDIA_AND_CALLS -> "RECOMENDADO"
            FULL_EXPERIENCE -> "TODO ACTIVO"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            MINIMAL -> "ULTRA LEVE"
            MEDIA_AND_CALLS -> "RECOMENDADO"
            FULL_EXPERIENCE -> "COMPLETO"
        }
        AppLanguage.FRENCH -> when (this) {
            MINIMAL -> "ULTRA LÉGER"
            MEDIA_AND_CALLS -> "RECOMMANDÉ"
            FULL_EXPERIENCE -> "TOUT ACTIF"
        }
        AppLanguage.GERMAN -> when (this) {
            MINIMAL -> "ULTRA LEICHT"
            MEDIA_AND_CALLS -> "EMPFOHLEN"
            FULL_EXPERIENCE -> "ALLE FEATURES"
        }
        AppLanguage.ITALIAN -> when (this) {
            MINIMAL -> "ULTRA LEGGERO"
            MEDIA_AND_CALLS -> "CONSIGLIATO"
            FULL_EXPERIENCE -> "TUTTO ATTIVO"
        }
    }

    fun description(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> when (this) {
            MINIMAL -> "Clean OLED black pill for calls, notifications, and timers only."
            MEDIA_AND_CALLS -> "Album art equalizer, calls, navigation, Bluetooth & clean Full Panel."
            FULL_EXPERIENCE -> "All visual effects, Clip Vault, Share Shelf, Live Activities & full panel tools."
        }
        AppLanguage.SPANISH -> when (this) {
            MINIMAL -> "Cápsula OLED limpia solo para llamadas, avisos y temporizadores."
            MEDIA_AND_CALLS -> "Música con ecualizador, llamadas, mapas, Bluetooth y panel equilibrado."
            FULL_EXPERIENCE -> "Efectos líquidos, Clip Vault, Share Shelf, Live Activities y panel completo."
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            MINIMAL -> "Pílula OLED limpa apenas para chamadas, alertas e timers."
            MEDIA_AND_CALLS -> "Equalizador de mídia, chamadas, mapas, Bluetooth e painel equilibrado."
            FULL_EXPERIENCE -> "Todos os visuais, Clip Vault, Share Shelf, Live Activities e ferramentas."
        }
        AppLanguage.FRENCH -> when (this) {
            MINIMAL -> "Capsule OLED épurée pour appels, alertes et minuteurs."
            MEDIA_AND_CALLS -> "Musique avec égaliseur, appels, navigation, Bluetooth et panneau net."
            FULL_EXPERIENCE -> "Effets complets, Clip Vault, Share Shelf, Live Activities et outils."
        }
        AppLanguage.GERMAN -> when (this) {
            MINIMAL -> "Schlichte OLED-Pille nur für Anrufe, Hinweise und Timer."
            MEDIA_AND_CALLS -> "Musik-Equalizer, Anrufe, Navigation, Bluetooth & klares Vollpanel."
            FULL_EXPERIENCE -> "Alle Effekte, Clip Vault, Share Shelf, Live Activities & Werkzeuge."
        }
        AppLanguage.ITALIAN -> when (this) {
            MINIMAL -> "Pillola OLED essenziale solo per chiamate, avvisi e timer."
            MEDIA_AND_CALLS -> "Equalizzatore musica, chiamate, mappe, Bluetooth e pannello pulito."
            FULL_EXPERIENCE -> "Tutti gli effetti, Clip Vault, Share Shelf, Live Activities e strumenti."
        }
    }
}

object FullPanelToolCatalog {
    const val TOOL_FOCUS = "tool:focus"
    const val TOOL_TORCH = "tool:torch"
    const val TOOL_SOS = "tool:sos"
    const val TOOL_REC = "tool:rec"
    const val TOOL_CLIP_NOTE = "tool:clip"
    const val TOOL_DND = "tool:dnd"
    const val TOOL_SETTINGS = "tool:settings"
    const val TOOL_COLLAPSE = "tool:collapse"

    val DEFAULT_TOOLS: List<String> = listOf(TOOL_FOCUS, TOOL_TORCH, TOOL_REC)

    val ALL_TOOLS: List<String> = listOf(
        TOOL_FOCUS,
        TOOL_TORCH,
        TOOL_SOS,
        TOOL_REC,
        TOOL_CLIP_NOTE,
        TOOL_DND,
        TOOL_SETTINGS,
        TOOL_COLLAPSE,
    )

    val DEFAULT_TIMER_PRESETS_SEC: List<Int> = listOf(60, 300, 600, 1500)

    val AVAILABLE_TIMER_DURATIONS_SEC: List<Int> = listOf(
        60, 120, 180, 300, 600, 900, 1200, 1500, 1800, 2700, 3600,
    )

    fun formatDurationChip(seconds: Int): String {
        val safe = seconds.coerceAtLeast(60)
        return if (safe >= 3600 && safe % 3600 == 0) {
            "${safe / 3600}h"
        } else {
            "${(safe / 60).coerceAtLeast(1)}m"
        }
    }

    fun labelFor(toolId: String, language: AppLanguage): String = when (toolId) {
        TOOL_FOCUS -> when (language) {
            AppLanguage.SPANISH, AppLanguage.PORTUGUESE_BR -> "Foco"
            AppLanguage.FRENCH, AppLanguage.GERMAN, AppLanguage.ITALIAN, AppLanguage.ENGLISH -> "Focus"
        }
        TOOL_TORCH -> when (language) {
            AppLanguage.SPANISH -> "Linterna"
            AppLanguage.PORTUGUESE_BR -> "Lanterna"
            AppLanguage.FRENCH, AppLanguage.GERMAN -> "Lampe"
            AppLanguage.ITALIAN -> "Torcia"
            AppLanguage.ENGLISH -> "Torch"
        }
        TOOL_SOS -> "SOS"
        TOOL_REC -> "REC"
        TOOL_CLIP_NOTE -> when (language) {
            AppLanguage.SPANISH -> "Clips"
            AppLanguage.PORTUGUESE_BR -> "Clipes"
            AppLanguage.FRENCH -> "Presse"
            AppLanguage.GERMAN -> "Notiz"
            AppLanguage.ITALIAN -> "Appunti"
            AppLanguage.ENGLISH -> "Clip"
        }
        TOOL_DND -> when (language) {
            AppLanguage.SPANISH, AppLanguage.PORTUGUESE_BR, AppLanguage.FRENCH, AppLanguage.ITALIAN -> "DND"
            AppLanguage.GERMAN, AppLanguage.ENGLISH -> "DND"
        }
        TOOL_SETTINGS -> when (language) {
            AppLanguage.SPANISH, AppLanguage.PORTUGUESE_BR -> "Ajustes"
            AppLanguage.FRENCH -> "Réglages"
            AppLanguage.GERMAN -> "Setup"
            AppLanguage.ITALIAN -> "Opzioni"
            AppLanguage.ENGLISH -> "Setup"
        }
        TOOL_COLLAPSE -> when (language) {
            AppLanguage.SPANISH -> "Cerrar"
            AppLanguage.PORTUGUESE_BR -> "Fechar"
            AppLanguage.FRENCH -> "Fermer"
            AppLanguage.GERMAN -> "Zu"
            AppLanguage.ITALIAN -> "Chiudi"
            AppLanguage.ENGLISH -> "Close"
        }
        else -> toolId.removePrefix("tool:").uppercase()
    }
}

object StandbyShortcutCatalog {
    const val TOOL_CAMERA = "tool:camera"
    const val TOOL_TIMER = "tool:timer"
    const val TOOL_RECORDER = "tool:recorder"
    const val TOOL_FLASHLIGHT = "tool:flashlight"
    const val TOOL_SETTINGS = "tool:settings"

    val DEFAULT_SHORTCUTS: List<String> = listOf(
        TOOL_CAMERA,
        TOOL_TIMER,
        TOOL_RECORDER,
        TOOL_FLASHLIGHT,
    )

    val DEFAULT_QUICK_REPLIES: List<String> = listOf(
        "On my way",
        "I'll call you later",
        "Got it",
    )

    val DEFAULT_QUICK_REPLIES_ES: List<String> = listOf(
        "Voy de camino",
        "Te llamo luego",
        "Ok, recibido",
    )

    val DEFAULT_QUICK_REPLIES_PT: List<String> = listOf(
        "Estou a caminho",
        "Ligo já",
        "Entendido",
    )

    val DEFAULT_QUICK_REPLIES_FR: List<String> = listOf(
        "J'arrive",
        "Je te rappelle",
        "Bien reçu",
    )

    val DEFAULT_QUICK_REPLIES_DE: List<String> = listOf(
        "Bin unterwegs",
        "Rufe später an",
        "Verstanden",
    )

    val DEFAULT_QUICK_REPLIES_IT: List<String> = listOf(
        "Sto arrivando",
        "Ti chiamo dopo",
        "Ricevuto",
    )

    val KEYWORD_FILTER_PRESETS: List<String> = listOf(
        "typing",
        "online",
        "backing up",
        "active chat",
        "live",
    )

    val KEYWORD_FILTER_PRESETS_ES: List<String> = listOf(
        "escribiendo",
        "en línea",
        "copia de seguridad",
        "chat activo",
        "en directo",
    )

    val KEYWORD_FILTER_PRESETS_PT: List<String> = listOf(
        "digitando",
        "online",
        "fazendo backup",
        "chat ativo",
        "ao vivo",
    )

    val KEYWORD_FILTER_PRESETS_FR: List<String> = listOf(
        "écrit...",
        "en ligne",
        "sauvegarde",
        "discussion active",
        "en direct",
    )

    val KEYWORD_FILTER_PRESETS_DE: List<String> = listOf(
        "schreibt",
        "online",
        "sichert",
        "aktiver chat",
        "live",
    )

    val KEYWORD_FILTER_PRESETS_IT: List<String> = listOf(
        "sta scrivendo",
        "online",
        "backup in corso",
        "chat attiva",
        "in diretta",
    )

    fun defaultQuickReplies(language: AppLanguage): List<String> = when (language) {
        AppLanguage.ENGLISH -> DEFAULT_QUICK_REPLIES
        AppLanguage.SPANISH -> DEFAULT_QUICK_REPLIES_ES
        AppLanguage.PORTUGUESE_BR -> DEFAULT_QUICK_REPLIES_PT
        AppLanguage.FRENCH -> DEFAULT_QUICK_REPLIES_FR
        AppLanguage.GERMAN -> DEFAULT_QUICK_REPLIES_DE
        AppLanguage.ITALIAN -> DEFAULT_QUICK_REPLIES_IT
    }

    fun keywordFilterPresets(language: AppLanguage): List<String> = when (language) {
        AppLanguage.ENGLISH -> KEYWORD_FILTER_PRESETS
        AppLanguage.SPANISH -> KEYWORD_FILTER_PRESETS_ES
        AppLanguage.PORTUGUESE_BR -> KEYWORD_FILTER_PRESETS_PT
        AppLanguage.FRENCH -> KEYWORD_FILTER_PRESETS_FR
        AppLanguage.GERMAN -> KEYWORD_FILTER_PRESETS_DE
        AppLanguage.ITALIAN -> KEYWORD_FILTER_PRESETS_IT
    }

    val ALL_BUILT_IN_TOOLS: List<String> = listOf(
        TOOL_CAMERA,
        TOOL_TIMER,
        TOOL_RECORDER,
        TOOL_FLASHLIGHT,
        TOOL_SETTINGS,
    )

    fun labelFor(
        id: String,
        resolvedAppLabels: Map<String, String> = emptyMap(),
        language: AppLanguage = AppLanguage.ENGLISH,
    ): String = when {
        id == TOOL_CAMERA -> when (language) {
            AppLanguage.SPANISH, AppLanguage.PORTUGUESE_BR -> "Cámara"
            AppLanguage.FRENCH -> "Caméra"
            AppLanguage.GERMAN -> "Kamera"
            AppLanguage.ITALIAN -> "Fotocamera"
            AppLanguage.ENGLISH -> "Camera"
        }
        id == TOOL_TIMER -> when (language) {
            AppLanguage.SPANISH, AppLanguage.PORTUGUESE_BR -> "Timer 5m"
            AppLanguage.FRENCH -> "Minuteur 5m"
            AppLanguage.GERMAN -> "5m Timer"
            AppLanguage.ITALIAN -> "Timer 5m"
            AppLanguage.ENGLISH -> "5m Timer"
        }
        id == TOOL_RECORDER -> when (language) {
            AppLanguage.SPANISH, AppLanguage.PORTUGUESE_BR -> "Grabar"
            AppLanguage.FRENCH -> "Enregistrer"
            AppLanguage.GERMAN -> "Aufnehmen"
            AppLanguage.ITALIAN -> "Registra"
            AppLanguage.ENGLISH -> "Record"
        }
        id == TOOL_FLASHLIGHT -> when (language) {
            AppLanguage.SPANISH -> "Linterna"
            AppLanguage.PORTUGUESE_BR -> "Lanterna"
            AppLanguage.FRENCH -> "Lampe"
            AppLanguage.GERMAN -> "Lampe"
            AppLanguage.ITALIAN -> "Torcia"
            AppLanguage.ENGLISH -> "Flashlight"
        }
        id == TOOL_SETTINGS -> when (language) {
            AppLanguage.SPANISH -> "Ajustes"
            AppLanguage.PORTUGUESE_BR -> "Ajustes"
            AppLanguage.FRENCH -> "Réglages"
            AppLanguage.GERMAN -> "Einstellungen"
            AppLanguage.ITALIAN -> "Impostazioni"
            AppLanguage.ENGLISH -> "Settings"
        }
        id.startsWith("app:") -> {
            val pkg = id.removePrefix("app:")
            resolvedAppLabels[pkg]
                ?: pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }.ifBlank { "App" }
        }
        else -> id.substringAfterLast('.').replaceFirstChar { it.uppercase() }
    }
}

data class IslandPreferences(
    val appLanguage: AppLanguage = AppLanguage.ENGLISH,
    val islandEnabled: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val overlayRenderMode: OverlayRenderMode = OverlayRenderMode.AUTO_HYBRID,

    // Appearance & Visual Customization
    val capsuleDensity: CapsuleDensity = CapsuleDensity.STANDARD,
    val compactWidthDp: Float = 136f,
    val compactHeightDp: Float = 36f,
    val verticalOffsetDp: Float = 0f,
    val horizontalOffsetDp: Float = 0f,
    val cornerRadiusDp: Float = 24f,
    val transparencyAlpha: Float = 0.94f,
    val accentColorId: String = "nothing_red",
    val showCameraCutoutHole: Boolean = true,
    val expandBelowCamera: Boolean = true,
    val enableSplitPill: Boolean = true,
    val enableLiquidMetaball: Boolean = true,
    val enableRealAudioVisualizer: Boolean = true,
    val enableAlbumArtTinting: Boolean = true,
    val enableMarqueeText: Boolean = true,

    // Animations
    val animationProfile: AnimationProfile = AnimationProfile.ULTRA,
    val animationSpeed: Float = 1.0f,
    val animationIntensity: Float = 1.0f,
    val enableDotMatrixEffects: Boolean = true,
    val enableMicroInteractions: Boolean = true,
    val enableHaptics: Boolean = true,
    val enableBounceFeedback: Boolean = true,

    // Behavior, Fullscreen & Privacy
    val autoExpandOnEvent: Boolean = true,
    val notificationDurationSec: Int = 5,
    val autoCollapseSec: Int = 6,
    val tapAction: IslandTapAction = IslandTapAction.EXPAND_INTERACTIVE,
    val longPressAction: IslandLongPressAction = IslandLongPressAction.OPEN_FULL_PANEL,
    val dismissSwipeBehavior: DismissSwipeBehavior = DismissSwipeBehavior.DISMISS_BOTH,
    val multiEventMode: MultiEventMode = MultiEventMode.SHOW_COUNT_BADGE,
    val queueBehaviorMode: QueueBehaviorMode = QueueBehaviorMode.LATEST_FIRST,
    val notificationSuppressionMode: NotificationSuppressionMode = NotificationSuppressionMode.HEADS_UP_ONLY,
    val landscapeBehavior: LandscapeBehavior = LandscapeBehavior.HIDE,
    val hideWhenStatusBarHidden: Boolean = true,
    val hideWhenIdle: Boolean = false,
    val privacyMaskNotifications: Boolean = false,
    val privacyMaskOnLockscreen: Boolean = true,
    val hideOnLockscreen: Boolean = false,
    val showSystemModeAlerts: Boolean = true,
    val priorityOrder: List<IslandEventCategory> = IslandEventCategory.DEFAULT_PRIORITY,

    // Smart Features
    val enableQuickReplies: Boolean = true,
    val enableVoiceQuickReply: Boolean = true,
    val enableOtpDetector: Boolean = true,
    val enableSmartNotifGrouping: Boolean = true,
    val autoDndOnPomodoro: Boolean = true,
    val showBluetoothAudioBattery: Boolean = true,
    val quickReplyPresets: List<String> = StandbyShortcutCatalog.DEFAULT_QUICK_REPLIES,
    val edgeSwipeControl: EdgeSwipeControlMode = EdgeSwipeControlMode.VOL_LEFT_BRIGHT_RIGHT,
    val standbyShortcuts: List<String> = StandbyShortcutCatalog.DEFAULT_SHORTCUTS,
    val enableGlyphSync: Boolean = false,
    val enableGlyphProgressBar: Boolean = true,
    val essentialPackages: Set<String> = emptySet(),
    val essentialSenders: List<String> = emptyList(),
    val enableOptimalChargeAlarm: Boolean = true,
    val optimalChargeTargetPercent: Int = 80,
    val enableClipVault: Boolean = true,
    val enableBurstAntiSpam: Boolean = true,
    val enableLiveActivities: Boolean = true,
    val enableNetworkSpeedMonitor: Boolean = false,
    val updateRepoSlug: String = "Dragon56YT/Dot-Island",
    val autoCheckUpdates: Boolean = true,
    val dismissedUpdateVersion: String = "",
    val githubUpdateToken: String = "",

    // v1.2 AOD, Plugin Packs, Device Calibration, Advanced Gestures & Context Auto-Layout
    val enableAodMinimalMode: Boolean = true,
    val enableAodBurnInShift: Boolean = true,
    val enableCallsModule: Boolean = true,
    val enableNavigationModule: Boolean = true,
    val enableMediaModule: Boolean = true,
    val enableTimersModule: Boolean = true,
    val enableAudioRecorderModule: Boolean = false,
    val enableBatteryBluetoothModule: Boolean = true,
    val deviceProfileId: String = "auto",
    val compactDoubleTapAction: CompactDoubleTapAction = CompactDoubleTapAction.OFF,
    val compactHorizontalSwipeAction: CompactSwipeAction = CompactSwipeAction.AUTO_CYCLE_OR_MEDIA,

    // v1.3 Visualizers, Context Smart Gestures, Fullscreen Auto-Suppression & Share Shelf
    val visualizerStyle: VisualizerStyle = VisualizerStyle.DOT_MATRIX_EQ,
    val enableEdgeVipGlow: Boolean = true,
    val enableContextSmartGestures: Boolean = true,
    val enableSmartFullscreenSuppression: Boolean = true,
    val enableShareShelf: Boolean = true,
    val enableOutdoorHighContrast: Boolean = false,
    val lastSeenAppVersionCode: Int = 0,
    val lastFeedbackPromptVersionCode: Int = 0,
    val hasShownWelcomeFeedbackPrompt: Boolean = false,

    // v1.4 Full Panel Studio Customization & Differentiated Glyph Patterns
    val fullPanelShowHeaderCount: Boolean = true,
    val fullPanelShowSubTabs: Boolean = true,
    val fullPanelShowEventSwitcher: Boolean = true,
    val fullPanelShowPauseBar: Boolean = true,
    val fullPanelShowTimerPresets: Boolean = true,
    val fullPanelShowQuickTools: Boolean = true,
    val fullPanelTimerPresetsSec: List<Int> = FullPanelToolCatalog.DEFAULT_TIMER_PRESETS_SEC,
    val fullPanelQuickTools: List<String> = FullPanelToolCatalog.DEFAULT_TOOLS,
    val glyphCallPattern: GlyphPatternStyle = GlyphPatternStyle.STROBE,
    val glyphCallIntensity: Float = 1.0f,
    val glyphVipPattern: GlyphPatternStyle = GlyphPatternStyle.DOUBLE_BLINK,
    val glyphVipIntensity: Float = 0.85f,
    val glyphDeliveryPattern: GlyphPatternStyle = GlyphPatternStyle.WAVE,
    val glyphDeliveryIntensity: Float = 0.70f,
    val appGlyphPatterns: Map<String, GlyphPatternStyle> = emptyMap(),

    // Per-app & Content Filters
    val blockedNotificationPackages: Set<String> = emptySet(),
    val appNotificationRules: Map<String, AppNotificationRule> = emptyMap(),
    val appCapsuleProfiles: Map<String, AppCapsuleProfile> = emptyMap(),
    val notificationKeywordFilters: List<String> = emptyList(),
) {
    fun notificationRuleFor(packageName: String): AppNotificationRule {
        appNotificationRules[packageName]?.let { return it }
        if (packageName in blockedNotificationPackages) return AppNotificationRule.BLOCKED
        return AppNotificationRule.FOLLOW_GLOBAL
    }

    fun capsuleProfileFor(packageName: String?): AppCapsuleProfile {
        val pkg = packageName?.trim().orEmpty()
        if (pkg.isBlank()) return AppCapsuleProfile.FOLLOW_GLOBAL
        return appCapsuleProfiles[pkg] ?: AppCapsuleProfile.FOLLOW_GLOBAL
    }

    fun glyphPatternForPackage(packageName: String?): GlyphPatternStyle? {
        val pkg = packageName?.trim().orEmpty()
        if (pkg.isBlank()) return null
        return appGlyphPatterns[pkg]
    }

    fun isPluginModuleEnabled(category: IslandEventCategory): Boolean = when (category) {
        IslandEventCategory.CALL -> enableCallsModule
        IslandEventCategory.NAVIGATION -> enableNavigationModule
        IslandEventCategory.MEDIA -> enableMediaModule
        IslandEventCategory.LIVE_ACTIVITY -> enableLiveActivities
        IslandEventCategory.TIMER -> enableTimersModule
        IslandEventCategory.RECORDING -> enableAudioRecorderModule
        IslandEventCategory.BLUETOOTH, IslandEventCategory.BATTERY -> enableBatteryBluetoothModule
        IslandEventCategory.NOTIFICATION, IslandEventCategory.SYSTEM_EXTRA -> true
    }

    fun isEssentialNotification(
        packageName: String,
        sender: String,
        extraText: String = "",
    ): Boolean {
        if (packageName.isNotBlank() && packageName in essentialPackages) return true
        if (essentialSenders.isEmpty()) return false
        val haystacks = listOf(sender, extraText).filter { it.isNotBlank() }
        return essentialSenders.any { needle ->
            val clean = needle.trim()
            clean.isNotBlank() && haystacks.any { it.contains(clean, ignoreCase = true) }
        }
    }

    fun effectiveLandscapeBehavior(): LandscapeBehavior = landscapeBehavior

    fun shouldHideForLandscape(isLandscape: Boolean): Boolean =
        isLandscape && effectiveLandscapeBehavior() == LandscapeBehavior.HIDE

    fun scaledCompactWidthDp(): Float =
        (compactWidthDp * capsuleDensity.scaleFactor).coerceIn(96f, 220f)

    fun scaledCompactHeightDp(): Float =
        (compactHeightDp * capsuleDensity.scaleFactor).coerceIn(28f, 48f)

    fun withOnboardingPreset(preset: OnboardingSetupPreset): IslandPreferences = when (preset) {
        OnboardingSetupPreset.MINIMAL -> copy(
            capsuleDensity = CapsuleDensity.MINI,
            accentColorId = "pure_white",
            enableLiquidMetaball = false,
            enableDotMatrixEffects = false,
            enableRealAudioVisualizer = false,
            enableAlbumArtTinting = false,
            enableCallsModule = true,
            enableMediaModule = false,
            enableNavigationModule = false,
            enableTimersModule = true,
            enableLiveActivities = false,
            enableBatteryBluetoothModule = false,
            enableAudioRecorderModule = false,
            enableNetworkSpeedMonitor = false,
            enableClipVault = false,
            enableShareShelf = false,
            enableEdgeVipGlow = false,
            fullPanelShowHeaderCount = false,
            fullPanelShowSubTabs = false,
            fullPanelShowEventSwitcher = false,
            fullPanelShowPauseBar = false,
            fullPanelShowTimerPresets = false,
            fullPanelShowQuickTools = true,
            fullPanelQuickTools = listOf(FullPanelToolCatalog.TOOL_TORCH, FullPanelToolCatalog.TOOL_SETTINGS),
        )
        OnboardingSetupPreset.MEDIA_AND_CALLS -> copy(
            capsuleDensity = CapsuleDensity.STANDARD,
            accentColorId = "nothing_red",
            enableLiquidMetaball = true,
            enableDotMatrixEffects = true,
            enableRealAudioVisualizer = true,
            enableAlbumArtTinting = true,
            visualizerStyle = VisualizerStyle.DOT_MATRIX_EQ,
            enableCallsModule = true,
            enableMediaModule = true,
            enableNavigationModule = true,
            enableTimersModule = true,
            enableLiveActivities = true,
            enableBatteryBluetoothModule = true,
            enableAudioRecorderModule = false,
            enableNetworkSpeedMonitor = false,
            enableClipVault = true,
            enableShareShelf = true,
            enableEdgeVipGlow = true,
            fullPanelShowHeaderCount = true,
            fullPanelShowSubTabs = true,
            fullPanelShowEventSwitcher = true,
            fullPanelShowPauseBar = true,
            fullPanelShowTimerPresets = true,
            fullPanelShowQuickTools = true,
            fullPanelTimerPresetsSec = FullPanelToolCatalog.DEFAULT_TIMER_PRESETS_SEC,
            fullPanelQuickTools = listOf(
                FullPanelToolCatalog.TOOL_FOCUS,
                FullPanelToolCatalog.TOOL_TORCH,
                FullPanelToolCatalog.TOOL_DND,
            ),
        )
        OnboardingSetupPreset.FULL_EXPERIENCE -> copy(
            capsuleDensity = CapsuleDensity.STANDARD,
            accentColorId = "nothing_red",
            enableLiquidMetaball = true,
            enableDotMatrixEffects = true,
            enableRealAudioVisualizer = true,
            enableAlbumArtTinting = true,
            visualizerStyle = VisualizerStyle.DOT_MATRIX_EQ,
            enableCallsModule = true,
            enableMediaModule = true,
            enableNavigationModule = true,
            enableTimersModule = true,
            enableLiveActivities = true,
            enableBatteryBluetoothModule = true,
            enableAudioRecorderModule = true,
            enableNetworkSpeedMonitor = true,
            enableClipVault = true,
            enableShareShelf = true,
            enableEdgeVipGlow = true,
            enableGlyphProgressBar = true,
            fullPanelShowHeaderCount = true,
            fullPanelShowSubTabs = true,
            fullPanelShowEventSwitcher = true,
            fullPanelShowPauseBar = true,
            fullPanelShowTimerPresets = true,
            fullPanelShowQuickTools = true,
            fullPanelTimerPresetsSec = FullPanelToolCatalog.DEFAULT_TIMER_PRESETS_SEC,
            fullPanelQuickTools = FullPanelToolCatalog.DEFAULT_TOOLS,
        )
    }

    fun withQuickBundle(bundle: AppearanceQuickBundle): IslandPreferences = when (bundle) {
        AppearanceQuickBundle.AMOLED_MINIMAL -> copy(
            accentColorId = "pure_white",
            capsuleDensity = CapsuleDensity.MINI,
            compactWidthDp = 128f,
            compactHeightDp = 34f,
            cornerRadiusDp = 22f,
            transparencyAlpha = 1.0f,
            enableDotMatrixEffects = false,
            enableLiquidMetaball = false,
            enableSplitPill = true,
            enableAodMinimalMode = true,
            enableAodBurnInShift = true,
            enableAlbumArtTinting = false,
        )
        AppearanceQuickBundle.NOTHING_GLASS -> copy(
            accentColorId = "nothing_red",
            capsuleDensity = CapsuleDensity.XL,
            compactWidthDp = 144f,
            compactHeightDp = 38f,
            cornerRadiusDp = 26f,
            transparencyAlpha = 0.78f,
            showCameraCutoutHole = true,
            expandBelowCamera = true,
            enableDotMatrixEffects = true,
            enableLiquidMetaball = true,
            enableSplitPill = true,
            enableRealAudioVisualizer = true,
            enableAlbumArtTinting = true,
        )
        AppearanceQuickBundle.COMPACT_PRO -> copy(
            accentColorId = "matrix_cyan",
            capsuleDensity = CapsuleDensity.MINI,
            compactWidthDp = 128f,
            compactHeightDp = 34f,
            cornerRadiusDp = 18f,
            transparencyAlpha = 0.92f,
            showCameraCutoutHole = true,
            expandBelowCamera = true,
            enableDotMatrixEffects = true,
            enableLiquidMetaball = true,
            enableSplitPill = true,
            enableMarqueeText = true,
        )
    }
}
