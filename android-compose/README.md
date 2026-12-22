# Netxxus Go — Código Nativo Android (Celular Vertical + Android TV Horizontal)

Esta carpeta contiene la estructura completa de interfaz nativa en **Kotlin + Jetpack Compose** con **Material 3 Expressive**, **Material You (Dynamic Color Android 12+)**, **Edge-to-Edge**, **Predictive Back**, layouts **Material 3 Adaptive** (celular/tablet/plegable) y un **modo Android TV / Google TV horizontal completo (10-foot UI con foco D-pad)** dentro del mismo APK.

## Cómo integrarlo en tu proyecto Android Studio

1. Copiá el contenido de `app/src/main/java/com/netxxus/go/` y `app/src/main/res/drawable/tv_banner.xml` dentro de tu módulo `app/src/main/`.
2. Revisá `AndroidManifest.xml`: incluye `android:enableOnBackInvokedCallback="true"` (Predictive Back), `android.software.leanback` (`required="false"`), `android:banner="@drawable/tv_banner"` y los intent-filter `LAUNCHER` + `LEANBACK_LAUNCHER`.
3. Agregá las dependencias indicadas en `app/build.gradle.kts` (`compose-bom`, `material3`, `material-icons-extended`, `material3-window-size-class`, `lifecycle-viewmodel-compose`, y opcionalmente `media3-exoplayer` + `coil-compose` cuando conectes tus servicios reales).
4. Conectá tus servicios reales en `data/NetxxusSeedData.kt` y `ui/NetxxusViewModel.kt` (marcados con `TODO` claros).

## Detección automática y cambio manual de modo

- En `util/DeviceMode.kt`, `resolveTvMode(context, settings.uiMode)` detecta automáticamente si el dispositivo es **Android TV / Google TV** (`UI_MODE_TYPE_TELEVISION` o `FEATURE_LEANBACK`).
- En **Ajustes -> Modo de interfaz (Celular / TV)** podés elegir entre **Automático**, **Celular (Vertical)** o **TV (Horizontal)** para probar ambos modos desde cualquier dispositivo.

## Estructura

### Común (ambos modos)
- `MainActivity.kt` — `enableEdgeToEdge()`, detección Celular vs TV y enrutamiento a `NetxxusApp` o `TvApp`.
- `util/DeviceMode.kt` — Detección Leanback / TV y resolución del modo de interfaz.
- `ui/theme/` — `Color.kt`, `TypeAndShape.kt`, `Theme.kt` (Dynamic Color Android 12+ + 5 paletas Material You + Oscuro/Claro/Sistema).
- `model/NetxxusModels.kt` — Modelos compartidos + `AppUiMode`, `TvNavTab`, `TvCategory`.
- `data/NetxxusSeedData.kt` — Datos de demostración listos para reemplazar por tu API/Room.
- `ui/NetxxusViewModel.kt` — Estado unidireccional compartido (`StateFlow`) para celular y TV.
- `res/drawable/tv_banner.xml` — Banner vectorial 320x180dp para el launcher de Android TV.

### Modo Celular / Tablet (Vertical / Adaptativo)
- `ui/navigation/NetxxusApp.kt` — `NavigationBar` (móvil) / `NavigationRail` (tablet/plegable), `TopAppBar` y `Predictive Back`.
- `ui/screens/` — `HomeScreen.kt`, `LiveTvScreen.kt`, `MyNetxxusScreen.kt`, `CatalogScreen.kt`, `ProfilePickerScreen.kt`, `SearchScreen.kt`, `DetailSheet.kt`, `PlayerScreen.kt`, `SettingsScreen.kt`, `CastSheet.kt`.

### Modo Android TV / Google TV (Horizontal 10-foot UI / D-pad)
- `ui/tv/TvApp.kt` — Shell horizontal con barra superior flotante, `BackHandler` para control remoto y overlays compartidos.
- `ui/tv/TvFocusComponents.kt` — `tvFocusHighlight` (escala + borde blanco nítido al recibir foco D-pad), `TvAmbientBackground`, `TvTopBar` con reloj en vivo, `TvGuideShortcutCard`, `TvLiveChannelCard` (badge rojo `EN VIVO`), `TvFavoriteChannelTile` (punto esmeralda superior derecho) y `TvLandscapeMediaCard`.
- `ui/tv/TvProfilePickerScreen.kt` — `¿Quién está viendo?` horizontal con anillo de foco, `+ Agregar perfil` y `Administrar perfiles`.
- `ui/tv/TvHomeScreen.kt` — Banner hero panorámico (`Ver`, `Más info`, carrusel), barra `¿Qué te gustaría ver?` (`Programas`, `Pelis y Series`, `Deportes`, `Música`, `Kids`), `Canales en vivo` (`NUEVO` + `Guía de TV`) y `Canales deportivos en vivo`.
- `ui/tv/TvMyNetxxusScreen.kt` — `Canales favoritos`, `Continuar viendo` 16:9, `Mi lista` y `Grabaciones`.
- `ui/tv/TvLiveGuideScreen.kt` — Guía EPG horizontal navegable con D-pad.
- `ui/tv/TvSearchScreen.kt` — Búsqueda horizontal para TV.
