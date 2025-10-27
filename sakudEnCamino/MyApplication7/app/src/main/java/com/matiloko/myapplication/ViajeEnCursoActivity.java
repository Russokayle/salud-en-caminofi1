package com.matiloko.myapplication;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.SetOptions;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;


public class ViajeEnCursoActivity extends AppCompatActivity {

    private static final int EXP_MINUTES = 1;

    private FirebaseFirestore db;

    private String rutTens;
    private String registroId;
    private String viajeId;

    private TextView txtInfo;
    private Button btnTerminar;


    private Date venceEn;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable expireRunnable;
    private ListenerRegistration regListener;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_viaje_en_curso);

        db = FirebaseFirestore.getInstance();

        txtInfo = findViewById(R.id.txtInfo);
        btnTerminar = findViewById(R.id.btnTerminar);

        rutTens    = getIntent().getStringExtra("rutTens");
        registroId = getIntent().getStringExtra("registroId");
        viajeId    = getIntent().getStringExtra("viajeId");

        if (rutTens == null) {
            Toast.makeText(this, "Falta rut del TENS", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        if (registroId == null || viajeId == null) {
            // Recuperar ids desde tensActivos/{rutTens} si no llegaron por Intent
            db.collection("tensActivos").document(rutTens).get()
                    .addOnSuccessListener(d -> {
                        if (!d.exists()) {
                            Toast.makeText(this, "No hay viaje en curso", Toast.LENGTH_SHORT).show();
                            finish();
                            return;
                        }
                        registroId = d.getString("registroId");
                        viajeId    = d.getString("viajeId");
                        pintarInfo();
                        adjuntarEscuchaRegistro(); // => setea venceEn si falta, verifica vencimiento y programa timer
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        finish();
                    });
        } else {
            pintarInfo();
            adjuntarEscuchaRegistro();
        }

        btnTerminar.setOnClickListener(v -> terminarManual());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cancelarTimer();
        if (regListener != null) regListener.remove();
    }

    private void pintarInfo() {
        txtInfo.setText(
                "Viaje en curso\n" +
                        "TENS: " + (rutTens == null ? "-" : rutTens) + "\n" +
                        "Viaje: " + (viajeId == null ? "-" : viajeId) + "\n" +
                        "Registro: " + (registroId == null ? "-" : registroId)
        );
    }


    private void adjuntarEscuchaRegistro() {
        final DocumentReference regRef   = db.collection("registroViajes").document(registroId);
        final DocumentReference viajeRef = db.collection("viajes").document(viajeId);

        regListener = regRef.addSnapshotListener((snap, e) -> {
            if (e != null || snap == null || !snap.exists()) return;

            String estado = snap.getString("estado");
            Date inicio   = snap.getDate("inicio");
            venceEn       = snap.getDate("venceEn");

            // Si falta venceEn, lo creamos aquí mismo (ahora + EXP_MINUTES)
            if (venceEn == null) {
                venceEn = new Date(System.currentTimeMillis() + EXP_MINUTES * 60_000L);

                Map<String,Object> up = new HashMap<>();
                up.put("venceEn", venceEn);
                regRef.set(up, SetOptions.merge());

                Map<String,Object> upViaje = new HashMap<>();
                upViaje.put("venceEn", venceEn);
                viajeRef.set(upViaje, SetOptions.merge());
            }

            // Si ya no está en_curso, deshabilito terminar y cancelo timer
            boolean enCurso = "en_curso".equals(estado);
            btnTerminar.setEnabled(enCurso);
            if (!enCurso) {
                cancelarTimer();
                return;
            }

            // ¿Ya venció?
            if (new Date().after(venceEn)) {
                expirarAhora(regRef, viajeRef);
            } else {
                // Programa timer local para expirar cuando toque
                programarTimer(regRef, viajeRef);
            }
        });
    }

    private void programarTimer(DocumentReference regRef, DocumentReference viajeRef) {
        cancelarTimer();
        long ms = venceEn.getTime() - System.currentTimeMillis();
        if (ms <= 0) {
            expirarAhora(regRef, viajeRef);
            return;
        }
        expireRunnable = () -> expirarAhora(regRef, viajeRef);
        handler.postDelayed(expireRunnable, ms);
    }

    private void cancelarTimer() {
        if (expireRunnable != null) {
            handler.removeCallbacks(expireRunnable);
            expireRunnable = null;
        }
    }


    private void expirarAhora(DocumentReference regRef, DocumentReference viajeRef) {
        final DocumentReference activoRef = db.collection("tensActivos").document(rutTens);
        cancelarTimer();

        db.runTransaction(trx -> {
            // LECTURAS primero (regla de transacciones Firestore)
            DocumentSnapshot rSnap = trx.get(regRef);
            DocumentSnapshot vSnap = trx.get(viajeRef);

            if (!rSnap.exists()) return null;

            String estado = rSnap.getString("estado");
            if (!"en_curso".equals(estado)) return null; // ya lo cambiaron

            // REGISTRO -> no_realizada + fin
            Map<String,Object> regUpd = new HashMap<>();
            regUpd.put("estado", "no_realizada");
            regUpd.put("fin", FieldValue.serverTimestamp());
            trx.set(regRef, regUpd, SetOptions.merge());

            // VIAJE -> no_realizada + fin + limpiar enCursoPorRut (si existe)
            if (vSnap.exists()) {
                trx.set(viajeRef, new HashMap<String,Object>() {{
                    put("estado", "no_realizada");
                    put("fin", FieldValue.serverTimestamp());
                    put("enCursoPorRut", null);
                }}, SetOptions.merge());
            }

            // LIBERAR bloqueo del TENS
            trx.delete(activoRef);

            return null;
        }).addOnSuccessListener(x ->
                Toast.makeText(this, "Viaje vencido por tiempo", Toast.LENGTH_SHORT).show()
        ).addOnFailureListener(e ->
                Toast.makeText(this, "Error al expirar: " + e.getMessage(), Toast.LENGTH_LONG).show()
        );
    }

    private void terminarManual() {
        btnTerminar.setEnabled(false);

        if (registroId == null || viajeId == null) {
            Toast.makeText(this, "Faltan datos del viaje en curso", Toast.LENGTH_SHORT).show();
            btnTerminar.setEnabled(true);
            return;
        }

        DocumentReference regRef    = db.collection("registroViajes").document(registroId);
        DocumentReference viajeRef  = db.collection("viajes").document(viajeId);
        DocumentReference activoRef = db.collection("tensActivos").document(rutTens);

        db.runTransaction(trx -> {
            // LECTURAS primero
            DocumentSnapshot vSnap = trx.get(viajeRef);
            DocumentSnapshot rSnap = trx.get(regRef);

            // VIAJE -> finalizado si existe
            if (vSnap.exists()) {
                trx.update(viajeRef,
                        "estado", "finalizado",
                        "fin", FieldValue.serverTimestamp(),
                        "enCursoPorRut", null
                );
            }

            // REGISTRO -> finalizado
            Map<String, Object> regUpd = new HashMap<>();
            regUpd.put("fin", FieldValue.serverTimestamp());
            regUpd.put("estado", "finalizado");

            if (rSnap.exists()) trx.update(regRef, regUpd);
            else trx.set(regRef, regUpd, SetOptions.merge());

            // LIBERAR bloqueo
            trx.delete(activoRef);

            return null;
        }).addOnSuccessListener(x -> {
            Toast.makeText(this, "Viaje finalizado", Toast.LENGTH_SHORT).show();
            finish();
        }).addOnFailureListener(e -> {
            btnTerminar.setEnabled(true);
            Toast.makeText(this, "No se pudo terminar: " + e.getMessage(), Toast.LENGTH_LONG).show();
        });
    }
}
