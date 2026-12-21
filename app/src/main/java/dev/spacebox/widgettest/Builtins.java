package dev.spacebox.widgettest;

import org.json.*;

/** Convert the editable, nested demo data to the same plain fields used by imported cards. */
final class Builtins {
    static Card get(Rooms rooms,String id) throws JSONException {
        JSONObject config=rooms.data(id).getJSONObject("widget");
        if(id.equals("weather"))return new Card(config,rooms.data(id),Cycle.weather(config,rooms.data(id)),0);
        if(id.equals("toolbox")){
            Card card=new Card(config,rooms.data(id));
            card.links[0]="photo";card.links[1]="map";card.links[2]="radar";card.links[3]="library";
            return card;
        }
        JSONArray items=rooms.data("tasks").getJSONArray("items");
        int count=0;
        String[] labels={"","",""};
        int row=0;
        for(boolean checked:new boolean[]{false,true}) {
            for(int i=0;i<items.length();i++) {
                JSONObject item=items.getJSONObject(i);
                if(item.getBoolean("done")!=checked) continue;
                if(checked) count++;
                if(row<3) labels[row++]=(checked ? "✓  " : "○  ")+item.getString("title");
            }
        }
        if(row==0) labels[0]=Lang.t("點這裡新增待辦");
        JSONObject data=new JSONObject();
        data.put("total",items.length()).put("done",count);
        data.put("a",labels[0]).put("b",labels[1]).put("c",labels[2]);
        return new Card(config,data);
    }
}
