package com.example.lab13;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private static final int PERMISSION_REQUEST_CODE = 1001;
    // Utilisation de votre IP locale pour support téléphone physique + émulateur
    private static final String SERVER_URL = "http://192.168.100.9/map_project/createPosition.php";

    private RequestQueue requestQueue;
    private LocationManager locationManager;
    private TextView tvLat, tvLon, tvLastSync;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        setupServices();
        checkPermissionsAndStart();
    }

    private void initViews() {
        tvLat = findViewById(R.id.tvLat);
        tvLon = findViewById(R.id.tvLon);
        tvLastSync = findViewById(R.id.tvLastSync);
        MaterialButton btnMap = findViewById(R.id.btnMap);

        btnMap.setOnClickListener(v -> {
            startActivity(new Intent(this, GoogleMapActivity.class));
        });
    }

    private void setupServices() {
        requestQueue = Volley.newRequestQueue(this);
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
    }

    private void checkPermissionsAndStart() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION, 
                    Manifest.permission.ACCESS_COARSE_LOCATION
            }, PERMISSION_REQUEST_CODE);
        } else {
            startTracking();
        }
    }

    private void startTracking() {
        try {
            // Choix du fournisseur le plus disponible
            String provider = LocationManager.GPS_PROVIDER;
            if (!locationManager.isProviderEnabled(provider)) {
                provider = LocationManager.NETWORK_PROVIDER;
            }

            locationManager.requestLocationUpdates(provider, 30000, 10, new LocationListener() {
                @Override
                public void onLocationChanged(@NonNull Location location) {
                    updateUI(location);
                    syncWithServer(location);
                }
                @Override public void onProviderDisabled(@NonNull String provider) {}
                @Override public void onProviderEnabled(@NonNull String provider) {}
            });
        } catch (SecurityException | IllegalArgumentException e) {
            Toast.makeText(this, "Erreur tracking: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void updateUI(Location location) {
        if (tvLat != null) tvLat.setText(String.format(Locale.getDefault(), "Latitude: %.6f", location.getLatitude()));
        if (tvLon != null) tvLon.setText(String.format(Locale.getDefault(), "Longitude: %.6f", location.getLongitude()));
        if (tvLastSync != null) {
            String time = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date());
            tvLastSync.setText("Dernière synchro: " + time);
        }
    }

    private void syncWithServer(Location location) {
        StringRequest request = new StringRequest(Request.Method.POST, SERVER_URL,
                response -> {}, 
                error -> {}) { // Erreur silencieuse pour ne pas perturber l'UI
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("latitude", String.valueOf(location.getLatitude()));
                params.put("longitude", String.valueOf(location.getLongitude()));
                params.put("date", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date()));
                params.put("imei", Settings.Secure.getString(getContentResolver(), Settings.Secure.ANDROID_ID));
                return params;
            }
        };
        requestQueue.add(request);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startTracking();
        }
    }
}