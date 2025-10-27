package com.matiloko.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.matiloko.myapplication.adapter.MisViajesAdapter;
import com.matiloko.myapplication.pojo.Viaje;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class MisViajesActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private ListenerRegistration reg;
    private MisViajesAdapter adapter;
    private String rutTens;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_mis_viajes);

        rutTens = getIntent().getStringExtra("rutTens");
        db = FirebaseFirestore.getInstance();

        RecyclerView rv = findViewById(R.id.rvMisViajes);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new MisViajesAdapter(this::iniciarViaje);
        rv.setAdapter(adapter);

        escucharAsignados();
    }

    private void escucharAsignados() {
        Query q = db.collection("viajes")
                .whereEqualTo("asignadoARut", rutTens); // NO orderBy -> sin índices

        reg = q.addSnapshotListener((snap, e) -> {
            if (e != null) { Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show(); return; }
            List<Viaje> lista = new ArrayList<>();
            if (snap != null) {
                for (DocumentSnapshot d : snap) {
                    Viaje v = d.toObject(Viaje.class);
                    if (v == null) v = new Viaje();
                    v.setId(d.getId());
                    lista.add(v);
                }
            }
            Collections.sort(lista, Comparator.comparing(Viaje::getFechaAsignada, (a,b) -> {
                if (a == null && b == null) return 0;
                if (a == null) return 1;
                if (b == null) return -1;
                return a.compareTo(b);
            }));
            adapter.setData(lista);
        });
    }

    private void iniciarViaje(Viaje v) {
        DocumentReference viajeRef = db.collection("viajes").document(v.getId());
        DocumentReference activoRef = db.collection("tensActivos").document(rutTens);
        DocumentReference regRef   = db.collection("registroViajes").document(); // nuevo id

        db.runTransaction(trx -> {
            DocumentSnapshot activo = trx.get(activoRef);
            if (activo.exists()) {
                throw new FirebaseFirestoreException("Ya tienes un viaje en curso",
                        FirebaseFirestoreException.Code.ABORTED);
            }

            // Crear registro
            trx.set(regRef, new java.util.HashMap<String, Object>() {{
                put("registroId", regRef.getId());
                put("viajeId", v.getId());
                put("rutTens", rutTens);
                put("pacienteRut", v.getPacienteRut());
                put("inicio", FieldValue.serverTimestamp());
                put("fin", null);
                put("estado", "en_curso");
            }});

            // Actualizar viaje
            trx.update(viajeRef,
                    "estado", "en_curso",
                    "enCursoPorRut", rutTens,
                    "inicioEnCurso", FieldValue.serverTimestamp());

            // Marcar activo para bloquear otro inicio
            trx.set(activoRef, new java.util.HashMap<String, Object>() {{
                put("registroId", regRef.getId());
                put("viajeId", v.getId());
                put("desde", FieldValue.serverTimestamp());
            }});

            return regRef.getId();
        }).addOnSuccessListener(registroId -> {
            // Abrir pantalla "en curso"
            Intent i = new Intent(this, ViajeEnCursoActivity.class);
            i.putExtra("rutTens", rutTens);
            i.putExtra("registroId", (String) registroId);
            i.putExtra("viajeId", v.getId());
            startActivity(i);
        }).addOnFailureListener(e ->
                Toast.makeText(this, "No se pudo iniciar: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    @Override protected void onDestroy() {
        if (reg != null) reg.remove();
        super.onDestroy();
    }

}
