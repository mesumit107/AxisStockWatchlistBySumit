# Axis Direct — Real-Time Stock Watchlist (Android / Kotlin / Jetpack Compose)

A high-frequency, real-time streaming financial Watchlist Android application built with **Kotlin**, **Jetpack Compose**, **Coroutines & Flow**, and **Clean Architecture + MVVM**.

Designed for the **Axis Securities Ltd — Android Real-Time Stock Watchlist Technical Assessment**, this project demonstrates how to ingest rapid live WebSocket price feeds and render smooth, directional green/red flash animations across 10 instruments without UI stutter or unnecessary Jetpack Compose recompositions.

---

## 1. Architecture Overview (Clean Architecture + MVVM)

The project strictly enforces **Clean Architecture** with unidirectional data flow across three decoupled layers (`domain`, `data`, `presentation`) wired via a lightweight dependency injection container (`di`):

```mermaid
flowchart LR
    subgraph Data["Data Layer (com.axis.watchlist.data)"]
        WS["BinanceWebSocketDataSource\n(OkHttp WebSocket)"]
        SIM["MarketSimulatorDataSource\n(NSE Equities & Fallback Engine)"]
        PARSER["BinanceTickerParser\n(Gson DTO Decoder)"]
        REPO_IMPL["StockWatchlistRepositoryImpl\n(Mutex Cache + Reconnect Loop)"]
    end

    subgraph Domain["Domain Layer (com.axis.watchlist.domain)"]
        REPO["StockWatchlistRepository\n(Interface)"]
        UC_OBS["ObserveWatchlistStreamUseCase\n(Filter / Pin / Sort)"]
        UC_MGR["ManageWatchlistStreamUseCase\n(Source / Speed / Lifecycle)"]
        MODEL["StockTicker • PriceDirection\nConnectionState • StreamSource"]
    end

    subgraph Presentation["Presentation Layer (com.axis.watchlist.presentation)"]
        MAPPER["StockUiMapper\n(Background String Formatting)"]
        VM["WatchlistViewModel\n(StateFlow + conflate + flowOn)"]
        UI_STATE["@Immutable StockRowUiModel\n@Stable WatchlistUiState"]
        COMPOSE["WatchlistScreen & StockWatchlistRow\n(drawBehind Flash + Sparkline)"]
    end

    WS --> PARSER --> REPO_IMPL
    SIM --> REPO_IMPL
    REPO_IMPL -.implements.-> REPO
    REPO --> UC_OBS & UC_MGR
    UC_OBS & UC_MGR --> VM
    VM --> MAPPER --> UI_STATE --> COMPOSE
```

### Layer Breakdown

| Layer | Package | Responsibilities |
| :--- | :--- | :--- |
| **Domain** | `com.axis.watchlist.domain` | Pure Kotlin (zero Android dependencies). Defines core business entities (`StockTicker`, `PriceDirection`, `ConnectionState`, `StreamSource`, `SortOption`), repository interfaces (`StockWatchlistRepository`), and use cases (`ObserveWatchlistStreamUseCase`, `ManageWatchlistStreamUseCase`). |
| **Data** | `com.axis.watchlist.data` | Connects to the **Binance Public Combined WebSocket API** (`wss://data-stream.binance.vision/stream` with automatic failover to `wss://stream.binance.com:9443/stream`) via `OkHttpClient`. Includes an **NSE Indian Equities High-Frequency Tick Engine** (`AXISBANK`, `RELIANCE`, `HDFCBANK`, `TCS`, `INFY`, `ICICIBANK`, `SBIN`, `BHARTIARTL`, `ITC`, `LT`) and automatic exponential-backoff reconnection. |
| **Presentation** | `com.axis.watchlist.presentation` | Implements MVVM with `WatchlistViewModel` exposing a lifecycle-aware `StateFlow<WatchlistUiState>`. Renders the Watchlist using Jetpack Compose with draw-phase directional price flashes, live Canvas sparklines, search/sort/pin filters, a live Recomposition HUD, and an interactive Stock Detail bottom sheet. |
| **DI** | `com.axis.watchlist.di` | `AppContainer` provides singleton networking, parser, repository, use case, and `ViewModelProvider.Factory` instances with zero reflection or annotation-processing build overhead. |

