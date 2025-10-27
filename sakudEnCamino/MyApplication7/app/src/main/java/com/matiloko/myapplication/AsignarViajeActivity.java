package com.matiloko.myapplication;

import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.firestore.*;
import com.matiloko.myapplication.adapter.AsignarViajeAdapter;
import com.matiloko.myapplication.pojo.Viaje;
import java.util.ArrayList;
import java.util.List;

public class AsignarViajeActivity extends AppCompatActivity {
    private FirebaseFirestore db;
    private ListenerRegistration reg;
    private AsignarViajeAdapter adapter;
    private String rutTens;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_asignar_viaje);
        rutTens = getIntent().getStringExtra("rutTens");

        db = FirebaseFirestore.getInstance();
        RecyclerView rv = findViewById(R.id.rvAsignar);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AsignarViajeAdapter(this::asignarViaje);
        rv.setAdapter(adapter);

        // TODOS los viajes
        reg = db.collection("viajes")
                .orderBy("creadoEn", Query.Direction.DESCENDING)
                .addSnapshotListener((snap, e) -> {
                    if (e != null) { Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show(); return; }
                    List<Viaje> lista = new ArrayList<>();
                    if (snap != null) for (DocumentSnapshot d : snap) {
                        Viaje v = d.toObject(Viaje.class); if (v==null) v=new Viaje();
                        v.setId(d.getId());
                        lista.add(v);
                    }
                    adapter.setData(lista);
                });
    }

    private void asignarViaje(Viaje v) {
        DocumentReference ref = db.collection("viajes").document(v.getId());
        db.runTransaction(trx -> {
                    DocumentSnapshot s = trx.get(ref);
                    String asignado = s.getString("asignadoARut");
                    if (asignado != null && !asignado.isEmpty())
                        throw new FirebaseFirestoreException("Ya asignado", FirebaseFirestoreException.Code.ABORTED);

                    trx.update(ref,
                            "asignadoARut", rutTens,
                            "estado", "asignado",
                            "asignadoEn", FieldValue.serverTimestamp()
                    );
                    return null;
                }).addOnSuccessListener(x -> Toast.makeText(this, "Asignado", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(this, "No se pudo: "+e.getMessage(), Toast.LENGTH_LONG).show());
    }

    @Override protected void onDestroy() { if (reg!=null) reg.remove(); super.onDestroy(); }
}
