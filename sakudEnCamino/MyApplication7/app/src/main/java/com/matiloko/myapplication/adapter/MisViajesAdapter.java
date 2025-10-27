package com.matiloko.myapplication.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.matiloko.myapplication.R;
import com.matiloko.myapplication.pojo.Viaje;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.List;

public class MisViajesAdapter extends RecyclerView.Adapter<MisViajesAdapter.VH> {

    public interface Listener { void onIniciar(Viaje v); }
    private final List<Viaje> data = new ArrayList<>();
    private final Listener listener;
    private final DateFormat df = DateFormat.getDateInstance(DateFormat.MEDIUM);

    public MisViajesAdapter(Listener l){ this.listener = l; }
    public void setData(List<Viaje> l){ data.clear(); data.addAll(l); notifyDataSetChanged(); }

    @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int vt) {
        View v = LayoutInflater.from(p.getContext()).inflate(R.layout.item_mis_viaje, p, false);
        return new VH(v);
    }

    @Override public void onBindViewHolder(@NonNull VH h, int pos) {
        Viaje v = data.get(pos);
        h.titulo.setText((v.getOrigen()==null?"-":v.getOrigen())+" → "+(v.getDestino()==null?"-":v.getDestino()));
        String f = v.getFechaAsignada()==null? "-" : df.format(v.getFechaAsignada());
        String estado = v.getEstado()==null ? "-" : v.getEstado();
        h.detalle.setText("Fecha: " + f + " • Paciente: " + (v.getPacienteRut()==null?"-":v.getPacienteRut())
                + " • Estado: " + estado);

        boolean finalizado = "finalizado".equals(estado);
        boolean enCurso    = "en_curso".equals(estado);

        if (finalizado) {
            h.btnIniciar.setVisibility(View.GONE);
        } else {
            h.btnIniciar.setVisibility(View.VISIBLE);
            h.btnIniciar.setEnabled(!enCurso);
            h.btnIniciar.setAlpha(enCurso ? 0.4f : 1f);
            h.btnIniciar.setText(enCurso ? "En curso" : "Iniciar");
            h.btnIniciar.setOnClickListener(x -> listener.onIniciar(v));
        }
    }

    @Override public int getItemCount() { return data.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView titulo, detalle; Button btnIniciar;
        VH(@NonNull View v){ super(v);
            titulo = v.findViewById(R.id.txtTitulo);
            detalle= v.findViewById(R.id.txtDetalle);
            btnIniciar = v.findViewById(R.id.btnIniciar);
        }
    }
}
