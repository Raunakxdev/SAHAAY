# Offline Mode, Sync Queue & Offline Map Downloading

## 1. Local Room Database (`SahaayDatabase`, v3)
- `alerts` — Primary store for hardware and demo emergency packets.
- `sensor_readings` — Primary local store for Flood Node / Hill Hub / LoRa sensor telemetry with duplicate protection (`reading_id`).
- `offline_map_regions` — Tracks bundled vector corridors (`Chamoli`, `Kinnaur`, `Leh`, `Mangan`), downloadable regional bounding boxes, custom user-selected regions, and MapLibre progress (`downloadProgress`, `downloadedBytes`, `completedTileCount`, `requiredTileCount`, `mapLibreRegionId`).
- `sync_queue` — Outbound queue (`PENDING`, `SYNCING`, `SYNCED`, `RETRY QUEUED`) populated strictly by real `HARDWARE` alerts, status updates, and sensor readings.

## 2. MapLibre Offline Tile Downloading
1. Open the **MAP** tab.
2. Tap **Select Area** to display the interactive bounding-box frame over the focused Himalayan coordinates, enter a region label (optional), and tap **Download Region Tiles** — or open **Map Settings** (gear icon / settings button) to configure the MapLibre Style JSON URI and Max Download Zoom (`7..14`) and download/pause/delete any region.
3. `MapLibreOfflineDownloadManager` creates a real `OfflineTilePyramidRegionDefinition` using `OfflineManager.getInstance(context).createOfflineRegion(...)` and observes byte/tile progress into Room SQLite. If the configured style uses `asset://map/himalaya_style.json` (bundled offline vector fallback) or network is offline, it handles state cleanly without crashing.

## 3. Extended Demo Mode (Isolated Sandbox)
1. On **HOME**, use quick one-tap buttons (`SOS`, `Landslide`, `Medical`) or tap **Custom Demo Alert**.
2. Choose `AlertType`, enter or pick approximate GPS coordinates (or toggle **Omit GPS**), type a custom message, and adjust the `DD/MM/YYYY HH:mm` (IST) timestamp.
3. Every generated record is prefixed `[DEMO]`, tagged `AlertSource.DEMO`, stored only locally in Room, and excluded from `sync_queue` and real SMS dispatch.

## 4. Background Synchronization (`BackendSyncWorker`)
- Scheduled via Android `WorkManager` with `NetworkType.CONNECTED`.
- Reads `SyncQueueEntity` items where `state IN ('PENDING', 'FAILED')`.
- Pushes alerts and status patches to `/api/v1/sync/batch` and `/api/v1/alerts/:id/status`, merges remote hardware alerts via `insertIfUnique`, and updates `lastSyncEpochMs` in DataStore.
