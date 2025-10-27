package com.matiloko.myapplication;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.EditText;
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
import com.matiloko.myapplication.adapter.TomarViajeAdapter;
import com.matiloko.myapplication.pojo.Viaje;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

public class TomarViajeActivity extends AppCompatActivity {
    private FirebaseFirestore db;
    private ListenerRegistration reg;
    private TomarViajeAdapter adapter;
    private String rutTens;

    private EditText edtDia;
    private Date startDay, endDay;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_tomar_viaje);

        rutTens = getIntent().getStringExtra("rutTens");
        db = FirebaseFirestore.getInstance();

        edtDia = findViewById(R.id.edtDia);
        RecyclerView rv = findViewById(R.id.rvTomar);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TomarViajeAdapter(this::asignarViaje);
        rv.setAdapter(adapter);

        setDay(Calendar.getInstance());
        edtDia.setOnClickListener(v -> showDatePicker());

        escucharDisponibles();
    }

    private void setDay(Calendar c){
        c.set(Calendar.HOUR_OF_DAY,0);
        c.set(Calendar.MINUTE,0);
        c.set(Calendar.SECOND,0);
        c.set(Calendar.MILLISECOND,0);
        startDay = c.getTime();
        c.add(Calendar.DAY_OF_MONTH, 1);
        endDay = c.getTime();
        edtDia.setText(android.text.format.DateFormat.getDateFormat(this).format(startDay));
    }

    private void showDatePicker(){
        Calendar c = Calendar.getInstance();
        new DatePickerDialog(this, (view,y,m,d) -> {
            Calendar sel = Calendar.getInstance();
            sel.set(y,m,d,0,0,0); sel.set(Calendar.MILLISECOND,0);
            setDay(sel);
            if (reg != null) reg.remove();
            escucharDisponibles();
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void escucharDisponibles() {

        Query q = db.collection("viajes")
                .whereEqualTo("asignadoARut", null);

        reg = q.addSnapshotListener((snap, e) -> {
            if (e != null) {
                Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show();
                return;
            }
            List<Viaje> lista = new ArrayList<>();
            if (snap != null) {
                for (DocumentSnapshot d : snap) {
                    // Filtrar en memoria
                    String estado = d.getString("estado");
                    if (estado != null && !"pendiente".equals(estado)) continue;

                    Date f = d.getDate("fechaAsignada");
                    // Si quieres TODOS los no asignados sin filtrar por día, comenta el if siguiente
                    if (f != null && (f.before(startDay) || !f.before(endDay))) continue;

                    Viaje v = d.toObject(Viaje.class);
                    if (v == null) v = new Viaje();
                    v.setId(d.getId());
                    lista.add(v);
                }
            }

            Collections.sort(lista, new Comparator<Viaje>() {
                @Override public int compare(Viaje a, Viaje b) {
                    Date fa = a.getFechaAsignada();
                    Date fb = b.getFechaAsignada();
                    if (fa == null && fb == null) return 0;
                    if (fa == null) return 1;
                    if (fb == null) return -1;
                    return fa.compareTo(fb);
                }
            });

            adapter.setData(lista);
        });
    }

    private void asignarViaje(Viaje v) {
        DocumentReference ref = db.collection("viajes").document(v.getId());
        db.runTransaction(trx -> {
            DocumentSnapshot s = trx.get(ref);
            String asignado = s.getString("asignadoARut");
            String estado   = s.getString("estado");
            if (asignado != null)
                throw new FirebaseFirestoreException("Ya asignado", FirebaseFirestoreException.Code.ABORTED);
            if (!"pendiente".equals(estado))
                throw new FirebaseFirestoreException("No está pendiente", FirebaseFirestoreException.Code.ABORTED);

            trx.update(ref,
                    "asignadoARut", rutTens,
                    "estado", "asignado",
                    "asignadoEn", FieldValue.serverTimestamp(),

                    "tomarSemanaKey", null
            );
            return null;
        }).addOnSuccessListener(x ->
                Toast.makeText(this, "Asignado", Toast.LENGTH_SHORT).show()
        ).addOnFailureListener(e ->
                Toast.makeText(this, "No se pudo: " + e.getMessage(), Toast.LENGTH_LONG).show()
        );
    }

    @Override protected void onDestroy() {
        if (reg != null) reg.remove();
        super.onDestroy();
    }
}
