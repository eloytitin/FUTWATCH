package es.futsal.goles;

import android.content.Context;
import androidx.concurrent.futures.ResolvableFuture;
import androidx.wear.protolayout.ActionBuilders;
import androidx.wear.protolayout.DeviceParametersBuilders;
import androidx.wear.protolayout.LayoutElementBuilders;
import androidx.wear.protolayout.ModifiersBuilders;
import androidx.wear.protolayout.ResourceBuilders;
import androidx.wear.protolayout.TimelineBuilders;
import androidx.wear.protolayout.material.ChipColors;
import androidx.wear.protolayout.material.Colors;
import androidx.wear.protolayout.material.CompactChip;
import androidx.wear.protolayout.material.Text;
import androidx.wear.protolayout.material.Typography;
import androidx.wear.protolayout.material.layouts.PrimaryLayout;
import androidx.wear.tiles.RequestBuilders;
import androidx.wear.tiles.TileBuilders;
import androidx.wear.tiles.TileService;
import com.google.common.util.concurrent.ListenableFuture;

/**
 * Tile (pantalla que sale al deslizar desde la esfera): marcador y un único botón principal, "Dictar gol".
 * Tocar el marcador abre la app.
 */
public class ScoreTile extends TileService {
    private static final String RES_VERSION = "1";

    static void refresh(Context c) {
        try { getUpdater(c).requestUpdate(ScoreTile.class); } catch (Exception ignored) { }
    }

    @Override protected ListenableFuture<TileBuilders.Tile> onTileRequest(RequestBuilders.TileRequest req) {
        Store s = new Store(this, false);
        DeviceParametersBuilders.DeviceParameters dp = req.getDeviceConfiguration();

        String sub;
        if (s.finished()) sub = "Partido finalizado";
        else if (!s.hasTeams()) sub = "Sin equipos";
        else if (s.start() != 0) sub = "Blanco · Color";
        else sub = "Partido preparado";

        LayoutElementBuilders.LayoutElement score = new LayoutElementBuilders.Box.Builder()
                .addContent(new LayoutElementBuilders.Column.Builder()
                        .addContent(new Text.Builder(this, s.score(Store.BLANCO) + " - " + s.score(Store.COLOR))
                                .setTypography(Typography.TYPOGRAPHY_DISPLAY2)
                                .setColor(androidx.wear.protolayout.ColorBuilders.argb(0xFFFFFFFF)).build())
                        .addContent(new Text.Builder(this, sub)
                                .setTypography(Typography.TYPOGRAPHY_CAPTION1)
                                .setColor(androidx.wear.protolayout.ColorBuilders.argb(0xFFAAAAAA)).build())
                        .build())
                .setModifiers(new ModifiersBuilders.Modifiers.Builder()
                        .setClickable(launch("abrir", "abrir")).build())
                .build();

        boolean canScore = s.hasTeams() && !s.finished();
        CompactChip chip = new CompactChip.Builder(this,
                canScore ? "Dictar gol" : "Abrir",
                canScore ? launch("dictar", "dictar") : launch("abrir2", "abrir"), dp)
                .setChipColors(ChipColors.primaryChipColors(new Colors(0xFF2E7D32, 0xFFFFFFFF, 0xFF303030, 0xFFFFFFFF)))
                .build();

        PrimaryLayout layout = new PrimaryLayout.Builder(dp)
                .setPrimaryLabelTextContent(new Text.Builder(this, "Goles Futsal")
                        .setTypography(Typography.TYPOGRAPHY_CAPTION1)
                        .setColor(androidx.wear.protolayout.ColorBuilders.argb(0xFF81C784)).build())
                .setContent(score)
                .setPrimaryChipContent(chip)
                .build();

        TileBuilders.Tile tile = new TileBuilders.Tile.Builder()
                .setResourcesVersion(RES_VERSION)
                .setTileTimeline(TimelineBuilders.Timeline.fromLayoutElement(layout))
                .build();
        ResolvableFuture<TileBuilders.Tile> f = ResolvableFuture.create();
        f.set(tile);
        return f;
    }

    @Override protected ListenableFuture<ResourceBuilders.Resources> onTileResourcesRequest(RequestBuilders.ResourcesRequest req) {
        ResolvableFuture<ResourceBuilders.Resources> f = ResolvableFuture.create();
        f.set(new ResourceBuilders.Resources.Builder().setVersion(RES_VERSION).build());
        return f;
    }

    /** Abre el marcador; con accion=dictar, directamente el dictado del gol. */
    private ModifiersBuilders.Clickable launch(String id, String accion) {
        return new ModifiersBuilders.Clickable.Builder()
                .setId(id)
                .setOnClick(new ActionBuilders.LaunchAction.Builder()
                        .setAndroidActivity(new ActionBuilders.AndroidActivity.Builder()
                                .setPackageName(getPackageName())
                                .setClassName(MainActivity.class.getName())
                                .addKeyToExtraMapping("accion", new ActionBuilders.AndroidStringExtra.Builder()
                                        .setValue(accion).build())
                                .build())
                        .build())
                .build();
    }
}
