# Netxxus Go — Código Nativo Android (Celular Vertical + Android TV Horizontal)

Esta carpeta contiene la estructura completa de interfaz nativa en **Kotlin + Jetpack Compose** con:
- **Jetpack Compose** 100% declarativo (sin XML para vistas/layouts).
- **Material 3 Expressive (`material3:1.4.0-alpha08`)**: `MotionScheme.expressive()` / `MotionScheme.standard()`, escala tipográfica completa `NetxxusTypography` (con punto de reemplazo para `.ttf` propios en `res/font/`), `ExpressiveShapes` activables, `ExtendedFloatingActionButton`, `PrimaryScrollableTabRow` y animaciones de foco/transición.
- **Material You / Dynamic Color (Android 12+)**: `dynamicDarkColorScheme` / `dynamicLightColorScheme` + 5 paletas de respaldo + Claro / Oscuro / Sistema.
- **Edge-to-Edge + Predictive Back**: `enableEdgeToEdge()`, `android:enableOnBackInvokedCallback="true"` y `BackHandler` jerárquico en móvil, tablet y TV.
- **Material 3 Adaptive**: `WindowWidthSizeClass` (`NavigationBar` + `ModalNavigationDrawer` en celular, `NavigationRail` en tablet/plegable), **`ListDetailPaneScaffold`** en `CatalogScreen.kt` (lista + detalle simultáneos en tablet/plegable) y modo **Android TV horizontal** dedicado (`LEANBACK_LAUNCHER` + `tv_banner.xml`).
- **Componentes M3 modernos**: `LargeTopAppBar` colapsable (`exitUntilCollapsedScrollBehavior`), `TopAppBar` con selector de categoría (`Deportes ▾`), `ModalNavigationDrawer`, `NavigationBar`, `NavigationRail`, `SearchBar` (`SearchBarDefaults.InputField`), `ModalBottomSheet`, `FilterChip`.

## Cómo integrarlo en tu proyecto Android Studio

1. Copiá el contenido de `app/src/main/java/com/netxxus/go/` y `app/src/main/res/drawable/tv_banner.xml` dentro de tu módulo `app/src/main/`.
2. Revisá `AndroidManifest.xml` (`enableOnBackInvokedCallback`, `leanback`, `tv_banner`, `LAUNCHER` + `LEANBACK_LAUNCHER`).
3. Agregá las dependencias de `app/build.gradle.kts` (`material3:1.4.0-alpha08`, `material3-window-size-class`, `material3.adaptive:adaptive`, `adaptive-layout`, `adaptive-navigation`, `material-icons-extended`).
4. Opcional: agregá las fuentes `.ttf` (`Outfit` / `Plus Jakarta Sans`) en `res/font/` y reemplazá `FontFamily.SansSerif` en `ui/theme/TypeAndShape.kt`.
5. Conectá tus servicios reales en `data/NetxxusSeedData.kt` y `ui/NetxxusViewModel.kt` (y ExoPlayer/Media3 + Coil en los `TODO`).

## Detección automática y cambio manual de modo (Celular / TV)

- `util/DeviceMode.kt` detecta Android TV / Google TV (`UI_MODE_TYPE_TELEVISION` o `FEATURE_LEANBACK`).
- En **Ajustes -> Modo de interfaz (Celular / TV)** podés alternar entre **Automático**, **Celular (Vertical)** o **TV (Horizontal)**.

## Estructura

- `MainActivity.kt` — `enableEdgeToEdge()`, enrutamiento automático/manual a `NetxxusApp` (celular/tablet) o `TvApp` (TV horizontal).
- `ui/theme/` — `Color.kt`, `TypeAndShape.kt`, `Theme.kt` (`MotionScheme.expressive()` + Dynamic Color Android 12+).
- `ui/navigation/NetxxusApp.kt` — `ModalNavigationDrawer`, `NavigationBar`, `NavigationRail`, `LargeTopAppBar` colapsable y `TopAppBar` con dropdown de categoría en Inicio.
- `ui/screens/` —
  - `HomeScreen.kt`: hero centrado alto con botón `▷ Reproducir` bordeado y puntos, `Canales en vivo >`, `Continuar viendo >`, FAB violeta `Tendencias`, y vista `Deportes` (`Canales deportivos >`, `Torneo Clausura` azul estadio, `Más Deportes en vivo`).
  - `LiveTvScreen.kt`: guía EPG móvil con filtros y DVR.
  - `MyNetxxusScreen.kt`: `Mi lista` (`Favoritos` en tiles), `Continuar viendo` en grilla **3 columnas** con menú `⋮` y barra de progreso, y `Grabaciones`.
  - `CatalogScreen.kt`: **`ListDetailPaneScaffold`** adaptativo (lista + detalle en tablet/plegable).
  - `ProfilePickerScreen.kt`: `Elegí un perfil` con círculos con aro de color/activo, Modo Kids y PIN.
  - `SearchScreen.kt`: `SearchBar` Material 3.
  - `DetailSheet.kt`, `PlayerScreen.kt`, `SettingsScreen.kt`, `CastSheet.kt`.
- `ui/tv/` — `TvApp.kt`, `TvFocusComponents.kt` (`tvFocusHighlight` D-pad, fondo radial esmeralda, `TvTopBar` flotante con reloj en vivo), `TvProfilePickerScreen.kt` (`¿Quién está viendo?`), `TvHomeScreen.kt` (hero panorámico con badge circular, `¿Qué te gustaría ver?`, `Canales en vivo` + `NUEVO` + `Guía de TV`, `Canales deportivos en vivo` + badge `EN VIVO`), `TvMyNetxxusScreen.kt` (`Canales favoritos` con punto esmeralda + `Continuar viendo` 16:9), `TvLiveGuideScreen.kt`, `TvSearchScreen.kt`.
