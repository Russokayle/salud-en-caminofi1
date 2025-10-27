package com.matiloko.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.matiloko.myapplication.pojo.Viaje;

import java.util.ArrayList;
import java.util.List;

public class mMainActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private ListenerRegistration reg;
    private ViajeAdapter adapter;
    private String rutTens;

    @Override
    protected void onCreate(@Nullable Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_viajes_list);
//qw
        RecyclerView rv = findViewById(R.id.rvViajes);
        Button btnAgregar = findViewById(R.id.btnAgregar);

        rutTens = getIntent().getStringExtra("rutTens");
        if (rutTens == null) rutTens = "20454875-7"; // para pruebas

        db = FirebaseFirestore.getInstance();

        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ViajeAdapter(new ViajeAdapter.Listener() {
            @Override public void onEditar(Viaje v) {
                Intent i = new Intent(mMainActivity.this, ViajeFormActivity.class);
                i.putExtra("id", v.getId());
                startActivity(i);
            }
            @Override public void onEliminar(Viaje v) {
                db.collection("viajes").document(v.getId())
                        .delete()
                        .addOnSuccessListener(x -> Toast.makeText(mMainActivity.this,
                                "Eliminado", Toast.LENGTH_SHORT).show())
                        .addOnFailureListener(e -> Toast.makeText(mMainActivity.this,
                                "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        });
        rv.setAdapter(adapter);

        btnAgregar.setOnClickListener(v -> {
            Intent i = new Intent(this, ViajeFormActivity.class);
            i.putExtra("rutTens", rutTens); // prellenar asignadoARut/creadoPorRut
            startActivity(i);
        });

        escucharViajes();
    }

    private void escucharViajes() {
        // Cambia a db.collection("viajes") si quieres ver TODOS
        Query q = db.collection("viajes");

        reg = q.addSnapshotListener((snap, e) -> {
            if (e != null) {
                Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                return;
            }
            List<Viaje> lista = new ArrayList<>();
            if (snap != null) {
                for (DocumentSnapshot d : snap.getDocuments()) {
                    Viaje v = d.toObject(Viaje.class);
                    if (v == null) v = new Viaje();
                    v.setId(d.getId());
                    lista.add(v);
                }
            }
            adapter.setData(lista);
        });
    }

    @Override
    protected void onDestroy() {
        if (reg != null) reg.remove();
        super.onDestroy();
    }
}
