package pt.ubi.pdm.maoamiga.ui.comum;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.MotionEvent;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.data.entity.Lugar;

import org.osmdroid.config.Configuration;
import org.osmdroid.config.IConfigurationProvider;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.CustomZoomButtonsController;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polygon;

import java.io.File;
import java.util.List;

/**
 * Mapa OpenStreetMap (biblioteca osmdroid): não precisa de chave nem de conta.
 * As imagens do mapa precisam de internet, mas ficam em cache; sem rede o mapa
 * aparece cinzento e o resto da app continua a funcionar.
 */
public final class Mapa {

    /** Centro por omissão quando ainda não há lugares: a Covilhã. */
    public static final GeoPoint CENTRO_POR_OMISSAO = new GeoPoint(40.2806, -7.5044);
    public static final double ZOOM_RUA = 16.0;
    private static final double ZOOM_CIDADE = 13.0;
    private static final int MARGEM_PX = 120;

    private Mapa() {
    }

    /** Chamado uma vez no arranque da app (MaoAmigaApp), antes de qualquer mapa ser criado. */
    public static void configurar(Context context) {
        IConfigurationProvider configuracao = Configuration.getInstance();
        // O OpenStreetMap exige que cada app se identifique
        configuracao.setUserAgentValue(context.getPackageName());
        // Cache dentro da pasta privada da app: não pede autorização de armazenamento
        File base = new File(context.getCacheDir(), "osmdroid");
        configuracao.setOsmdroidBasePath(base);
        configuracao.setOsmdroidTileCache(new File(base, "tiles"));
    }

    @SuppressLint("ClickableViewAccessibility")
    public static void preparar(MapView mapa) {
        mapa.setTileSource(TileSourceFactory.MAPNIK);
        // Aproximar/afastar: com dois dedos, com toque duplo ou com os botões + e −
        mapa.setMultiTouchControls(true);
        mapa.getZoomController().setVisibility(CustomZoomButtonsController.Visibility.ALWAYS);
        mapa.setMinZoomLevel(4.0);
        mapa.setMaxZoomLevel(19.0); // o OpenStreetMap não tem imagens com mais detalhe
        mapa.getController().setZoom(ZOOM_CIDADE);
        mapa.getController().setCenter(CENTRO_POR_OMISSAO);
        // Dentro de um ecrã que faz scroll, o gesto de arrastar fica para o mapa
        mapa.setOnTouchListener((vista, evento) -> {
            if (evento.getAction() == MotionEvent.ACTION_DOWN && vista.getParent() != null) {
                vista.getParent().requestDisallowInterceptTouchEvent(true);
            }
            return false;
        });
    }

    /** Desenha a zona de aviso (círculo verde) e o marcador de um lugar. */
    public static Marker desenharLugar(MapView mapa, Lugar lugar) {
        GeoPoint centro = new GeoPoint(lugar.latitude, lugar.longitude);
        mapa.getOverlays().add(criarZona(mapa, centro, lugar.raioMetros));
        Marker marcador = new Marker(mapa);
        marcador.setPosition(centro);
        marcador.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        marcador.setTitle(lugar.nome);
        mapa.getOverlays().add(marcador);
        return marcador;
    }

    public static Polygon criarZona(MapView mapa, GeoPoint centro, int raioMetros) {
        Context context = mapa.getContext();
        int verde = ContextCompat.getColor(context, R.color.menta_texto);
        Polygon zona = new Polygon(mapa);
        zona.setPoints(Polygon.pointsAsCircle(centro, raioMetros));
        zona.getFillPaint().setColor(ColorUtils.setAlphaComponent(verde, 50));
        zona.getOutlinePaint().setColor(verde);
        zona.getOutlinePaint().setStrokeWidth(4f);
        zona.setInfoWindow(null);
        return zona;
    }

    /** Ajusta o zoom para mostrar todos os pontos (ou centra no único que existe). */
    public static void mostrarTodos(MapView mapa, List<GeoPoint> pontos) {
        if (pontos.isEmpty()) {
            return;
        }
        if (pontos.size() == 1) {
            mapa.getController().setZoom(ZOOM_RUA);
            mapa.getController().setCenter(pontos.get(0));
            return;
        }
        // O mapa só sabe o seu tamanho depois de desenhado
        mapa.post(() -> mapa.zoomToBoundingBox(BoundingBox.fromGeoPointsSafe(pontos), false, MARGEM_PX));
    }
}
