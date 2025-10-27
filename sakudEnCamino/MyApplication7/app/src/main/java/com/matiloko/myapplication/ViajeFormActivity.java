package com.matiloko.myapplication;

import com.google.firebase.firestore.DocumentSnapshot;
import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.*;

public class ViajeFormActivity extends AppCompatActivity {

    private Spinner spnPacienteRut;
    private EditText edtOrigen, edtDestino, edtAsignadoARut, edtFecha;
    private Button btnGuardar;
    private FirebaseFirestore db;
    private String id;
    private Date fechaAsignada;
    private String rutTens;

    private List<String> listaPacientes = new ArrayList<>();
    private List<String> listaPacientesDisponibles = new ArrayList<>();
    private ArrayAdapter<String> adapterPacientes;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_viaje_form);

        // Inicializar vistas
        spnPacienteRut = findViewById(R.id.spnPacienteRut);
        edtOrigen = findViewById(R.id.edtOrigen);
        edtDestino = findViewById(R.id.edtDestino);
        edtAsignadoARut = findViewById(R.id.edtAsignadoARut);
        edtFecha = findViewById(R.id.edtFecha);
        btnGuardar = findViewById(R.id.btnGuardarViaje);

        db = FirebaseFirestore.getInstance();


        rutTens = getIntent().getStringExtra("rutTens");
        if (rutTens != null) edtAsignadoARut.setText(rutTens);

        id = getIntent().getStringExtra("id");


        cargarPacientes();

        edtFecha.setOnClickListener(v -> {
            final Calendar c = Calendar.getInstance();
            if (fechaAsignada != null) c.setTime(fechaAsignada);
            int y = c.get(Calendar.YEAR), m = c.get(Calendar.MONTH), d = c.get(Calendar.DAY_OF_MONTH);

            DatePickerDialog dlg = new DatePickerDialog(this, (view, yy, mm, dd) -> {
                Calendar sel = Calendar.getInstance();
                sel.set(yy, mm, dd, 0, 0, 0);
                sel.set(Calendar.MILLISECOND, 0);
                Date fechaSeleccionada = sel.getTime();

                String pacienteRut = spnPacienteRut.getSelectedItem() != null
                        ? spnPacienteRut.getSelectedItem().toString()
                        : null;
                if (pacienteRut == null) {
                    Toast.makeText(this, "Seleccione un paciente primero", Toast.LENGTH_SHORT).show();
                    return;
                }


                Calendar inicioSemana = (Calendar) sel.clone();
                inicioSemana.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
                inicioSemana.set(Calendar.HOUR_OF_DAY, 0);
                inicioSemana.set(Calendar.MINUTE, 0);
                inicioSemana.set(Calendar.SECOND, 0);
                inicioSemana.set(Calendar.MILLISECOND, 0);

                Calendar finSemana = (Calendar) inicioSemana.clone();
                finSemana.add(Calendar.DAY_OF_WEEK, 6);
                finSemana.set(Calendar.HOUR_OF_DAY, 23);
                finSemana.set(Calendar.MINUTE, 59);
                finSemana.set(Calendar.SECOND, 59);


                db.collection("viajes")
                        .whereEqualTo("pacienteRut", pacienteRut)
                        .get()
                        .addOnSuccessListener(snap -> {
                            boolean tieneEnSemana = false;
                            Date fechaExistente = null;
                            for (DocumentSnapshot doc : snap.getDocuments()) {
                                Date f = doc.getDate("fechaAsignada");
                                if (f == null) continue;
                                if (!f.before(inicioSemana.getTime()) && !f.after(finSemana.getTime())) {
                                    tieneEnSemana = true;
                                    fechaExistente = f;
                                    break;
                                }
                            }

                            if (!tieneEnSemana) {

                                fechaAsignada = fechaSeleccionada;
                                edtFecha.setText(new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(fechaSeleccionada));
                            } else {

                                String fechaTexto = fechaExistente != null
                                        ? new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(fechaExistente)
                                        : "(desconocida)";
                                Toast.makeText(this, "El paciente ya tiene un viaje esta semana (" + fechaTexto + ")", Toast.LENGTH_LONG).show();
                            }
                        })
                        .addOnFailureListener(e ->
                                Toast.makeText(this, "Error verificando viajes: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }, y, m, d);

            dlg.show();
        });

        btnGuardar.setOnClickListener(v -> guardar());
    }


    private void cargarPacientes() {
        db.collection("pacientes").get()
                .addOnSuccessListener(snap -> {
                    listaPacientes.clear();
                    for (var d : snap.getDocuments()) {
                        String rut = d.getString("rut");
                        if (rut != null) listaPacientes.add(rut);
                    }


                    adapterPacientes = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, listaPacientes);
                    adapterPacientes.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    spnPacienteRut.setAdapter(adapterPacientes);
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error cargando pacientes: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }


    private void validarFechaDisponible(String pacienteRut, Date fechaSeleccionada) {

        Calendar inicioSemana = Calendar.getInstance();
        inicioSemana.setTime(fechaSeleccionada);
        inicioSemana.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        inicioSemana.set(Calendar.HOUR_OF_DAY, 0);
        inicioSemana.set(Calendar.MINUTE, 0);
        inicioSemana.set(Calendar.SECOND, 0);
        inicioSemana.set(Calendar.MILLISECOND, 0);

        Calendar finSemana = (Calendar) inicioSemana.clone();
        finSemana.add(Calendar.DAY_OF_WEEK, 6);
        finSemana.set(Calendar.HOUR_OF_DAY, 23);
        finSemana.set(Calendar.MINUTE, 59);
        finSemana.set(Calendar.SECOND, 59);

        db.collection("viajes")
                .whereEqualTo("pacienteRut", pacienteRut)
                .get()
                .addOnSuccessListener(snap -> {
                    boolean tieneEnSemana = false;
                    Date fechaExistente = null;
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        Date f = doc.getDate("fechaAsignada");
                        if (f == null) continue;
                        if (!f.before(inicioSemana.getTime()) && !f.after(finSemana.getTime())) {
                            tieneEnSemana = true;
                            fechaExistente = f;
                            break;
                        }
                    }

                    if (!tieneEnSemana) {
                        fechaAsignada = fechaSeleccionada;
                        edtFecha.setText(new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(fechaSeleccionada));
                    } else {
                        String fechaTexto = fechaExistente != null
                                ? new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(fechaExistente)
                                : "(desconocida)";
                        Toast.makeText(this, " El paciente ya tiene un viaje esta semana (" + fechaTexto + ")", Toast.LENGTH_LONG).show();
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error verificando viajes: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }


    private void guardar() {
        String paciente = spnPacienteRut.getSelectedItem() != null
                ? spnPacienteRut.getSelectedItem().toString()
                : null;
        String origen = edtOrigen.getText().toString().trim();
        String destino = edtDestino.getText().toString().trim();

        if (paciente == null || origen.isEmpty() || destino.isEmpty() || fechaAsignada == null) {
            Toast.makeText(this, "Completa todos los campos", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> data = new HashMap<>();
        data.put("pacienteRut", paciente);
        data.put("origen", origen);
        data.put("destino", destino);
        data.put("estado", "pendiente");
        data.put("fechaAsignada", fechaAsignada);
        data.put("creadoPorRut", rutTens);
        data.put("asignadoARut", null);
        if (id == null) data.put("creadoEn", FieldValue.serverTimestamp());

        if (id == null) {
            db.collection("viajes").add(data)
                    .addOnSuccessListener(r -> {
                        Toast.makeText(this, "Viaje creado", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e -> Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show());
        } else {
            db.collection("viajes").document(id).update(data)
                    .addOnSuccessListener(r -> {
                        Toast.makeText(this, "Viaje actualizado", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e -> Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show());
        }

    }
}