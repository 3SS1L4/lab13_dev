package com.example.lab13;

import android.graphics.Color;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.util.ArrayList;
import java.util.List;

public class GoogleMapActivity extends AppCompatActivity {

    // Mise à jour avec votre IP locale 192.168.100.9
    private static final String FETCH_URL = "http://192.168.100.9/map_project/getPosition.php";
    
    private MapView map;
    private RequestQueue requestQueue;
    private TextView tvMapStats;
    private final List<Marker> markers = new ArrayList<>();
    private Polyline pathLine;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Initialisation CRUCIALE d'OSMDroid
        Configuration.getInstance().load(this, getSharedPreferences("osm_prefs", MODE_PRIVATE));
        // Définir le User Agent pour éviter les blocages de serveur de tuiles
        Configuration.getInstance().setUserAgentValue(getPackageName());
        
        setContentView(R.layout.activity_google_map);

        initViews();
        setupMap();
        loadPositions();
    }

    private void initViews() {
        map = findViewById(R.id.map);
        tvMapStats = findViewById(R.id.tvMapStats);
        FloatingActionButton fabRefresh = findViewById(R.id.fabRefresh);
        
        requestQueue = Volley.newRequestQueue(this);
        fabRefresh.setOnClickListener(v -> loadPositions());
    }

    private void setupMap() {
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        map.getController().setZoom(15.0);
        
        pathLine = new Polyline();
        pathLine.getOutlinePaint().setColor(Color.parseColor("#6200EE"));
        pathLine.getOutlinePaint().setStrokeWidth(8.0f);
        map.getOverlays().add(pathLine);
    }

    private void loadPositions() {
        tvMapStats.setText("Récupération des points...");
        
        JsonObjectRequest request = new JsonObjectRequest(Request.Method.GET, FETCH_URL, null,
                response -> {
                    try {
                        if (response.getBoolean("success")) {
                            JSONArray positions = response.getJSONArray("positions");
                            updateMapElements(positions);
                            tvMapStats.setText(positions.length() + " points affichés");
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                        tvMapStats.setText("Erreur JSON");
                    }
                },
                error -> {
                    Toast.makeText(this, "Erreur Serveur (Vérifiez XAMPP)", Toast.LENGTH_SHORT).show();
                    tvMapStats.setText("Mode Déconnecté");
                });

        requestQueue.add(request);
    }

    private void updateMapElements(JSONArray positions) throws JSONException {
        // Nettoyer les marqueurs
        for (Marker marker : markers) {
            map.getOverlays().remove(marker);
        }
        markers.clear();
        
        List<GeoPoint> points = new ArrayList<>();

        for (int i = 0; i < positions.length(); i++) {
            JSONObject pos = positions.getJSONObject(i);
            double lat = pos.getDouble("latitude");
            double lon = pos.getDouble("longitude");
            GeoPoint gp = new GeoPoint(lat, lon);
            points.add(gp);

            Marker marker = new Marker(map);
            marker.setPosition(gp);
            marker.setTitle("Date: " + pos.getString("date"));
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            
            // On utilise l'icône par défaut si ic_location_marker n'est pas prêt
            // marker.setIcon(ContextCompat.getDrawable(this, R.drawable.ic_location_marker));
            
            map.getOverlays().add(marker);
            markers.add(marker);
            
            if (i == 0) {
                map.getController().animateTo(gp);
            }
        }

        pathLine.setPoints(points);
        map.invalidate(); 
    }

    @Override
    public void onResume() {
        super.onResume();
        map.onResume();
    }

    @Override
    public void onPause() {
        super.onPause();
        map.onPause();
    }
}