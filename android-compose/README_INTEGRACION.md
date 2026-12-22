# Netxxus Go — Guía de integración de la nueva UI

Todos los archivos de `app/src/main/kotlin/com/netxxus/go/` están adaptados a tus contratos reales (**sin mocks, sin `NetxxusSeedData`, sin `PlayerScreen` fake**).

## 1. Qué copiar en tu repo real

Copiá únicamente `app/src/main/kotlin/com/netxxus/go/`:
- `MainActivity.kt` (reemplaza el monolito; mantiene `@AndroidEntryPoint`, `enableEdgeToEdge()`, `NativeVault.checkpoint()` en `onResume()` y `DeviceModeManager.isTv(...)`).
- `util/NetxxusHelpers.kt` (`tmdbImageUrl`, `channelLogoCandidates`, `openVideoServer`, `openCanal`, mappers de `HomeItem` y `ServidoresDecryptor.Server`).
- `ui/NetxxusViewModel.kt` (`@HiltViewModel`, `@Inject constructor(repo: PelisJuanitaRepository, @ApplicationContext context: Context)`, `refreshConfig()` seguro con `runCatching`, estados `Loading / Error / Retry`).
- `ui/theme/` (`Color.kt`, `TypeAndShape.kt`, `Theme.kt` con `NetxxusGoTheme(darkTheme = true)` + `MotionScheme.expressive()` + Dynamic Color Android 12+).
- `ui/components/NetxxusComponents.kt` (`NetxxusMark`, `RemoteArtwork`, `PosterCard`, `ChannelCard`, `AgendaCard`, `ServerRowList`, `StateMessageBox`).
- `ui/navigation/NetxxusApp.kt` (`ModalNavigationDrawer` + `NavigationBar` / `NavigationRail` + `LargeTopAppBar` + Predictive Back).
- `ui/screens/` (`HomeScreen.kt`, `LiveTvScreen.kt`, `MoviesAndSeriesScreens.kt`, `AgendaScreen.kt`, `DetailSheet.kt`, `SearchScreen.kt`, `SettingsScreen.kt`).
- `ui/tv/` (`TvFocusComponents.kt`, `TvScreens.kt`, `TvApp.kt`).

**NO sobrescribir** tu núcleo real: `core/`, `network/`, `data/`, `di/`, `player/`, `DeviceModeManager.kt`, `NetxxusGoApplication.kt`, `AndroidManifest.xml`, ni tu `build.gradle.kts`.

## 2. Diff exacto de dependencias para tu `build.gradle.kts`

Mantené tus dependencias existentes (Compose BOM, Hilt, KSP, Media3, Retrofit/Gson/Moshi, Coil) y agregá solo las que te falten:

```kotlin
// lifecycle-runtime-compose (para collectAsStateWithLifecycle)
implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

// Hilt Navigation Compose (si no la tenés ya, para hiltViewModel())
implementation("androidx.hilt:hilt-navigation-compose:1.2.0")

// Material Icons Extended (iconos extra usados en TopBar, Ajustes, TV, etc.)
implementation("androidx.compose.material:material-icons-extended") // usa versión de tu Compose BOM

// Material 3 WindowSizeClass (para calculateWindowSizeClass en MainActivity)
implementation("androidx.compose.material3:material3-window-size-class") // usa versión de tu Compose BOM

// Material 3 Adaptive (para ListDetailPaneScaffold en MoviesScreen / SeriesScreen)
// Nota: NO se usa NavigationSuiteScaffold (usamos NavigationBar / NavigationRail directos),
// así que NO hace falta agregar material3-adaptive-navigation-suite.
implementation("androidx.compose.material3.adaptive:adaptive:1.3.0")
implementation("androidx.compose.material3.adaptive:adaptive-layout:1.3.0")
implementation("androidx.compose.material3.adaptive:adaptive-navigation:1.3.0")

// Material 3 Expressive (MotionScheme.expressive() / ExperimentalMaterial3ExpressiveApi)
// IMPORTANTE: NO usar 1.4.0-alpha08 (no incluye MotionScheme.expressive()).
// Usar 1.4.0-alpha14+ o preferentemente 1.5.0 estable:
implementation("androidx.compose.material3:material3:1.5.0")

// Carga de imágenes (Coil 2.x). Si ya usás Coil 3.x, cambiá el import a coil3.compose.AsyncImage.
implementation("io.coil-kt:coil-compose:2.7.0")
```