---

## 2. Jetpack Compose Performance & Recomposition Optimizations

In high-frequency trading interfaces, naive Compose implementations suffer from severe frame drops because animating background colors or mutating unstable collections causes the entire `LazyColumn` to recompose 60 times per second. This project implements **six targeted optimizations** to guarantee 60/120 FPS smoothness:

### 1. Zero-Recomposition Draw-Phase Flash Animations (`Modifier.drawBehind`)
* **Problem**: Using `animateColorAsState` passed into `Modifier.background(animatedColor)` reads the animation state during the **Composition phase**, forcing the entire row (and its text/icon children) to recompose on every single animation frame (~39 recompositions per 650ms flash).
* **Solution**: Each `StockWatchlistRow` drives an `Animatable(0f)` (`flashProgress`) inside `LaunchedEffect(item.tickSequence)` and reads `flashProgress.value` **exclusively inside `Modifier.drawBehind { ... }` and `Modifier.graphicsLayer { ... }`**.
* **Result**: When a stock ticks up (green flash) or down (red flash), the row recomposes **exactly once** to update the price text, while all 39+ fade-out animation frames execute directly on the GPU RenderNode during the **Draw phase** with **zero additional recompositions**.

### 2. `@Immutable` UI Models & `ImmutableFloatList` Wrapper
* `StockRowUiModel` is annotated with `@Immutable` and contains strictly primitive, `String`, and `ImmutableFloatList` (a structural-equality wrapper around `FloatArray`) properties.
* Because standard `kotlin.collections.List` is treated as unstable by the Compose compiler unless backed by kotlinx.collections.immutable, wrapping normalized sparkline coordinates in `@Immutable class ImmutableFloatList` guarantees that `StockWatchlistRow` is **100% skippable**. When `BTC/USDT` updates, the other 9 rows in the `LazyColumn` are completely skipped.

### 3. Background String Formatting & Sparkline Normalization
* Calling `String.format(Locale.US, ...)` or normalizing min/max sparkline bounds inside `@Composable` functions creates garbage collector pressure during frame rendering.
* `StockUiMapper` pre-computes all formatted display strings (`formattedPrice`, `formattedPriceChange`, `formattedPercentChange`, `formattedVolume`, `formattedBid`, `formattedAsk`) and normalizes sparkline points `[0f..1f]` on `Dispatchers.Default` via `.flowOn(defaultDispatcher)` before emitting `WatchlistUiState`.

### 4. Tabular Numeral Typography (`fontFeatureSettings = "tnum"`)
* Proportional fonts have varying widths for digits (`1` is narrower than `8`), causing rapid price changes to invalidate text width measurements and trigger parent layout passes.
* `TradingTypography` enables OpenType tabular numerals (`tnum`), locking every digit to an identical advance width and eliminating horizontal layout jitter.

### 5. Stable `LazyColumn` Keys, ContentTypes & Memoized Callbacks
* `LazyColumn` specifies `key = { stock -> stock.symbol }` and `contentType = { "watchlist_stock_row" }` so Compose tracks item identity across sorting/pinning changes and reuses composition slots.
* Event callbacks (`viewModel::onSelectStock`, `viewModel::onTogglePinStock`, etc.) are stabilized via `remember(viewModel)` in `WatchlistScreen`.

### 6. Built-In Live Recomposition Telemetry HUD
* Tap the **Speedometer icon** in the top-right bar to toggle the **Recomposition HUD** (`• Recomp #N` on each row + `ticks/s` counter in the header).
* You can visually verify that when a single stock flashes green or red, **only that row's recomposition counter increments by 1**, while its smooth 650ms fade-out flash completes with 0 extra recompositions.

