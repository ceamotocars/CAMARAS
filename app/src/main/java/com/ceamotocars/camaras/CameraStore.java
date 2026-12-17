package com.ceamotocars.camaras;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Guarda la lista de camaras en el telefono (SharedPreferences, en JSON).
 * Asi el usuario agrega/edita/borra camaras sin tocar codigo.
 */
public class CameraStore {

    private static final String PREFS = "cea_cameras";
    private static final String KEY = "list";

    private final SharedPreferences prefs;

    public CameraStore(Context ctx) {
        prefs = ctx.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public List<Camera> load() {
        List<Camera> list = new ArrayList<>();
        String raw = prefs.getString(KEY, null);

        if (raw == null) {
            // Primera vez: dejamos precargada la camara que ya encontramos.
            list.add(new Camera("Entrada", "rtsp://192.168.101.2:554/live/ch00_0"));
            save(list);
            return list;
        }

        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                list.add(new Camera(o.optString("name"), o.optString("url")));
            }
        } catch (Exception e) {
            // Si algo se corrompe, arrancamos vacio.
        }
        return list;
    }

    public void save(List<Camera> list) {
        JSONArray arr = new JSONArray();
        try {
            for (Camera c : list) {
                JSONObject o = new JSONObject();
                o.put("name", c.name);
                o.put("url", c.url);
                arr.put(o);
            }
        } catch (Exception e) {
            // ignore
        }
        prefs.edit().putString(KEY, arr.toString()).apply();
    }
}