### Compatibilidad importante de `material3`
- **`1.4.0-alpha08` NO trae `MotionScheme.expressive()`**: te va a dar `Unresolved reference: MotionScheme` / `ExperimentalMaterial3ExpressiveApi`.
- **`MotionScheme.expressive()`** apareció recién en **`1.4.0-alpha14`** y se estabilizó en **`1.5.0`**. Si tu Compose BOM fija una versión anterior de `material3`, declararla explícitamente (`implementation("androidx.compose.material3:material3:1.5.0")`) hace override de la versión del BOM.
- Si preferís quedarte en la versión estable de `material3` que ya trae tu BOM (sin `1.4.0-alpha14+` ni `1.5.0`), simplemente quitá `motionScheme = ...` y `@OptIn(ExperimentalMaterial3ExpressiveApi::class)` de `ui/theme/Theme.kt`.
- `adaptive-navigation` (`1.0.0` hasta `1.3.0`): `navigator.navigateTo(...)` y `navigator.navigateBack()` son `suspend`, y ya están llamados dentro de `scope.launch { ... }` en `MoviesAndSeriesScreens.kt`.

## 3. Imports y contratos reales aplicados

- `com.netxxus.go.core.security.NativeVault` (`MainActivity.kt`, `util/NetxxusHelpers.kt`).
- `com.netxxus.go.core.crypto.ServidoresDecryptor` (`util/NetxxusHelpers.kt`, `ui/NetxxusViewModel.kt`, `ui/components/NetxxusComponents.kt`, `ui/screens/DetailSheet.kt`, `ui/screens/MoviesAndSeriesScreens.kt`).
- `ServidoresDecryptor.Server`:
  - `displayLabel()` -> `displayName.ifBlank { "Servidor" }`
  - `streamUrl()` -> `url.trim()`
  - `metaLabel()` -> `idioma`, `calidad` y `"Directo"` / `"Embed"` según `isDirectStreamUrl(...)`
- `PlayerActivity.startCanal(context, canal)` / `PlayerActivity.startUrl(context, url, title)` y `AgendaEmbedActivity.intent(context, title, url)` conservados intactos.
- `DeviceModeManager` (`AUTO` / `TV` / `MOBILE`) y `NativeVault.checkpoint()` en `onResume()` conservados intactos.
- `NetxxusViewModel.init`: llama a `refreshConfigAndAll()` que ejecuta `runCatching { repo.refreshConfig() }` antes de cargar los feeds manteniendo sus estados `Loading / Error / Retry`.

## 4. Supuestos mínimos a verificar al compilar

1. **`repo.refreshConfig()`**: se asumió `suspend fun refreshConfig()` sin parámetros en `PelisJuanitaRepository`. Si no existe o tiene otra firma, quitá o ajustá esa línea en `refreshConfigAndAll()` / `refreshConfig()` dentro de `ui/NetxxusViewModel.kt`.
2. **`AgendaItem.country`**: se asumió no nulo (`country.name`, `country.logoUrl`). Si es nullable, agregá `?.` en `AgendaCard` y `TvAgendaTile`.
3. **`HomeItem.toCanal()`**: si `HomeItem` incluye `dash`/`m3u8`/`embed` o `tipo` de canal, se convierte a `Canal` y abre `PlayerActivity.startCanal`.
4. **Caché de snapshots cifrados**: se mantiene delegado a `PelisJuanitaRepository` (el ViewModel no duplica ni pisa la caché interna de tu repositorio real).
