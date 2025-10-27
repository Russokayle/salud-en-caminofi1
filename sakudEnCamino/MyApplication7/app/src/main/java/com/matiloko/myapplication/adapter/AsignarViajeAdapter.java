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
import java.util.ArrayList;
import java.util.List;

public class AsignarViajeAdapter extends RecyclerView.Adapter<AsignarViajeAdapter.VH> {
    public interface Listener { void onAsignar(Viaje v); }
    private final List<Viaje> data = new ArrayList<>();
    private final Listener listener;

    public AsignarViajeAdapter(Listener l){ this.listener = l; }
    public void setData(List<Viaje> l){ data.clear(); data.addAll(l); notifyDataSetChanged(); }

    @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int vType) {
        View v = LayoutInflater.from(p.getContext()).inflate(R.layout.item_asignar_viaje, p, false);
        return new VH(v);
    }

    @Override public void onBindViewHolder(@NonNull VH h, int pos) {
        Viaje v = data.get(pos);
        h.titulo.setText(v.getOrigen() + " → " + v.getDestino());
        String estado = v.getEstado()==null? "pendiente" : v.getEstado();
        String asignado = v.getAsignadoARut()==null? "—" : v.getAsignadoARut();
        h.detalle.setText("Paciente: " + (v.getPacienteRut()==null?"-":v.getPacienteRut())
                + "  •  Estado: " + estado
                + "  •  Asignado: " + asignado);

        boolean libre = v.getAsignadoARut()==null || v.getAsignadoARut().isEmpty();
        h.btnAsignar.setEnabled(libre);
        h.btnAsignar.setAlpha(libre? 1f : 0.4f);
        h.btnAsignar.setOnClickListener(x -> listener.onAsignar(v));
    }

    @Override public int getItemCount(){ return data.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView titulo, detalle; Button btnAsignar;
        VH(@NonNull View v){ super(v);
            titulo = v.findViewById(R.id.txtTitulo);
            detalle= v.findViewById(R.id.txtDetalle);
            btnAsignar = v.findViewById(R.id.btnAsignar);
        }
    }
}
