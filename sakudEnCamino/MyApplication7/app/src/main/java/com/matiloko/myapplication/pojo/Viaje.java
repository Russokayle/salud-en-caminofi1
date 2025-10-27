package com.matiloko.myapplication.pojo;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class Viaje {
    private String id, pacienteRut, origen, destino, creadoPorRut, asignadoARut, estado;
    private Date creadoEn, fechaAsignada;

    public Viaje() {}

    // getters/setters...
    public void setId(String id) { this.id = id; }
    public String getId() { return id; }
    public String getPacienteRut() { return pacienteRut; }
    public String getOrigen() { return origen; }
    public String getDestino() { return destino; }
    public String getAsignadoARut() { return asignadoARut; }
    public String getEstado() { return estado; }
    public Date getFechaAsignada() { return fechaAsignada; }
}
