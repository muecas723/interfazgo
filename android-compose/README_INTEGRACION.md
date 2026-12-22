# Netxxus Go — Guía de integración de la nueva UI

Todos los archivos de `app/src/main/kotlin/com/netxxus/go/` están adaptados a tus contratos reales (**sin mocks, sin `NetxxusSeedData`, sin `PlayerScreen` fake**).

## 1. Qué copiar en tu repo real

Copiá únicamente `app/src/main/kotlin/com/netxxus/go/`:
- `MainActivity.kt` (reemplaza el monolito; mantiene `@AndroidEntryPoint`, `enableEdgeToEdge()`, `NativeVault.checkpoint()` en `onResume()` y `DeviceModeManager.isTv(...)`).
- `util/NetxxusHelpers.kt` (`tmdbImageUrl`, `channelLogoCandidates`, `openVideoServer`, `openCanal`, mappers de `HomeItem` y `ServidoresDecryptor.Server`).
- `ui/NetxxusViewModel.kt` (`@HiltViewModel`, `@Inject constructor(repo: PelisJuanitaRepository, @ApplicationContext context: Context)`).
- `ui/theme/` (`Color.kt`, `TypeAndShape.kt`, `Theme.kt` con `NetxxusGoTheme(darkTheme = true)` + `MotionScheme.expressive()` + Dynamic Color Android 12+).
- `ui/components/NetxxusComponents.kt` (`NetxxusMark`, `RemoteArtwork`, `PosterCard`, `ChannelCard`, `AgendaCard`, `ServerRowList`, `StateMessageBox`).
- `ui/navigation/NetxxusApp.kt` (`ModalNavigationDrawer` + `NavigationBar` / `NavigationRail` + `LargeTopAppBar` + Predictive Back).
- `ui/screens/` (`HomeScreen.kt`, `LiveTvScreen.kt`, `MoviesAndSeriesScreens.kt`, `AgendaScreen.kt`, `DetailSheet.kt`, `SearchScreen.kt`, `SettingsScreen.kt`).
- `ui/tv/` (`TvFocusComponents.kt`, `TvScreens.kt`, `TvApp.kt`).

**NO sobrescribir** tu núcleo real: `core/`, `network/`, `data/`, `di/`, `player/`, `DeviceModeManager.kt`, `NetxxusGoApplication.kt`, `AndroidManifest.xml`.

## 2. Dependencias Gradle a verificar/agregar

Mantené tus versiones de Kotlin/Hilt/Media3/Retrofit/Moshi y agregá solo si faltan:
- `androidx.hilt:hilt-navigation-compose` (para `hiltViewModel()`)
- `androidx.compose.material3:material3:1.4.0-alpha08` (para `MotionScheme.expressive()`, `LargeTopAppBar`, `SearchBar`, `ModalNavigationDrawer`)
- `androidx.compose.material3:material3-window-size-class`
- `androidx.compose.material3.adaptive:adaptive:1.0.0`
- `androidx.compose.material3.adaptive:adaptive-layout:1.0.0`
- `androidx.compose.material3.adaptive:adaptive-navigation:1.0.0`
- `androidx.compose.material:material-icons-extended`
- `io.coil-kt:coil-compose` (si usás Coil 3, cambiá el import a `coil3.compose.AsyncImage`)

## 3. Supuestos declarados (revisar en 1 minuto al compilar)

1. **`ServidoresDecryptor` import y propiedades**: se asumió paquete `com.netxxus.go.core.ServidoresDecryptor` y campos `nombre`, `url`, `idioma`, `calidad` en `ServidoresDecryptor.Server`. Todo está aislado en las 3 funciones de extensión al final de `util/NetxxusHelpers.kt`.
2. **`NativeVault` import**: se asumió `com.netxxus.go.core.NativeVault` con `.checkpoint()` y `.secret(key)`.
3. **`PlayerActivity` y `AgendaEmbedActivity` imports**: se asumieron en `com.netxxus.go.player.*` con firmas exactas:
   - `PlayerActivity.startCanal(context: Context, canal: Canal)`
   - `PlayerActivity.startUrl(context: Context, url: String, title: String)`
   - `AgendaEmbedActivity.intent(context: Context, title: String, url: String): Intent`
4. **`HomeSection` / `HomeItem`**: si un `HomeItem` trae `m3u8`/`dash`/`embed` o `tipo` de canal, se convierte con `toCanal()` y llama a `PlayerActivity.startCanal`; si es serie abre `openSerieDetail(slug)`; si es película abre `openMovieDetail(slug)`.
5. **`InterfaceMode.AUTO.title`**: en `SettingsScreen.kt` se renderiza `"Automático"` limpio en UTF-8 sin depender del encoding roto del enum.
6. **`AgendaItem.country`**: se asumió no nulo (`country.name`, `country.logoUrl`). Si es nullable, agregá `?.` en `AgendaCard` y `TvAgendaTile`.

## 4. Qué quedó deshabilitado / eliminado (por no tener backend real)

- Perfiles / control parental PIN
- Grabaciones / Cloud DVR
- Cast / Chromecast selector
- Recordatorios de partidos
- Continuar viendo / Mi lista persistente
- Programación EPG ficticia en la guía de TV (solo muestra canales reales)
- `PlayerScreen` mock y `NetxxusSeedData`
