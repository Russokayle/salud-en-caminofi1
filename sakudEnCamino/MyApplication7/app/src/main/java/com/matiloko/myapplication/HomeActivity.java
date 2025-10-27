package com.matiloko.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;


import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

public class HomeActivity extends AppCompatActivity {

    private String rutTens;
    private FirebaseFirestore db;
    private ListenerRegistration regActivo;
    private boolean redirigiendo = false;

    private Button btnGestionar, btnTomar, btnMisViajes, btnContinuar;


    private ConnectivityManager cm;
    private ConnectivityManager.NetworkCallback netCb;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_home);

        rutTens = getIntent().getStringExtra("rutTens");
        db = FirebaseFirestore.getInstance();

        btnGestionar  = findViewById(R.id.btnGestionar);
        btnTomar      = findViewById(R.id.btnTomar);
        btnMisViajes  = findViewById(R.id.btnMisViajes);
        btnContinuar  = findViewById(R.id.btnIrEnCurso);

        btnGestionar.setOnClickListener(v -> {
            Intent i = new Intent(this, mMainActivity.class);
            i.putExtra("rutTens", rutTens);
            startActivity(i);
        });

        btnTomar.setOnClickListener(v -> {
            Intent i = new Intent(this, TomarViajeActivity.class);
            i.putExtra("rutTens", rutTens);
            startActivity(i);
        });

        btnMisViajes.setOnClickListener(v -> {
            Intent i = new Intent(this, MisViajesActivity.class);
            i.putExtra("rutTens", rutTens);
            startActivity(i);
        });

        btnContinuar.setOnClickListener(v -> navegarAViajeEnCurso(ultimoRegistroId, ultimoViajeId));

        cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
    }

    private String ultimoRegistroId = null;
    private String ultimoViajeId = null;

    @Override protected void onStart() {
        super.onStart();
        //hay net?
        if (!isOnline()) {
            Toast.makeText(this, "Sin conexión a Internet. Cerrando la app…", Toast.LENGTH_SHORT).show();
            finishAffinity();
            return;
        }

        registerNetCallback();

        escucharViajeActivo();
    }

    @Override protected void onStop() {
        if (regActivo != null) regActivo.remove();
        regActivo = null;
        redirigiendo = false;

        unregisterNetCallback();

        super.onStop();
    }

    private void escucharViajeActivo() {
        if (rutTens == null) return;

        DocumentReference ref = db.collection("tensActivos").document(rutTens);
        regActivo = ref.addSnapshotListener((snap, e) -> {
            if (e != null || snap == null) return;

            if (snap.exists()) {
                // hay viaje en curso
                ultimoRegistroId = snap.getString("registroId");
                ultimoViajeId    = snap.getString("viajeId");
                btnContinuar.setVisibility(View.VISIBLE);

                if (!redirigiendo) {
                    redirigiendo = true;
                    navegarAViajeEnCurso(ultimoRegistroId, ultimoViajeId);
                    // Si no quieres que Home quede detrás:
                    // finish();
                }
            } else {

                ultimoRegistroId = null;
                ultimoViajeId = null;
                btnContinuar.setVisibility(View.GONE);
                redirigiendo = false;
            }
        });
    }

    private void navegarAViajeEnCurso(String registroId, String viajeId) {
        if (registroId == null || viajeId == null) return;
        Intent i = new Intent(this, ViajeEnCursoActivity.class);
        i.putExtra("rutTens", rutTens);
        i.putExtra("registroId", registroId);
        i.putExtra("viajeId", viajeId);
        startActivity(i);
    }


    private boolean isOnline() {
        if (cm == null) return false;
        Network n = cm.getActiveNetwork();
        if (n == null) return false;
        NetworkCapabilities nc = cm.getNetworkCapabilities(n);
        return nc != null
                && nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }

    private void registerNetCallback() {
        if (cm == null || netCb != null) return;

        NetworkRequest req = new NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build();

        netCb = new ConnectivityManager.NetworkCallback() {
            @Override public void onLost(Network network) {
                runOnUiThread(() -> {
                    Toast.makeText(HomeActivity.this, "Conexión perdida. Cerrando la app…", Toast.LENGTH_SHORT).show();
                    finishAffinity();
                });
            }
        };
        cm.registerNetworkCallback(req, netCb);
    }

    private void unregisterNetCallback() {
        if (cm != null && netCb != null) {
            cm.unregisterNetworkCallback(netCb);
            netCb = null;
        }
    }
}
