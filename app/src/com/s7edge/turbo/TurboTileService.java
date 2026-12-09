package com.s7edge.turbo;

import android.os.Handler;
import android.os.Looper;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.widget.Toast;

import java.util.concurrent.Executors;

public class TurboTileService extends TileService {

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    public void onStartListening() {
        super.onStartListening();
        Tile t = getQsTile();
        if (t != null) {
            t.setState(Tile.STATE_ACTIVE);
            t.setLabel("S7 Turbo");
            t.updateTile();
        }
    }

    @Override
    public void onClick() {
        super.onClick();
        Tile t = getQsTile();
        if (t != null) {
            t.setLabel("Limpiando...");
            t.updateTile();
        }
        Executors.newSingleThreadExecutor().execute(() -> {
            long before = TurboEngine.readMemInfoKb()[0] / 1024;
            int killed = TurboEngine.killBackgroundApps(this, null);
            TurboEngine.cleanCachesAndJunk(this);
            TurboEngine.applyNativeOsTurbo(this, true);
            try { Thread.sleep(350); } catch (InterruptedException ignored) {}
            long after = TurboEngine.readMemInfoKb()[0] / 1024;
            long diff = after - before;

            mainHandler.post(() -> {
                Tile tile = getQsTile();
                if (tile != null) {
                    tile.setState(Tile.STATE_ACTIVE);
                    tile.setLabel("S7 Turbo");
                    tile.updateTile();
                }
                String msg = "S7 Turbo: " + after + " MB libres"
                        + (diff > 0 ? " (+" + diff + " MB)" : "")
                        + " · " + killed + " proc.";
                Toast.makeText(getApplicationContext(), msg, Toast.LENGTH_SHORT).show();
            });
        });
    }
}

