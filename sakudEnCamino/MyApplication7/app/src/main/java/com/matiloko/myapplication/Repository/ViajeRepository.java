package com.matiloko.myapplication.Repository;


import com.google.firebase.firestore.*;
import com.matiloko.myapplication.pojo.Viaje;
import com.matiloko.myapplication.FirestoreCrud;

public class ViajeRepository extends FirestoreCrud<Viaje> {

    public ViajeRepository() {
        super("viajes", Viaje.class); // colección "viajes"
    }

    // Query base
    public Query all() {
        return db.collection("viajes");
    }

    // Viajes asignados a un TENS (por RUT)
    public Query byAsignadoARut(String rutTens) {
        return all().whereEqualTo("asignadoARut", rutTens);
    }

    // Viajes de un paciente
    public Query byPaciente(String pacienteRut) {
        return all().whereEqualTo("pacienteRut", pacienteRut);
    }

    // Viajes pendientes (sin asignar)
    public Query pendientes() {
        return all().whereEqualTo("estado", "pendiente");
    }
}
