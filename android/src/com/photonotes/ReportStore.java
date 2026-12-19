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
  String file, caption, source, ink, filter, marks, stamps, shapes, kind, capturedAt;
  float left, top, right, bottom;
  float captionX, captionY, captionSize;
  int captionColor, rotation;

  Photo(String f, String c, float l, float t, float r, float b) {
   file = f; source = f; caption = c == null ? "" : c;
   left = l; top = t; right = r; bottom = b;
   captionX = CaptionMath.DEFAULT_X; captionY = CaptionMath.DEFAULT_Y;
   captionSize = CaptionMath.DEFAULT_SIZE; captionColor = CaptionMath.DEFAULT_COLOR;
   ink = ""; filter = "original"; rotation = 0;
   marks = ""; stamps = ""; shapes = ""; kind = "page"; capturedAt = "";
  }

  Photo copy() {
   Photo p = new Photo(file, caption, left, top, right, bottom);
   p.source = source; p.ink = ink; p.filter = filter; p.rotation = rotation;
   p.captionX = captionX; p.captionY = captionY; p.captionSize = captionSize; p.captionColor = captionColor;
   p.marks = marks; p.stamps = stamps; p.shapes = shapes; p.kind = kind; p.capturedAt = capturedAt;
   return p;
  }

  JSONObject json() throws JSONException {
   JSONObject o = new JSONObject();
   o.put("file", file); o.put("source", source); o.put("caption", caption);
   o.put("left", left); o.put("top", top); o.put("right", right); o.put("bottom", bottom);
   o.put("captionX", captionX); o.put("captionY", captionY); o.put("captionSize", captionSize);
   o.put("captionColor", captionColor); o.put("ink", ink == null ? "" : ink);
   o.put("filter", filter == null ? "original" : filter); o.put("rotation", rotation);
   o.put("marks", marks == null ? "" : marks); o.put("stamps", stamps == null ? "" : stamps);
   o.put("shapes", shapes == null ? "" : shapes);
   o.put("kind", kind == null ? "page" : kind); o.put("capturedAt", capturedAt == null ? "" : capturedAt);
   return o;
  }

  static Photo from(JSONObject p) throws JSONException {
   Photo photo = new Photo(p.getString("file"), p.optString("caption"), (float) p.optDouble("left", 0), (float) p.optDouble("top", 0), (float) p.optDouble("right", 1), (float) p.optDouble("bottom", 1));
   photo.source = p.optString("source", photo.file);
   photo.captionX = CaptionMath.clampX((float) p.optDouble("captionX", CaptionMath.DEFAULT_X));
   photo.captionY = CaptionMath.clampY((float) p.optDouble("captionY", CaptionMath.DEFAULT_Y));
   photo.captionSize = CaptionMath.clampSize((float) p.optDouble("captionSize", CaptionMath.DEFAULT_SIZE));
   photo.captionColor = p.optInt("captionColor", CaptionMath.DEFAULT_COLOR);
   photo.ink = p.optString("ink", "");
   photo.filter = p.optString("filter", "original");
   photo.rotation = ((p.optInt("rotation", 0) % 360) + 360) % 360;
   photo.marks = p.optString("marks", "");
   photo.stamps = p.optString("stamps", "");
   photo.shapes = p.optString("shapes", "");
   photo.kind = p.optString("kind", "page");
   photo.capturedAt = p.optString("capturedAt", "");
   return photo;
  }
 }

 static final class Report {
  String id, title, coverTitle, coverPlace, coverAuthor, coverDate, dividers, exportPreset;
  boolean includeCover, pageNumbers, dateStamp;
  int layout;
  ArrayList<Photo> photos = new ArrayList<>();
  Report(String i, String t) {
   id = i; title = t; coverTitle = ""; coverPlace = ""; coverAuthor = ""; coverDate = "";
   dividers = ""; exportPreset = ExportPreset.ORIGINAL; layout = 1;
  }
  JSONObject json() throws JSONException {
   JSONObject o = new JSONObject();
   o.put("id", id); o.put("title", title);
   o.put("includeCover", includeCover); o.put("coverTitle", coverTitle); o.put("coverPlace", coverPlace);
   o.put("coverAuthor", coverAuthor); o.put("coverDate", coverDate); o.put("dividers", dividers);
   o.put("layout", layout); o.put("pageNumbers", pageNumbers); o.put("dateStamp", dateStamp);
   o.put("exportPreset", exportPreset);
   JSONArray a = new JSONArray();
   for (Photo p : photos) a.put(p.json());
   o.put("photos", a);
   return o;
  }
 }

 private final SharedPreferences prefs;
 final ArrayList<Report> reports = new ArrayList<>();

 ReportStore(Context c) throws JSONException {
  prefs = c.getSharedPreferences("reports_v2", Context.MODE_PRIVATE);
  reload();
 }

 void reload() throws JSONException {
  reports.clear();
  JSONArray all = new JSONArray(prefs.getString("reports", "[]"));
  for (int i = 0; i < all.length(); i++) {
   JSONObject o = all.getJSONObject(i);
   Report r = new Report(o.getString("id"), o.optString("title"));
   r.includeCover = o.optBoolean("includeCover", false);
   r.coverTitle = o.optString("coverTitle", "");
   r.coverPlace = o.optString("coverPlace", "");
   r.coverAuthor = o.optString("coverAuthor", "");
   r.coverDate = o.optString("coverDate", "");
   r.dividers = o.optString("dividers", "");
   r.layout = o.optInt("layout", 1);
   if (r.layout != 2 && r.layout != 4) r.layout = 1;
   r.pageNumbers = o.optBoolean("pageNumbers", false);
   r.dateStamp = o.optBoolean("dateStamp", false);
   r.exportPreset = o.optString("exportPreset", ExportPreset.ORIGINAL);
   JSONArray a = o.optJSONArray("photos");
   if (a != null) for (int j = 0; j < a.length(); j++) r.photos.add(Photo.from(a.getJSONObject(j)));
   reports.add(r);
  }
 }

 Report create() {
  Report r = new Report(UUID.randomUUID().toString(), "");
  reports.add(0, r);
  return r;
 }

 Report find(String id) {
  if (id == null) return null;
  for (Report r : reports) if (r.id.equals(id)) return r;
  return null;
 }

 void save() throws JSONException {
  JSONArray a = new JSONArray();
  for (Report r : reports) a.put(r.json());
  if (!prefs.edit().putString("reports", a.toString()).commit()) throw new IllegalStateException("Could not save documents");
 }
}
