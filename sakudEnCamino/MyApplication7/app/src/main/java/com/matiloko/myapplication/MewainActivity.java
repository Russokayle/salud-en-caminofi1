package com.matiloko.myapplication;

import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

public class MewainActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private TextView textViewViajes;
    private String rutTens;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        textViewViajes = findViewById(R.id.textView);
        db = FirebaseFirestore.getInstance();

        rutTens = getIntent().getStringExtra("rutTens");

        if (rutTens == null) {
            Toast.makeText(this, "Error: no hay sesión activa", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        cargarViajes();
    }

    private void cargarViajes() {
        db.collection("viajes")
                .whereEqualTo("asignadoARut", rutTens)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) {
                        textViewViajes.setText("Error al cargar viajes");
                        return;
                    }

                    StringBuilder datos = new StringBuilder("Viajes asignados a: " + rutTens + "\n\n");

                    for (QueryDocumentSnapshot doc : snapshots) {
                        String destino = doc.getString("destino");
                        String estado = doc.getString("estado");
                        String pacienteId = doc.getString("pacienteId");

                        datos.append("Destino: ").append(destino).append("\n");
                        datos.append("Paciente: ").append(pacienteId).append("\n");
                        datos.append("Estado: ").append(estado).append("\n\n");
                    }



                    textViewViajes.setText(datos.toString());
                });
    }
}