---

## 3. Features Included

* **Dual Real-Time Feeds**:
  * **Binance Live WebSocket**: Streams live market trades/tickers from `wss://data-stream.binance.vision/stream` (with automatic failover to `wss://stream.binance.com:9443/stream`) for 10 major pairs (`BTC`, `ETH`, `SOL`, `BNB`, `XRP`, `ADA`, `DOGE`, `AVAX`, `DOT`, `LINK`).
  * **NSE Equities Feed**: High-frequency orderbook simulator for 10 flagship Indian equities (`AXISBANK`, `RELIANCE`, `HDFCBANK`, `TCS`, `INFY`, `ICICIBANK`, `SBIN`, `BHARTIARTL`, `ITC`, `LT`) so reviewers can test rapid ticks even outside market hours or on restricted corporate networks.
* **Configurable Stress-Test Cadence**: Switch between `1x Live`, `3x Rapid`, and `10x Stress` tick rates in the header to test UI smoothness under heavy load.
* **Interactive Watchlist Controls**:
  * Search by symbol or company name.
  * Sort by `Default`, `Price ↓`, `Price ↑`, `Gainers %`, `Losers %`, `Volume ↓`, or `A–Z`.
  * Pin/Unpin favorite stocks to the top of the watchlist (`Pinned` filter chip included).
  * Pause / Resume live stream & manual 1-tap WebSocket Reconnect.
* **Interactive Stock Detail Bottom Sheet**: Tap any stock row to inspect its live updating 24-tick Canvas trajectory chart, Day's Low-to-High range bar, Best Bid / Best Ask spread, and Open/Volume stats.

---

## 4. Instructions to Build, Test & Run

### Prerequisites
* **Android Studio** Ladybug / Koala or newer (or command-line Android SDK with `compileSdk 35`)
* **JDK 17+**
* No API key is required (uses public WebSocket endpoints + built-in fallback engine).

### Run from Android Studio
1. Open the project root directory in **Android Studio**.
2. Let Gradle sync complete.
3. Select an Android Emulator or physical device (API 26+) and click **Run (`▶`)**.

### Run from Command Line
```bash
# Run unit tests (Domain, Parser, Repository, and UI Mapper tests)
./gradlew testDebugUnitTest

# Assemble the Debug APK
./gradlew assembleDebug
```
The generated APK will be located at `app/build/outputs/apk/debug/app-debug.apk`.

---

## 5. Key Trade-Offs Made

1. **Conflated StateFlow (`conflate()`) vs. Unbounded Event Queue**:
   * *Trade-off*: In a visual watchlist, the user only cares about the *latest* price on the next 16.6ms display VSYNC frame, not intermediate sub-millisecond ticks that occurred between frames. Using `conflate()` drops intermediate obsolete states when the UI is busy, preventing backpressure lag while keeping the displayed price 100% real-time.
2. **Automatic Fallback Simulator on WebSocket Failure**:
   * *Trade-off*: Public crypto WebSockets (`binance.com`) are occasionally blocked on corporate/ISP networks. Rather than leaving the reviewer with a blank or static screen if their firewall blocks port `9443`/`443`, `StockWatchlistRepositoryImpl` automatically engages a fallback tick generator while continuing exponential-backoff WebSocket reconnection attempts in the background, clearly badging the connection state in the top bar.
3. **Explicit DI Container (`AppContainer`) vs. Dagger Hilt KAPT**:
   * *Trade-off*: Standard JSR-330 `@Inject` and `@Singleton` annotations are used across all Domain and Data classes for full architectural modularity, wired via a deterministic Kotlin `AppContainer`. This avoids KAPT stub-generation overhead and keeps incremental builds fast and compatible across Gradle 8.x and 9.x.
