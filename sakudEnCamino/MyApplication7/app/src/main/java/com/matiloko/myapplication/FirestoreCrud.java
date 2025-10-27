package com.matiloko.myapplication;


import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.*;

import java.util.Map;

public abstract class FirestoreCrud<T> {

    protected final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final String collection;
    private final Class<T> clazz;

    protected FirestoreCrud(String collection, Class<T> clazz) {
        this.collection = collection;
        this.clazz = clazz;
    }

    protected CollectionReference col() {
        return db.collection(collection);
    }

    // CREATE
    public Task<DocumentReference> create(T data) {
        return col().add(data);
    }

    public Task<DocumentSnapshot> get(String id) {
        return col().document(id).get();
    }

    // UPDATE
    public Task<Void> update(String id, Map<String, Object> campos) {
        return col().document(id).update(campos);
    }

    //delete
    public Task<Void> delete(String id) {
        return col().document(id).delete();
    }

    //cualquier Query
    public ListenerRegistration listen(Query query, EventListener<QuerySnapshot> listener) {
        return query.addSnapshotListener(listener);
    }

    public Class<T> getClazz() { return clazz; }
}
