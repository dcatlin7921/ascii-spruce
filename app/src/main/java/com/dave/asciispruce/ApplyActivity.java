// ASCII Spruce for Android. Original 3D ASCII Christmas Tree designed and
// developed by Jesse C. Hale (JesseCHale), Copyright (c) 2026, MIT License.
// https://github.com/JesseCHale/HaleHound-ASCII-Tree

package com.dave.asciispruce;

import android.app.Activity;
import android.app.WallpaperManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

/** Open the system preview. Only the system picker applies the wallpaper. */
public final class ApplyActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Intent preview = new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                        new ComponentName(this, SpruceWallpaper.class));
        if (!open(preview) && !open(new Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))) {
            Toast.makeText(this, R.string.choose_manually, Toast.LENGTH_LONG).show();
        }
        finish();
    }

    private boolean open(Intent intent) {
        try {
            startActivity(intent);
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        }
    }
}
