package it.stocazzando.app;
import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

final class Store {
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("sc2",Context.MODE_PRIVATE);}
    static JSONObject active(Context c){
        try{return new JSONObject(prefs(c).getString("active","{}"));}catch(Exception e){return new JSONObject();}
    }
    static List<JSONObject> sessions(Context c){
        List<JSONObject> list=new ArrayList<>();
        try{JSONArray a=new JSONArray(prefs(c).getString("sessions","[]"));for(int i=0;i<a.length();i++)list.add(a.getJSONObject(i));}catch(Exception ignored){}
        return list;
    }
    static void select(Context c,JSONObject s){
        JSONArray a=new JSONArray();a.put(s);
        for(JSONObject old:sessions(c))if(!old.optString("id").equals(s.optString("id")))a.put(old);
        prefs(c).edit().putString("active",s.toString()).putString("sessions",a.toString()).apply();
    }
    static void leave(Context c){prefs(c).edit().remove("active").apply();}
    static boolean hasSession(JSONObject s){return s.optString("token").matches("[a-f0-9]{64}");}
}
