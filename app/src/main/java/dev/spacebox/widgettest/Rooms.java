package dev.spacebox.widgettest;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;

/** Both the WebView and RemoteViews read this local state. Only built-in rooms use this writable store. */
final class Rooms {
    static final String[] IDS = {"weather","tasks","toolbox"};
    final JSONObject state = new JSONObject();
    private final SharedPreferences prefs;

    static boolean known(String id) {
        for (String key : IDS) if (key.equals(id)) return true;
        return false;
    }

    static String read(Context context, String path) {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                context.getAssets().open(path), StandardCharsets.UTF_8))) {
            StringBuilder s = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) s.append(line).append('\n');
            return s.toString();
        } catch (java.io.IOException e) {
            throw new IllegalStateException(path, e);
        }
    }

    Rooms(Context context) {
        prefs = context.getSharedPreferences("rooms-v2", Context.MODE_PRIVATE);
        try {
            for (String key : IDS) {
                String saved = prefs.getString(key,null);
                JSONObject data = new JSONObject(saved == null ? read(context,key+"/data.json") : saved);
                if(key.equals("weather")){
                    data=Live.data(context,key,data);
                    data.put("city",Archipel.city(context));
                    for(String field:new String[]{"sky","summary","day1","day2","day3","day4"})
                        data.put(field,Lang.t(data.optString(field)));
                    JSONArray days=data.optJSONArray("days");
                    if(days!=null)for(int i=0;i<days.length();i++){
                        JSONObject day=days.getJSONObject(i);
                        day.put("sky",Lang.t(day.optString("sky")));
                    }
                }else if(key.equals("tasks")&&saved==null){
                    JSONArray tasks=data.getJSONArray("items");
                    for(int i=0;i<tasks.length();i++){
                        JSONObject task=tasks.getJSONObject(i);
                        task.put("title",Lang.t(task.getString("title")));
                    }
                }
                JSONObject widget = new JSONObject(read(context,key+"/widget.json"));
                if(key.equals("weather"))widget.put("title",Archipel.city(context)+" · "+Lang.t("天氣"));
                for(String field:new String[]{"subtitle","footer","badge"})
                    if(widget.has(field))widget.put(field,Lang.t(widget.getString(field)));
                if(key.equals("tasks"))widget.put("title",Lang.t(widget.getString("title")));
                state.put(key, data.put("widget",widget));
            }
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    JSONObject data(String key) { return state.optJSONObject(key); }

    boolean change(String room, String action, String arg) {
        JSONObject d = data(room);
        try {
            if (room.equals("tasks")) {
                JSONArray items = d.getJSONArray("items");
                if (action.equals("add")) {
                    String label = arg.trim();
                    if (label.isEmpty() || label.length()>40 || items.length()>=50) return false;
                    items.put(new JSONObject().put("title",label).put("done",false));
                } else {
                    int i = Integer.parseInt(arg);
                    JSONObject task = items.getJSONObject(i);
                    if (action.equals("toggle")) task.put("done",!task.getBoolean("done"));
                    else if (action.equals("delete")) items.remove(i);
                    else return false;
                }
            } else return false;
            JSONObject stored = new JSONObject(d.toString());
            stored.remove("widget");
            prefs.edit().putString(room,stored.toString()).apply();
            return true;
        } catch (NumberFormatException | JSONException e) {
            return false;
        }
    }
}
