package com.photonotes;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.UUID;

final class ReportStore {
 static final class Photo {
  String file, caption, source; float left, top, right, bottom;
  Photo(String f, String c, float l, float t, float r, float b) { file=f;source=f;caption=c;left=l;top=t;right=r;bottom=b; }
  JSONObject json() throws JSONException { JSONObject o=new JSONObject();o.put("file",file);o.put("source",source);o.put("caption",caption);o.put("left",left);o.put("top",top);o.put("right",right);o.put("bottom",bottom);return o; }
 }
 static final class Report {
  String id, title; ArrayList<Photo> photos=new ArrayList<>();
  Report(String i,String t){id=i;title=t;}
  JSONObject json() throws JSONException {JSONObject o=new JSONObject();o.put("id",id);o.put("title",title);JSONArray a=new JSONArray();for(Photo p:photos)a.put(p.json());o.put("photos",a);return o;}
 }
 private final SharedPreferences prefs;
 final ArrayList<Report> reports=new ArrayList<>();
 ReportStore(Context c) throws JSONException {prefs=c.getSharedPreferences("reports_v2",Context.MODE_PRIVATE);JSONArray all=new JSONArray(prefs.getString("reports","[]"));for(int i=0;i<all.length();i++){JSONObject o=all.getJSONObject(i);Report r=new Report(o.getString("id"),o.optString("title"));JSONArray a=o.optJSONArray("photos");if(a!=null)for(int j=0;j<a.length();j++){JSONObject p=a.getJSONObject(j);Photo photo=new Photo(p.getString("file"),p.optString("caption"),(float)p.optDouble("left",0),(float)p.optDouble("top",0),(float)p.optDouble("right",1),(float)p.optDouble("bottom",1));photo.source=p.optString("source",photo.file);r.photos.add(photo);}reports.add(r);}}
 Report create(){Report r=new Report(UUID.randomUUID().toString(),"");reports.add(0,r);return r;}
 Report find(String id){for(Report r:reports)if(r.id.equals(id))return r;return null;}
 void save() throws JSONException {JSONArray a=new JSONArray();for(Report r:reports)a.put(r.json());if(!prefs.edit().putString("reports",a.toString()).commit())throw new IllegalStateException("Could not save reports");}
}
