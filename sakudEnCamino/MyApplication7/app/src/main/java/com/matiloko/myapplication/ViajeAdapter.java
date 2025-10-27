package com.matiloko.myapplication;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.matiloko.myapplication.pojo.Viaje;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.List;

public class ViajeAdapter extends RecyclerView.Adapter<ViajeAdapter.VH> {

    public interface Listener {
        void onEditar(Viaje v);
        void onEliminar(Viaje v);
    }

    private final List<Viaje> data = new ArrayList<>();
    private final Listener listener;

    public ViajeAdapter(Listener l) { this.listener = l; }

    public void setData(List<Viaje> nuevos) {
        data.clear(); data.addAll(nuevos); notifyDataSetChanged();
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup p, int vt) {
        View v = LayoutInflater.from(p.getContext()).inflate(R.layout.item_viaje, p, false);
        return new VH(v);
    }

    @Override public void onBindViewHolder(@NonNull VH h, int pos) {
        Viaje v = data.get(pos);
        DateFormat df = android.text.format.DateFormat.getDateFormat(h.itemView.getContext());

        h.titulo.setText(v.getOrigen() + " → " + v.getDestino());
        String fecha = v.getFechaAsignada() != null ? df.format(v.getFechaAsignada()) : "sin fecha";
        h.detalle.setText("Paciente: " + nullToDash(v.getPacienteRut())
                + "  •  Estado: " + nullToDash(v.getEstado())
                + "  •  Día: " + fecha);

        h.btnEditar.setOnClickListener(view -> listener.onEditar(v));
        h.btnEliminar.setOnClickListener(view -> listener.onEliminar(v));
    }

    @Override public int getItemCount() { return data.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView titulo, detalle; Button btnEditar, btnEliminar;
        VH(@NonNull View v) {
            super(v);
            titulo = v.findViewById(R.id.txtTitulo);
            detalle = v.findViewById(R.id.txtDetalle);
            btnEditar = v.findViewById(R.id.btnEditar);
            btnEliminar = v.findViewById(R.id.btnEliminar);
        }
    }

    private static String nullToDash(String s) { return s == null ? "-" : s; }
}
